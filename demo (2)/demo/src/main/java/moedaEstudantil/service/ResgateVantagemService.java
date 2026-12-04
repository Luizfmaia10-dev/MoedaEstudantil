package moedaEstudantil.service;

import moedaEstudantil.beneficio.AplicacaoBeneficio;
import moedaEstudantil.beneficio.CalculadoraBeneficio;
import moedaEstudantil.beneficio.ContextoBeneficio;
import moedaEstudantil.beneficio.ResultadoBeneficio;
import moedaEstudantil.dto.CatalogoVantagemDTO;
import moedaEstudantil.dto.EstadoResgateDTO;
import moedaEstudantil.dto.ResgateResultadoDTO;
import moedaEstudantil.model.Aluno;
import moedaEstudantil.model.Conta;
import moedaEstudantil.model.EstornoResgate;
import moedaEstudantil.model.ResgateVantagem;
import moedaEstudantil.model.TipoTransacao;
import moedaEstudantil.model.Vantagem;
import moedaEstudantil.repository.AlunoRepository;
import moedaEstudantil.repository.ContaRepository;
import moedaEstudantil.repository.TransacaoRepository;
import moedaEstudantil.repository.VantagemRepository;
import moedaEstudantil.resgate.EventoResgate;
import moedaEstudantil.resgate.MaquinaEstadoResgate;
import moedaEstudantil.resgate.StatusResgate;
import moedaEstudantil.service.documento.ContextoDocumentoResgate;
import moedaEstudantil.service.documento.DocumentoResgate;
import moedaEstudantil.service.documento.EmissorComprovanteMensalidade;
import moedaEstudantil.service.documento.EmissorCupomRestaurante;
import moedaEstudantil.service.documento.EmissorVoucherProduto;
import moedaEstudantil.service.documento.SeletorEmissorDocumento;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.List;

@Service
public class ResgateVantagemService {

    private final AlunoRepository alunoRepository;
    private final ContaRepository contaRepository;
    private final VantagemRepository vantagemRepository;
    private final TransacaoRepository transacaoRepository;
    private final NotificacaoService notificacaoService;
    private final CalculadoraBeneficio calculadoraBeneficio;
    private final SeletorEmissorDocumento seletorEmissor;
    private final MaquinaEstadoResgate maquinaEstado;

    public ResgateVantagemService(AlunoRepository alunoRepository, ContaRepository contaRepository,
                                  VantagemRepository vantagemRepository, TransacaoRepository transacaoRepository,
                                  NotificacaoService notificacaoService) {
        this(alunoRepository, contaRepository, vantagemRepository, transacaoRepository,
                notificacaoService, CalculadoraBeneficio.padrao(), seletorPadrao(), new MaquinaEstadoResgate());
    }

    public ResgateVantagemService(AlunoRepository alunoRepository, ContaRepository contaRepository,
                                  VantagemRepository vantagemRepository, TransacaoRepository transacaoRepository,
                                  NotificacaoService notificacaoService, CalculadoraBeneficio calculadoraBeneficio) {
        this(alunoRepository, contaRepository, vantagemRepository, transacaoRepository,
                notificacaoService, calculadoraBeneficio, seletorPadrao(), new MaquinaEstadoResgate());
    }

    @Autowired
    public ResgateVantagemService(AlunoRepository alunoRepository, ContaRepository contaRepository,
                                  VantagemRepository vantagemRepository, TransacaoRepository transacaoRepository,
                                  NotificacaoService notificacaoService, CalculadoraBeneficio calculadoraBeneficio,
                                  SeletorEmissorDocumento seletorEmissor, MaquinaEstadoResgate maquinaEstado) {
        this.alunoRepository = alunoRepository;
        this.contaRepository = contaRepository;
        this.vantagemRepository = vantagemRepository;
        this.transacaoRepository = transacaoRepository;
        this.notificacaoService = notificacaoService;
        this.calculadoraBeneficio = calculadoraBeneficio;
        this.seletorEmissor = seletorEmissor;
        this.maquinaEstado = maquinaEstado;
    }

    @Transactional(readOnly = true)
    public CatalogoVantagemDTO catalogo(Long alunoId) {
        Aluno aluno = buscarAluno(alunoId);
        Conta conta = contaRepository.findByUsuarioId(alunoId)
                .orElseThrow(() -> erro("O aluno nao possui conta."));
        int saldo = MovimentacaoSaldo.saldo(conta);
        int pontuacao = pontuacaoDoAluno(alunoId);
        long resgatesAnteriores = transacaoRepository.countResgatesByAlunoId(alunoId);

        var itens = vantagemRepository.findAtivas().stream()
                .map(v -> item(v, saldo, pontuacao, resgatesAnteriores))
                .toList();
        return new CatalogoVantagemDTO(alunoId, aluno.getNome(), saldo, itens);
    }

    @Transactional
    public ResgateResultadoDTO resgatar(Long alunoId, Long vantagemId) {
        Aluno aluno = buscarAluno(alunoId);
        Vantagem vantagem = vantagemRepository.findById(vantagemId)
                .filter(Vantagem::getAtiva)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vantagem nao encontrada."));
        if (vantagem.getEmpresa() == null) throw erro("A vantagem nao possui empresa responsavel.");

        Conta conta = contaRepository.findByUsuarioIdParaAtualizacao(alunoId)
                .orElseThrow(() -> erro("O aluno nao possui conta."));
        int custoBase = vantagem.getCustoMoedas() == null ? 0 : vantagem.getCustoMoedas();
        if (custoBase <= 0) throw erro("A vantagem possui custo invalido.");

        // Ciclo de vida da aplicacao do beneficio: PENDENTE -> CALCULADA -> APLICADA | REJEITADA
        AplicacaoBeneficio aplicacao = AplicacaoBeneficio.pendente();
        ContextoBeneficio contexto = new ContextoBeneficio(
                custoBase,
                vantagem.getParametrosPolitica(),
                MovimentacaoSaldo.saldo(conta),
                pontuacaoDoAluno(alunoId),
                transacaoRepository.countResgatesByAlunoId(alunoId)
        );
        ResultadoBeneficio resultado = calculadoraBeneficio.calcular(vantagem.getTipoPolitica(), contexto);
        aplicacao.registrarCalculo(resultado);

        try {
            MovimentacaoSaldo.debitar(conta, resultado.custoFinal(), "Saldo insuficiente para resgatar esta vantagem.");
        } catch (ResponseStatusException ex) {
            aplicacao.rejeitar(ex.getReason());
            throw ex;
        }

        aplicacao.aplicar();
        contaRepository.save(conta);

        ResgateVantagem resgate = new ResgateVantagem();
        resgate.setConta(conta);
        resgate.setAluno(aluno);
        resgate.setVantagem(vantagem);
        resgate.setQuantidade(resultado.custoFinal());
        resgate.setAplicacaoBeneficio(aplicacao);
        resgate.setTipoMovimentacao(TipoTransacao.SAIDA);
        Date emissao = new Date();
        resgate.setDataHora(emissao);
        resgate = transacaoRepository.save(resgate);

        Date validade = new Date(emissao.getTime() + 30L * 24 * 60 * 60 * 1000);
        ContextoDocumentoResgate contextoDocumento = new ContextoDocumentoResgate(
                resgate.getId(), emissao, validade, aluno.getNome(), vantagem.getNome(),
                vantagem.getEmpresa().getNome(), resultado.descricaoAplicada());
        DocumentoResgate documento = seletorEmissor.selecionar(vantagem.getCategoria()).emitir(contextoDocumento);
        resgate.setCodigoCupom(documento.codigo());
        resgate.setTipoDocumento(documento.tipo());
        resgate.setDataValidadeDocumento(documento.validade());
        resgate.setTituloDocumento(documento.titulo());
        resgate.setConteudoDocumento(documento.conteudo());
        resgate.setStatus(maquinaEstado.transicionar(resgate.getStatus(), EventoResgate.DOCUMENTO_EMITIDO));
        transacaoRepository.save(resgate);

        notificacaoService.notificarResgate(aluno, vantagem, documento, resultado);
        return new ResgateResultadoDTO(
                resgate.getId(),
                resgate.getStatus(),
                documento.codigo(),
                MovimentacaoSaldo.saldo(conta),
                resultado.custoOriginal(),
                resultado.desconto(),
                resultado.custoFinal(),
                resultado.tipoPolitica().name(),
                resultado.descricaoAplicada(),
                documento.tipo(),
                documento.validade(),
                documento.titulo(),
                documento.conteudo()
        );
    }

    @Transactional
    public EstadoResgateDTO consultar(Long resgateId) {
        return estado(atualizarExpiracao(buscarResgate(resgateId)));
    }

    @Transactional
    public EstadoResgateDTO cancelar(Long alunoId, Long resgateId) {
        // Bloqueia antes de carregar o resgate e sua conta no contexto JPA, evitando
        // saldo desatualizado quando resgates diferentes sao cancelados em paralelo.
        var contaBloqueada = contaRepository.findByUsuarioIdParaAtualizacao(alunoId);
        ResgateVantagem resgate = atualizarExpiracao(buscarResgate(resgateId));
        if (!resgate.getAluno().getId().equals(alunoId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O resgate pertence a outro aluno.");
        }
        // Valida o estado antes de creditar. O bloqueio do resgate impede estorno duplicado.
        StatusResgate proximo = maquinaEstado.transicionar(resgate.getStatus(), EventoResgate.CANCELAR);
        Conta conta = contaBloqueada
                .orElseThrow(() -> erro("O aluno nao possui conta."));
        int valorPago = resgate.getQuantidade();
        conta.setSaldoCorrente(Math.addExact(MovimentacaoSaldo.saldo(conta), valorPago));
        contaRepository.save(conta);

        EstornoResgate estorno = new EstornoResgate();
        estorno.setResgate(resgate);
        estorno.setConta(conta);
        estorno.setQuantidade(valorPago);
        estorno.setTipoMovimentacao(TipoTransacao.ENTRADA);
        estorno.setDataHora(new Date());
        transacaoRepository.save(estorno);
        resgate.setStatus(proximo);
        transacaoRepository.save(resgate);
        return estado(resgate);
    }

    @Transactional
    public EstadoResgateDTO confirmar(Long empresaId, Long resgateId) {
        ResgateVantagem resgate = atualizarExpiracao(buscarResgate(resgateId));
        if (!resgate.getVantagem().getEmpresa().getId().equals(empresaId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O resgate pertence a outra empresa.");
        }
        return transicionar(resgate, EventoResgate.CONFIRMAR);
    }

    private EstadoResgateDTO transicionar(ResgateVantagem resgate, EventoResgate evento) {
        resgate.setStatus(maquinaEstado.transicionar(resgate.getStatus(), evento));
        transacaoRepository.save(resgate);
        return estado(resgate);
    }

    private ResgateVantagem atualizarExpiracao(ResgateVantagem resgate) {
        if (resgate.getStatus() == StatusResgate.AGUARDANDO_UTILIZACAO
                && resgate.getDataValidadeDocumento() != null
                && resgate.getDataValidadeDocumento().before(new Date())) {
            resgate.setStatus(maquinaEstado.transicionar(resgate.getStatus(), EventoResgate.EXPIRAR));
            transacaoRepository.save(resgate);
        }
        return resgate;
    }

    private ResgateVantagem buscarResgate(Long id) {
        return transacaoRepository.findResgateById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resgate nao encontrado."));
    }

    private EstadoResgateDTO estado(ResgateVantagem resgate) {
        return new EstadoResgateDTO(resgate.getId(), resgate.getStatus(),
                resgate.getCodigoCupom(), resgate.getDataValidadeDocumento());
    }

    private CatalogoVantagemDTO.Item item(Vantagem v, int saldo, int pontuacao, long resgatesAnteriores) {
        int custoBase = v.getCustoMoedas() == null ? 0 : v.getCustoMoedas();
        ContextoBeneficio contexto = new ContextoBeneficio(
                custoBase, v.getParametrosPolitica(), saldo, pontuacao, resgatesAnteriores);
        ResultadoBeneficio resultado = calculadoraBeneficio.calcular(v.getTipoPolitica(), contexto);
        return new CatalogoVantagemDTO.Item(
                v.getId(),
                v.getNome(),
                v.getDescricao(),
                v.getFotoUrl(),
                resultado.custoFinal(),
                resultado.custoOriginal(),
                resultado.desconto(),
                resultado.tipoPolitica().name(),
                resultado.descricaoAplicada(),
                v.getEmpresa().getId(),
                v.getEmpresa().getNome(),
                v.getCategoria()
        );
    }

    private static SeletorEmissorDocumento seletorPadrao() {
        return new SeletorEmissorDocumento(List.of(
                new EmissorCupomRestaurante(),
                new EmissorComprovanteMensalidade(),
                new EmissorVoucherProduto()));
    }

    private int pontuacaoDoAluno(Long alunoId) {
        Long total = transacaoRepository.somarMoedasRecebidasPorAlunoId(alunoId);
        return total == null ? 0 : total.intValue();
    }

    private Aluno buscarAluno(Long id) {
        return alunoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aluno nao encontrado."));
    }

    private ResponseStatusException erro(String mensagem) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagem);
    }
}

package moedaEstudantil.service;

import moedaEstudantil.beneficio.AplicacaoBeneficio;
import moedaEstudantil.beneficio.CalculadoraBeneficio;
import moedaEstudantil.beneficio.ContextoBeneficio;
import moedaEstudantil.beneficio.ResultadoBeneficio;
import moedaEstudantil.dto.CatalogoVantagemDTO;
import moedaEstudantil.dto.ResgateResultadoDTO;
import moedaEstudantil.model.Aluno;
import moedaEstudantil.model.Conta;
import moedaEstudantil.model.ResgateVantagem;
import moedaEstudantil.model.TipoTransacao;
import moedaEstudantil.model.Vantagem;
import moedaEstudantil.repository.AlunoRepository;
import moedaEstudantil.repository.ContaRepository;
import moedaEstudantil.repository.TransacaoRepository;
import moedaEstudantil.repository.VantagemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.UUID;

@Service
public class ResgateVantagemService {

    private final AlunoRepository alunoRepository;
    private final ContaRepository contaRepository;
    private final VantagemRepository vantagemRepository;
    private final TransacaoRepository transacaoRepository;
    private final NotificacaoService notificacaoService;
    private final CalculadoraBeneficio calculadoraBeneficio;

    public ResgateVantagemService(AlunoRepository alunoRepository, ContaRepository contaRepository,
                                  VantagemRepository vantagemRepository, TransacaoRepository transacaoRepository,
                                  NotificacaoService notificacaoService) {
        this(alunoRepository, contaRepository, vantagemRepository, transacaoRepository,
                notificacaoService, CalculadoraBeneficio.padrao());
    }

    @Autowired
    public ResgateVantagemService(AlunoRepository alunoRepository, ContaRepository contaRepository,
                                  VantagemRepository vantagemRepository, TransacaoRepository transacaoRepository,
                                  NotificacaoService notificacaoService, CalculadoraBeneficio calculadoraBeneficio) {
        this.alunoRepository = alunoRepository;
        this.contaRepository = contaRepository;
        this.vantagemRepository = vantagemRepository;
        this.transacaoRepository = transacaoRepository;
        this.notificacaoService = notificacaoService;
        this.calculadoraBeneficio = calculadoraBeneficio;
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

        String codigo = "CUPOM-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 8).toUpperCase();
        ResgateVantagem resgate = new ResgateVantagem();
        resgate.setConta(conta);
        resgate.setAluno(aluno);
        resgate.setVantagem(vantagem);
        resgate.setQuantidade(resultado.custoFinal());
        resgate.setCodigoCupom(codigo);
        resgate.setAplicacaoBeneficio(aplicacao);
        resgate.setTipoMovimentacao(TipoTransacao.SAIDA);
        resgate.setDataHora(new Date());
        transacaoRepository.save(resgate);

        notificacaoService.notificarResgate(aluno, vantagem, codigo, resultado);
        return new ResgateResultadoDTO(
                codigo,
                MovimentacaoSaldo.saldo(conta),
                resultado.custoOriginal(),
                resultado.desconto(),
                resultado.custoFinal(),
                resultado.tipoPolitica().name(),
                resultado.descricaoAplicada()
        );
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
                v.getEmpresa().getNome()
        );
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

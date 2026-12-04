package moedaEstudantil.service;

import moedaEstudantil.beneficio.ParametrosPoliticaBeneficio;
import moedaEstudantil.beneficio.ResultadoBeneficio;
import moedaEstudantil.beneficio.StatusAplicacaoBeneficio;
import moedaEstudantil.beneficio.TipoPoliticaBeneficio;
import moedaEstudantil.model.Aluno;
import moedaEstudantil.model.Conta;
import moedaEstudantil.model.EmpresaParceira;
import moedaEstudantil.model.EstornoResgate;
import moedaEstudantil.model.TipoTransacao;
import moedaEstudantil.model.ResgateVantagem;
import moedaEstudantil.model.Vantagem;
import moedaEstudantil.repository.AlunoRepository;
import moedaEstudantil.repository.ContaRepository;
import moedaEstudantil.repository.TransacaoRepository;
import moedaEstudantil.repository.VantagemRepository;
import moedaEstudantil.resgate.StatusResgate;
import moedaEstudantil.service.documento.DocumentoResgate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ResgateVantagemServiceTest {

    private AlunoRepository alunoRepository;
    private ContaRepository contaRepository;
    private VantagemRepository vantagemRepository;
    private TransacaoRepository transacaoRepository;
    private NotificacaoService notificacaoService;
    private ResgateVantagemService service;
    private Aluno aluno;
    private Conta conta;
    private Vantagem vantagem;

    @BeforeEach
    void setUp() {
        alunoRepository = mock(AlunoRepository.class);
        contaRepository = mock(ContaRepository.class);
        vantagemRepository = mock(VantagemRepository.class);
        transacaoRepository = mock(TransacaoRepository.class);
        notificacaoService = mock(NotificacaoService.class);
        service = new ResgateVantagemService(alunoRepository, contaRepository, vantagemRepository,
                transacaoRepository, notificacaoService);

        aluno = new Aluno();
        aluno.setId(4L);
        aluno.setNome("Aluno Teste");
        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setId(5L);
        empresa.setNome("Cantina");
        vantagem = new Vantagem();
        vantagem.setId(1L);
        vantagem.setNome("Combo Lanche");
        vantagem.setDescricao("Lanche e suco");
        vantagem.setCustoMoedas(40);
        vantagem.setAtiva(true);
        vantagem.setEmpresa(empresa);
        conta = new Conta();
        conta.setId(4L);
        conta.setUsuario(aluno);
        conta.setSaldoCorrente(70);

        when(alunoRepository.findById(4L)).thenReturn(Optional.of(aluno));
        when(contaRepository.findByUsuarioIdParaAtualizacao(4L)).thenReturn(Optional.of(conta));
        when(contaRepository.findByUsuarioId(4L)).thenReturn(Optional.of(conta));
        when(vantagemRepository.findById(1L)).thenReturn(Optional.of(vantagem));
        when(vantagemRepository.findAtivas()).thenReturn(List.of(vantagem));
        when(transacaoRepository.countResgatesByAlunoId(4L)).thenReturn(0L);
        when(transacaoRepository.somarMoedasRecebidasPorAlunoId(4L)).thenReturn(0L);
        when(transacaoRepository.save(any(ResgateVantagem.class))).thenAnswer(invocation -> {
            ResgateVantagem resgate = invocation.getArgument(0);
            resgate.setId(99L);
            return resgate;
        });
    }

    @Test
    void resgataVantagemDebitaSaldoEGeraCupom() {
        var resultado = service.resgatar(4L, 1L);

        assertEquals(30, conta.getSaldoCorrente());
        assertEquals(30, resultado.saldoAtual());
        assertEquals(40, resultado.custoFinal());
        assertEquals(99L, resultado.resgateId());
        assertEquals(StatusResgate.AGUARDANDO_UTILIZACAO, resultado.status());
        assertEquals(0, resultado.desconto());
        assertTrue(resultado.codigoCupom().matches("DOC-[A-F0-9]{8}"));
        ArgumentCaptor<ResgateVantagem> captor = ArgumentCaptor.forClass(ResgateVantagem.class);
        verify(transacaoRepository, times(2)).save(captor.capture());
        ResgateVantagem salvo = captor.getAllValues().get(1);
        assertEquals(resultado.codigoCupom(), salvo.getCodigoCupom());
        assertEquals(resultado.tipoDocumento(), salvo.getTipoDocumento());
        assertEquals(resultado.conteudoDocumento(), salvo.getConteudoDocumento());
        assertEquals(StatusAplicacaoBeneficio.APLICADA, salvo.getAplicacaoBeneficio().getStatus());
        assertEquals(StatusResgate.AGUARDANDO_UTILIZACAO, salvo.getStatus());
        verify(notificacaoService).notificarResgate(eq(aluno), eq(vantagem), any(DocumentoResgate.class),
                any(ResultadoBeneficio.class));
    }

    @Test
    void aplicaPoliticaPercentualEPermiteResgateQuandoCustoFinalCabeNoSaldo() {
        vantagem.setCustoMoedas(50);
        vantagem.setTipoPolitica(TipoPoliticaBeneficio.PERCENTUAL);
        vantagem.setParametrosPolitica(ParametrosPoliticaBeneficio.percentual(20));
        conta.setSaldoCorrente(42); // Menor que 50, mas suficiente para 40

        var resultado = service.resgatar(4L, 1L);

        assertEquals(50, resultado.custoOriginal());
        assertEquals(10, resultado.desconto());
        assertEquals(40, resultado.custoFinal());
        assertEquals(2, conta.getSaldoCorrente());
        assertEquals("PERCENTUAL", resultado.tipoPolitica());
    }

    @Test
    void aplicaPoliticaProgressivaEPoliticaPorPontuacaoNoCatalogo() {
        vantagem.setCustoMoedas(60);
        vantagem.setTipoPolitica(TipoPoliticaBeneficio.POR_PONTUACAO);
        vantagem.setParametrosPolitica(ParametrosPoliticaBeneficio.porPontuacao(100, 25));
        when(transacaoRepository.somarMoedasRecebidasPorAlunoId(4L)).thenReturn(130L);

        var catalogo = service.catalogo(4L);
        var item = catalogo.vantagens().get(0);

        assertEquals(60, item.custoOriginal());
        assertEquals(45, item.custoMoedas());
        assertEquals(15, item.desconto());
        assertEquals("POR_PONTUACAO", item.tipoPolitica());
    }

    @Test
    void snapshotNoResgateEExtratoNaoMudamSeEmpresaAlterarPoliticaDepois() {
        vantagem.setCustoMoedas(50);
        vantagem.setTipoPolitica(TipoPoliticaBeneficio.PERCENTUAL);
        vantagem.setParametrosPolitica(ParametrosPoliticaBeneficio.percentual(20));

        service.resgatar(4L, 1L);

        ArgumentCaptor<ResgateVantagem> captor = ArgumentCaptor.forClass(ResgateVantagem.class);
        verify(transacaoRepository, times(2)).save(captor.capture());
        ResgateVantagem resgateSalvo = captor.getAllValues().get(1);

        // Empresa altera a politica e o preco da vantagem posteriormente
        vantagem.setCustoMoedas(200);
        vantagem.setTipoPolitica(TipoPoliticaBeneficio.FIXO);
        vantagem.setParametrosPolitica(ParametrosPoliticaBeneficio.fixo(0));

        // Snapshot do cupom antigo permanece intacto
        assertEquals(40, resgateSalvo.getQuantidade());
        assertEquals(TipoPoliticaBeneficio.PERCENTUAL, resgateSalvo.getAplicacaoBeneficio().getTipoPolitica());
        assertEquals(50, resgateSalvo.getAplicacaoBeneficio().getCustoOriginal());
        assertEquals(10, resgateSalvo.getAplicacaoBeneficio().getDesconto());
        assertEquals(40, resgateSalvo.getAplicacaoBeneficio().getCustoFinal());
        assertTrue(resgateSalvo.getAplicacaoBeneficio().getDescricaoAplicada().contains("20%"));
        assertNotNull(resgateSalvo.getTipoDocumento());
        assertNotNull(resgateSalvo.getConteudoDocumento());

        // Extrato tambem usa exclusivamente o snapshot gravado no resgate
        when(transacaoRepository.findByContaIdOrderByDataHoraDescIdDesc(4L)).thenReturn(List.of(resgateSalvo));
        var extratoService = new ExtratoService(contaRepository, transacaoRepository);
        var extrato = extratoService.gerarExtrato(4L, null).orElseThrow();
        var linha = extrato.getTransacoes().get(0);

        assertEquals(40, linha.getQuantidade());
        assertTrue(linha.getDescricao().contains("20%"));
    }

    @Test
    void rejeitaSaldoInsuficiente() {
        conta.setSaldoCorrente(39);

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.resgatar(4L, 1L)).getStatusCode().value());
        verify(transacaoRepository, never()).save(any());
    }

    @Test
    void rejeitaVantagemInativa() {
        vantagem.setAtiva(false);

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.resgatar(4L, 1L)).getStatusCode().value());
    }

    @Test
    void montaCatalogoComSaldoEVantagensAtivas() {
        var catalogo = service.catalogo(4L);

        assertEquals("Aluno Teste", catalogo.alunoNome());
        assertEquals(70, catalogo.saldo());
        assertEquals("Cantina", catalogo.vantagens().get(0).empresaNome());
    }

    @Test
    void empresaResponsavelConfirmaResgateAguardandoUtilizacao() {
        ResgateVantagem resgate = resgateAguardandoUtilizacao();
        when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgate));

        var resultado = service.confirmar(5L, 99L);

        assertEquals(StatusResgate.CONFIRMADO, resultado.status());
        assertEquals(StatusResgate.CONFIRMADO, resgate.getStatus());
        verify(transacaoRepository).save(resgate);
    }

    @Test
    void alunoProprietarioCancelaResgateAguardandoUtilizacao() {
        ResgateVantagem resgate = resgateAguardandoUtilizacao();
        when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgate));

        var resultado = service.cancelar(4L, 99L);

        assertEquals(StatusResgate.CANCELADO, resultado.status());
        assertEquals(110, conta.getSaldoCorrente());
        ArgumentCaptor<EstornoResgate> captor = ArgumentCaptor.forClass(EstornoResgate.class);
        verify(transacaoRepository).save(captor.capture());
        assertEquals(40, captor.getValue().getQuantidade());
        assertEquals(TipoTransacao.ENTRADA, captor.getValue().getTipoMovimentacao());
        assertSame(resgate, captor.getValue().getResgate());
        assertSame(conta, captor.getValue().getConta());
        verify(contaRepository).save(conta);
    }

    @Test
    void estornaSomenteCustoPagoMesmoAposAlterarVantagemENaoEstornaDuasVezes() {
        ResgateVantagem resgate = resgateAguardandoUtilizacao();
        resgate.setQuantidade(32); // Custo com desconto no momento do resgate.
        vantagem.setCustoMoedas(200);
        when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgate));

        service.cancelar(4L, 99L);
        assertEquals(102, conta.getSaldoCorrente());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.cancelar(4L, 99L)).getStatusCode().value());
        assertEquals(102, conta.getSaldoCorrente());
        verify(contaRepository, times(1)).save(conta);
        verify(transacaoRepository, times(1)).save(any(EstornoResgate.class));
    }

    @Test
    void cancelamentoPorOutroAlunoNaoAlteraSaldoNemCriaEstorno() {
        when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgateAguardandoUtilizacao()));
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> service.cancelar(8L, 99L)).getStatusCode().value());
        verify(contaRepository, never()).save(any());
        verify(transacaoRepository, never()).save(any());
    }

    @Test
    void cancelamentoDeResgateConfirmadoOuExpiradoNaoEstorna() {
        for (StatusResgate status : List.of(StatusResgate.CONFIRMADO, StatusResgate.EXPIRADO)) {
            ResgateVantagem resgate = resgateAguardandoUtilizacao();
            resgate.setStatus(status);
            when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgate));
            assertEquals(409, assertThrows(ResponseStatusException.class,
                    () -> service.cancelar(4L, 99L)).getStatusCode().value());
        }
        assertEquals(70, conta.getSaldoCorrente());
        verify(contaRepository, never()).save(any());
        verify(transacaoRepository, never()).save(any(EstornoResgate.class));
    }

    @Test
    void extratoPreservaDebitoEExibeStatusEEstornoComoEntrada() {
        ResgateVantagem resgate = resgateAguardandoUtilizacao();
        when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgate));
        service.cancelar(4L, 99L);
        ArgumentCaptor<EstornoResgate> captor = ArgumentCaptor.forClass(EstornoResgate.class);
        verify(transacaoRepository).save(captor.capture());
        when(transacaoRepository.findByContaIdOrderByDataHoraDescIdDesc(4L))
                .thenReturn(List.of(captor.getValue(), resgate));

        var extrato = new ExtratoService(contaRepository, transacaoRepository).gerarExtrato(4L, "RESGATE").orElseThrow();
        assertEquals(110, extrato.getSaldoAtual());
        assertEquals(2, extrato.getTransacoes().size());
        assertEquals("ENTRADA", extrato.getTransacoes().get(0).getMovimentacao());
        assertEquals("Estorno do resgate #99", extrato.getTransacoes().get(0).getDescricao());
        assertNull(extrato.getTransacoes().get(0).getStatusResgate());
        assertEquals("SAIDA", extrato.getTransacoes().get(1).getMovimentacao());
        assertEquals("CANCELADO", extrato.getTransacoes().get(1).getStatusResgate());
    }

    @Test
    void impedeConfirmacaoPorOutraEmpresa() {
        ResgateVantagem resgate = resgateAguardandoUtilizacao();
        when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgate));

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> service.confirmar(8L, 99L)).getStatusCode().value());
    }

    @Test
    void consultaExpiraResgateComDocumentoVencido() {
        ResgateVantagem resgate = resgateAguardandoUtilizacao();
        resgate.setDataValidadeDocumento(new Date(System.currentTimeMillis() - 1_000));
        when(transacaoRepository.findResgateById(99L)).thenReturn(Optional.of(resgate));

        var resultado = service.consultar(99L);

        assertEquals(StatusResgate.EXPIRADO, resultado.status());
        verify(transacaoRepository).save(resgate);
    }

    private ResgateVantagem resgateAguardandoUtilizacao() {
        ResgateVantagem resgate = new ResgateVantagem();
        resgate.setId(99L);
        resgate.setAluno(aluno);
        resgate.setConta(conta);
        resgate.setQuantidade(40);
        resgate.setTipoMovimentacao(TipoTransacao.SAIDA);
        resgate.setVantagem(vantagem);
        resgate.setStatus(StatusResgate.AGUARDANDO_UTILIZACAO);
        resgate.setCodigoCupom("DOC-12345678");
        resgate.setDataValidadeDocumento(new Date(System.currentTimeMillis() + 60_000));
        return resgate;
    }
}

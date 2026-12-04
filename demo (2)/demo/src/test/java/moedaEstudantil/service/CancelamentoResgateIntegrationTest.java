package moedaEstudantil.service;

import moedaEstudantil.model.*;
import moedaEstudantil.repository.*;
import moedaEstudantil.resgate.StatusResgate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cancelamento_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "app.mail.delivery-enabled=false",
        "app.mail.provider=smtp",
        "spring.jpa.show-sql=false"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CancelamentoResgateIntegrationTest {
    @Autowired ResgateVantagemService service;
    @Autowired ExtratoService extratoService;
    @Autowired AlunoRepository alunos;
    @Autowired EmpresaParceiraRepository empresas;
    @Autowired ContaRepository contas;
    @Autowired VantagemRepository vantagens;
    @Autowired TransacaoRepository transacoes;

    @Test
    void cancelamentosConcorrentesPersistemUmUnicoEstornoESaldoCorreto() throws Exception {
        var dados = prepararDados();
        Long alunoId = dados.alunoId();
        Long resgateId = service.resgatar(alunoId, dados.vantagemId()).resgateId();
        assertEquals(60, contas.findByUsuarioId(alunoId).orElseThrow().getSaldoCorrente());
        CountDownLatch inicio = new CountDownLatch(1);
        var primeiro = CompletableFuture.supplyAsync(() -> cancelarApos(inicio, alunoId, resgateId));
        var segundo = CompletableFuture.supplyAsync(() -> cancelarApos(inicio, alunoId, resgateId));
        inicio.countDown();
        int sucesso = primeiro.get(15, TimeUnit.SECONDS) + segundo.get(15, TimeUnit.SECONDS);

        assertEquals(1, sucesso);
        assertEquals(100, contas.findByUsuarioId(alunoId).orElseThrow().getSaldoCorrente());
        assertEquals(StatusResgate.CANCELADO, service.consultar(resgateId).status());
        assertEquals(1, transacoes.findByContaIdOrderByDataHoraDescIdDesc(dados.contaId()).stream()
                .filter(t -> t instanceof EstornoResgate).count());
        var extrato = extratoService.gerarExtrato(alunoId, "RESGATE").orElseThrow();
        assertEquals(2, extrato.getTransacoes().size());
        assertEquals(0, extrato.getTransacoes().stream().mapToInt(t ->
                "ENTRADA".equals(t.getMovimentacao()) ? t.getQuantidade() : -t.getQuantidade()).sum());
    }

    @Test
    void cancelamentosDeResgatesDiferentesDaMesmaContaNaoPerdemCredito() throws Exception {
        var dados = prepararDados();
        Long primeiroId = service.resgatar(dados.alunoId(), dados.vantagemId()).resgateId();
        Long segundoId = service.resgatar(dados.alunoId(), dados.vantagemId()).resgateId();
        assertEquals(20, contas.findByUsuarioId(dados.alunoId()).orElseThrow().getSaldoCorrente());
        CountDownLatch inicio = new CountDownLatch(1);
        var primeiro = CompletableFuture.supplyAsync(() -> cancelarApos(inicio, dados.alunoId(), primeiroId));
        var segundo = CompletableFuture.supplyAsync(() -> cancelarApos(inicio, dados.alunoId(), segundoId));
        inicio.countDown();
        assertEquals(2, primeiro.get(15, TimeUnit.SECONDS) + segundo.get(15, TimeUnit.SECONDS));
        assertEquals(100, contas.findByUsuarioId(dados.alunoId()).orElseThrow().getSaldoCorrente());
        assertEquals(4, extratoService.gerarExtrato(dados.alunoId(), null).orElseThrow().getTransacoes().size());
    }

    private Dados prepararDados() {
        Aluno aluno = new Aluno();
        aluno.setNome("Aluno do resgate");
        aluno.setEmail("aluno@resgate.test");
        aluno = alunos.save(aluno);
        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setNome("Cantina");
        empresa.setEmail("cantina@resgate.test");
        empresa = empresas.save(empresa);
        Conta conta = new Conta();
        conta.setUsuario(aluno);
        conta.setSaldoCorrente(100);
        contas.save(conta);
        Vantagem vantagem = new Vantagem();
        vantagem.setEmpresa(empresa);
        vantagem.setNome("Lanche");
        vantagem.setCustoMoedas(40);
        vantagem = vantagens.save(vantagem);

        return new Dados(aluno.getId(), vantagem.getId(), conta.getId());
    }

    private record Dados(Long alunoId, Long vantagemId, Long contaId) {}

    private int cancelarApos(CountDownLatch inicio, Long alunoId, Long resgateId) {
        try {
            if (!inicio.await(5, TimeUnit.SECONDS)) throw new AssertionError("Inicio nao liberado");
            service.cancelar(alunoId, resgateId);
            return 1;
        } catch (ResponseStatusException ex) {
            assertEquals(409, ex.getStatusCode().value());
            return 0;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }
}

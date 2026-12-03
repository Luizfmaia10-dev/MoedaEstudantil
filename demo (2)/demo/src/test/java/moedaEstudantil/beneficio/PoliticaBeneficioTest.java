package moedaEstudantil.beneficio;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class PoliticaBeneficioTest {

    private final CalculadoraBeneficio calculadora = CalculadoraBeneficio.padrao();

    @Test
    void beneficioFixoCalculaDescontoERespeitaPisoDeUmaMoeda() {
        var semDesconto = calculadora.calcular(TipoPoliticaBeneficio.FIXO,
                new ContextoBeneficio(40, ParametrosPoliticaBeneficio.fixo(0), 100, 100, 0));
        assertEquals(40, semDesconto.custoOriginal());
        assertEquals(40, semDesconto.custoFinal());
        assertEquals(0, semDesconto.desconto());

        var comDesconto = calculadora.calcular(TipoPoliticaBeneficio.FIXO,
                new ContextoBeneficio(40, ParametrosPoliticaBeneficio.fixo(10), 100, 100, 0));
        assertEquals(30, comDesconto.custoFinal());
        assertEquals(10, comDesconto.desconto());

        var pisoMinimo = calculadora.calcular(TipoPoliticaBeneficio.FIXO,
                new ContextoBeneficio(5, ParametrosPoliticaBeneficio.fixo(50), 100, 100, 0));
        assertEquals(1, pisoMinimo.custoFinal());
        assertEquals(4, pisoMinimo.desconto());
    }

    @Test
    void beneficioFixoValidaParametros() {
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> calculadora.validar(TipoPoliticaBeneficio.FIXO, ParametrosPoliticaBeneficio.fixo(-1), 40))
                .getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> calculadora.validar(TipoPoliticaBeneficio.FIXO, ParametrosPoliticaBeneficio.fixo(40), 40))
                .getStatusCode().value());
    }

    @Test
    void beneficioPercentualCalculaEValidaLimites() {
        var res = calculadora.calcular(TipoPoliticaBeneficio.PERCENTUAL,
                new ContextoBeneficio(50, ParametrosPoliticaBeneficio.percentual(20), 100, 0, 0));
        assertEquals(50, res.custoOriginal());
        assertEquals(40, res.custoFinal());
        assertEquals(10, res.desconto());
        assertTrue(res.descricaoAplicada().contains("20%"));

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> calculadora.validar(TipoPoliticaBeneficio.PERCENTUAL, ParametrosPoliticaBeneficio.percentual(0), 50))
                .getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> calculadora.validar(TipoPoliticaBeneficio.PERCENTUAL, ParametrosPoliticaBeneficio.percentual(95), 50))
                .getStatusCode().value());
    }

    @Test
    void beneficioProgressivoCrescePorResgateERespeitaTeto() {
        var params = ParametrosPoliticaBeneficio.progressivo(10, 30);

        var zeroResgates = calculadora.calcular(TipoPoliticaBeneficio.PROGRESSIVO,
                new ContextoBeneficio(100, params, 100, 0, 0));
        assertEquals(100, zeroResgates.custoFinal());
        assertEquals(0, zeroResgates.desconto());

        var doisResgates = calculadora.calcular(TipoPoliticaBeneficio.PROGRESSIVO,
                new ContextoBeneficio(100, params, 100, 0, 2));
        assertEquals(80, doisResgates.custoFinal());
        assertEquals(20, doisResgates.desconto());

        var acimaDoTeto = calculadora.calcular(TipoPoliticaBeneficio.PROGRESSIVO,
                new ContextoBeneficio(100, params, 100, 0, 8));
        assertEquals(70, acimaDoTeto.custoFinal());
        assertEquals(30, acimaDoTeto.desconto());

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> calculadora.validar(TipoPoliticaBeneficio.PROGRESSIVO, ParametrosPoliticaBeneficio.progressivo(20, 10), 100))
                .getStatusCode().value());
    }

    @Test
    void beneficioPorPontuacaoAplicaSomenteQuandoAlunoAtingeMeta() {
        var params = ParametrosPoliticaBeneficio.porPontuacao(100, 25);

        var abaixo = calculadora.calcular(TipoPoliticaBeneficio.POR_PONTUACAO,
                new ContextoBeneficio(60, params, 60, 80, 0));
        assertEquals(60, abaixo.custoFinal());
        assertEquals(0, abaixo.desconto());
        assertTrue(abaixo.descricaoAplicada().contains("80/100"));

        var atingiu = calculadora.calcular(TipoPoliticaBeneficio.POR_PONTUACAO,
                new ContextoBeneficio(60, params, 60, 130, 0));
        assertEquals(45, atingiu.custoFinal());
        assertEquals(15, atingiu.desconto());
        assertTrue(atingiu.descricaoAplicada().contains("25%"));

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> calculadora.validar(TipoPoliticaBeneficio.POR_PONTUACAO, ParametrosPoliticaBeneficio.porPontuacao(0, 20), 60))
                .getStatusCode().value());
    }

    @Test
    void calculadoraAceitaTrocaExplicitaDeEstrategiaEDefaultFixo() {
        var ctx = new ContextoBeneficio(50, ParametrosPoliticaBeneficio.percentual(20), 100, 100, 0);
        var resDireto = calculadora.calcular(new BeneficioPercentual(), ctx);
        assertEquals(40, resDireto.custoFinal());

        assertEquals(TipoPoliticaBeneficio.FIXO, calculadora.resolver(null).tipo());
    }

    @Test
    void aplicacaoBeneficioSegueMaquinaDeEstadosEImpedeTransicoesInvalidas() {
        var resultado = new ResultadoBeneficio(50, 40, 10, TipoPoliticaBeneficio.PERCENTUAL, "Desconto 20%");

        var appAplicada = AplicacaoBeneficio.pendente();
        assertEquals(StatusAplicacaoBeneficio.PENDENTE, appAplicada.getStatus());
        assertThrows(IllegalStateException.class, appAplicada::aplicar);

        appAplicada.registrarCalculo(resultado);
        assertEquals(StatusAplicacaoBeneficio.CALCULADA, appAplicada.getStatus());
        assertEquals(40, appAplicada.getCustoFinal());
        assertThrows(IllegalStateException.class, () -> appAplicada.registrarCalculo(resultado));

        appAplicada.aplicar();
        assertEquals(StatusAplicacaoBeneficio.APLICADA, appAplicada.getStatus());
        assertThrows(IllegalStateException.class, () -> appAplicada.rejeitar("tarde demais"));

        var appRejeitada = AplicacaoBeneficio.pendente();
        appRejeitada.registrarCalculo(resultado);
        appRejeitada.rejeitar("Saldo insuficiente");
        assertEquals(StatusAplicacaoBeneficio.REJEITADA, appRejeitada.getStatus());
        assertEquals("Saldo insuficiente", appRejeitada.getMotivoRejeicao());
        assertThrows(IllegalStateException.class, appRejeitada::aplicar);
    }
}

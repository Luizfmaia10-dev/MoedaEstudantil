package moedaEstudantil.service.documento;

import moedaEstudantil.model.CategoriaVantagem;
import moedaEstudantil.model.TipoDocumentoResgate;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmissorDocumentoResgateTest {

    private ContextoDocumentoResgate contexto() {
        Date emissao = Date.from(Instant.parse("2026-12-03T12:00:00Z"));
        return new ContextoDocumentoResgate(42L, emissao,
                Date.from(emissao.toInstant().plus(30, ChronoUnit.DAYS)),
                "Ana", "Combo", "Cantina", "20% de desconto");
    }

    @Test
    void cadaEmissorCriaDocumentoDaCategoriaComDadosEspecificos() {
        DocumentoResgate restaurante = new EmissorCupomRestaurante().emitir(contexto());
        DocumentoResgate mensalidade = new EmissorComprovanteMensalidade().emitir(contexto());
        DocumentoResgate produto = new EmissorVoucherProduto().emitir(contexto());

        assertEquals(TipoDocumentoResgate.CUPOM_RESTAURANTE, restaurante.tipo());
        assertTrue(restaurante.conteudo().contains("20% de desconto"));
        assertTrue(restaurante.conteudo().contains("Cantina"));
        assertEquals(TipoDocumentoResgate.COMPROVANTE_MENSALIDADE, mensalidade.tipo());
        assertTrue(mensalidade.conteudo().contains("Ana"));
        assertEquals(TipoDocumentoResgate.VOUCHER_PRODUTO, produto.tipo());
        assertTrue(produto.conteudo().contains("Combo"));
        assertTrue(produto.conteudo().contains("retirada"));
    }

    @Test
    void geraCodigosUnicosEValidaContexto() {
        String primeiro = new EmissorVoucherProduto().emitir(contexto()).codigo();
        String segundo = new EmissorVoucherProduto().emitir(contexto()).codigo();

        assertTrue(primeiro.matches("DOC-[A-F0-9]{8}"));
        assertNotEquals(primeiro, segundo);
        assertThrows(IllegalArgumentException.class, () -> new EmissorVoucherProduto().emitir(
                new ContextoDocumentoResgate(null, new Date(), new Date(), "", "", "", "")));
    }

    @Test
    void seletorResolveBeansSemCondicionalERejeitaCategoriaAusente() {
        SeletorEmissorDocumento seletor = new SeletorEmissorDocumento(List.of(
                new EmissorCupomRestaurante(), new EmissorComprovanteMensalidade(), new EmissorVoucherProduto()));

        assertInstanceOf(EmissorCupomRestaurante.class, seletor.selecionar(CategoriaVantagem.RESTAURANTE));
        assertThrows(IllegalArgumentException.class, () -> seletor.selecionar(null));
    }
}

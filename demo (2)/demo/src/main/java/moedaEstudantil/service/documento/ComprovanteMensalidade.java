package moedaEstudantil.service.documento;

import moedaEstudantil.model.TipoDocumentoResgate;

import java.util.Date;

public record ComprovanteMensalidade(String codigo, Long resgateId, Date emissao, Date validade,
                                     String titulo, String conteudo) implements DocumentoResgate {
    @Override
    public TipoDocumentoResgate tipo() {
        return TipoDocumentoResgate.COMPROVANTE_MENSALIDADE;
    }
}

package moedaEstudantil.service.documento;

import moedaEstudantil.model.TipoDocumentoResgate;

import java.util.Date;

public interface DocumentoResgate {
    String codigo();
    Long resgateId();
    TipoDocumentoResgate tipo();
    Date emissao();
    Date validade();
    String titulo();
    String conteudo();
}

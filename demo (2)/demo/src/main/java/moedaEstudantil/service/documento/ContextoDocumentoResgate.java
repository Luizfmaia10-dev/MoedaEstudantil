package moedaEstudantil.service.documento;

import java.util.Date;

public record ContextoDocumentoResgate(
        Long resgateId,
        Date emissao,
        Date validade,
        String alunoNome,
        String vantagemNome,
        String empresaNome,
        String beneficio) {
}

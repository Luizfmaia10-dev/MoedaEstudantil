package moedaEstudantil.dto;

import moedaEstudantil.model.TipoDocumentoResgate;
import java.util.Date;

public record ResgateResultadoDTO(
        String codigoCupom,
        int saldoAtual,
        int custoOriginal,
        int desconto,
        int custoFinal,
        String tipoPolitica,
        String descricaoBeneficio,
        TipoDocumentoResgate tipoDocumento,
        Date validade,
        String tituloDocumento,
        String conteudoDocumento
) {}

package moedaEstudantil.dto;

import moedaEstudantil.model.TipoDocumentoResgate;
import moedaEstudantil.resgate.StatusResgate;
import java.util.Date;

public record ResgateResultadoDTO(
        Long resgateId,
        StatusResgate status,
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

package moedaEstudantil.dto;

public record ResgateResultadoDTO(
        String codigoCupom,
        int saldoAtual,
        int custoOriginal,
        int desconto,
        int custoFinal,
        String tipoPolitica,
        String descricaoBeneficio
) {}

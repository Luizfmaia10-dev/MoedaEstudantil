package moedaEstudantil.beneficio;

public record ResultadoBeneficio(
        int custoOriginal,
        int custoFinal,
        int desconto,
        TipoPoliticaBeneficio tipoPolitica,
        String descricaoAplicada
) {
    public static final int CUSTO_MINIMO_MOEDAS = 1;
}

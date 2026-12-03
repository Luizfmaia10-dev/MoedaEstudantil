package moedaEstudantil.beneficio;

public record ContextoBeneficio(
        int custoBase,
        ParametrosPoliticaBeneficio parametros,
        int saldoAluno,
        int pontuacaoAluno,
        long resgatesAnterioresAluno
) {
    public ContextoBeneficio {
        if (custoBase <= 0) {
            throw new IllegalArgumentException("O custo base da vantagem deve ser maior que zero.");
        }
        if (parametros == null) {
            parametros = new ParametrosPoliticaBeneficio();
        }
    }
}

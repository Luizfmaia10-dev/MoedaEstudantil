package moedaEstudantil.beneficio;

/**
 * Ciclo de vida da aplicacao de uma politica de beneficio durante o resgate:
 * PENDENTE -> CALCULADA -> APLICADA ou REJEITADA.
 */
public enum StatusAplicacaoBeneficio {
    PENDENTE,
    CALCULADA,
    APLICADA,
    REJEITADA
}

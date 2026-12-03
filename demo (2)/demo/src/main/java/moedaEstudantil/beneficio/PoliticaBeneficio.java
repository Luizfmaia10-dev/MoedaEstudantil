package moedaEstudantil.beneficio;

/**
 * Interface Strategy: encapsula o algoritmo de validacao e calculo de beneficio
 * aplicado ao custo em moedas de uma vantagem no momento do resgate.
 */
public interface PoliticaBeneficio {

    TipoPoliticaBeneficio tipo();

    void validarParametros(ParametrosPoliticaBeneficio parametros, int custoBase);

    ResultadoBeneficio calcular(ContextoBeneficio contexto);
}

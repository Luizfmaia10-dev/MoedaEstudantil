package moedaEstudantil.beneficio;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BeneficioProgressivo implements PoliticaBeneficio {

    public static final int PASSO_MINIMO = 1;
    public static final int PASSO_MAXIMO = 50;
    public static final int TETO_MAXIMO = 90;

    @Override
    public TipoPoliticaBeneficio tipo() {
        return TipoPoliticaBeneficio.PROGRESSIVO;
    }

    @Override
    public void validarParametros(ParametrosPoliticaBeneficio parametros, int custoBase) {
        Integer passo = parametros == null ? null : parametros.getPercentualPorResgate();
        Integer teto = parametros == null ? null : parametros.getPercentualMaximo();
        if (passo == null || passo < PASSO_MINIMO || passo > PASSO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe o percentual por resgate entre " + PASSO_MINIMO + "% e " + PASSO_MAXIMO + "%.");
        }
        if (teto == null || teto < passo || teto > TETO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O percentual maximo deve estar entre o percentual por resgate e " + TETO_MAXIMO + "%.");
        }
    }

    @Override
    public ResultadoBeneficio calcular(ContextoBeneficio contexto) {
        int custoBase = contexto.custoBase();
        int passo = contexto.parametros().getPercentualPorResgate() == null
                ? 0 : Math.max(0, contexto.parametros().getPercentualPorResgate());
        int teto = contexto.parametros().getPercentualMaximo() == null
                ? 0 : Math.max(0, Math.min(TETO_MAXIMO, contexto.parametros().getPercentualMaximo()));
        long resgates = Math.max(0L, contexto.resgatesAnterioresAluno());
        int percentualAplicado = (int) Math.min(teto, resgates * passo);

        int descontoBruto = (int) Math.round(custoBase * (percentualAplicado / 100.0));
        int custoFinal = Math.max(ResultadoBeneficio.CUSTO_MINIMO_MOEDAS, custoBase - descontoBruto);
        int descontoReal = custoBase - custoFinal;

        String descricao = resgates == 0 || percentualAplicado == 0
                ? "Benefício progressivo: 0% neste resgate (+" + passo + "% a cada resgate, até " + teto + "%)"
                : "Desconto progressivo de " + percentualAplicado + "% ("
                + resgates + (resgates == 1 ? " resgate anterior" : " resgates anteriores")
                + ", -" + descontoReal + " moedas)";
        return new ResultadoBeneficio(custoBase, custoFinal, descontoReal, tipo(), descricao);
    }
}

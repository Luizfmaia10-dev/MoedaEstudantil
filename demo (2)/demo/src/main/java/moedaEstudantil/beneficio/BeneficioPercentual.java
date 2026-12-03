package moedaEstudantil.beneficio;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BeneficioPercentual implements PoliticaBeneficio {

    public static final int PERCENTUAL_MINIMO = 1;
    public static final int PERCENTUAL_MAXIMO = 90;

    @Override
    public TipoPoliticaBeneficio tipo() {
        return TipoPoliticaBeneficio.PERCENTUAL;
    }

    @Override
    public void validarParametros(ParametrosPoliticaBeneficio parametros, int custoBase) {
        Integer percentual = parametros == null ? null : parametros.getValorDesconto();
        if (percentual == null || percentual < PERCENTUAL_MINIMO || percentual > PERCENTUAL_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Para politica percentual, informe um desconto entre "
                            + PERCENTUAL_MINIMO + "% e " + PERCENTUAL_MAXIMO + "%.");
        }
    }

    @Override
    public ResultadoBeneficio calcular(ContextoBeneficio contexto) {
        int custoBase = contexto.custoBase();
        Integer configurado = contexto.parametros().getValorDesconto();
        int percentual = configurado == null ? 0 : Math.max(0, Math.min(PERCENTUAL_MAXIMO, configurado));
        int descontoBruto = (int) Math.round(custoBase * (percentual / 100.0));
        int custoFinal = Math.max(ResultadoBeneficio.CUSTO_MINIMO_MOEDAS, custoBase - descontoBruto);
        int descontoReal = custoBase - custoFinal;
        String descricao = descontoReal > 0
                ? "Desconto percentual de " + percentual + "% (-" + descontoReal + " moedas)"
                : "Desconto percentual de " + percentual + "% (custo mínimo de 1 moeda)";
        return new ResultadoBeneficio(custoBase, custoFinal, descontoReal, tipo(), descricao);
    }
}

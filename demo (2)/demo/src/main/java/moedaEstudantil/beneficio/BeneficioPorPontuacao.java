package moedaEstudantil.beneficio;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BeneficioPorPontuacao implements PoliticaBeneficio {

    public static final int PERCENTUAL_MINIMO = 1;
    public static final int PERCENTUAL_MAXIMO = 90;

    @Override
    public TipoPoliticaBeneficio tipo() {
        return TipoPoliticaBeneficio.POR_PONTUACAO;
    }

    @Override
    public void validarParametros(ParametrosPoliticaBeneficio parametros, int custoBase) {
        Integer pontuacaoMinima = parametros == null ? null : parametros.getPontuacaoMinima();
        Integer percentual = parametros == null ? null : parametros.getValorDesconto();
        if (pontuacaoMinima == null || pontuacaoMinima <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Para politica por pontuacao, informe uma pontuacao minima maior que zero.");
        }
        if (percentual == null || percentual < PERCENTUAL_MINIMO || percentual > PERCENTUAL_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Para politica por pontuacao, informe um desconto entre "
                            + PERCENTUAL_MINIMO + "% e " + PERCENTUAL_MAXIMO + "%.");
        }
    }

    @Override
    public ResultadoBeneficio calcular(ContextoBeneficio contexto) {
        int custoBase = contexto.custoBase();
        int minima = contexto.parametros().getPontuacaoMinima() == null
                ? Integer.MAX_VALUE : contexto.parametros().getPontuacaoMinima();
        int percentual = contexto.parametros().getValorDesconto() == null
                ? 0 : Math.max(0, Math.min(PERCENTUAL_MAXIMO, contexto.parametros().getValorDesconto()));
        int pontuacao = Math.max(0, contexto.pontuacaoAluno());

        if (pontuacao < minima) {
            String descricao = "Desconto por pontuação indisponível (" + pontuacao + "/" + minima
                    + " moedas recebidas para " + percentual + "% de desconto)";
            return new ResultadoBeneficio(custoBase, custoBase, 0, tipo(), descricao);
        }

        int descontoBruto = (int) Math.round(custoBase * (percentual / 100.0));
        int custoFinal = Math.max(ResultadoBeneficio.CUSTO_MINIMO_MOEDAS, custoBase - descontoBruto);
        int descontoReal = custoBase - custoFinal;
        String descricao = descontoReal > 0
                ? "Desconto por pontuação de " + percentual + "% (" + pontuacao + "/" + minima
                + " moedas recebidas, -" + descontoReal + " moedas)"
                : "Desconto por pontuação de " + percentual + "% (custo mínimo de 1 moeda)";
        return new ResultadoBeneficio(custoBase, custoFinal, descontoReal, tipo(), descricao);
    }
}

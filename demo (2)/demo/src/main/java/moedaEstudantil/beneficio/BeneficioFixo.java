package moedaEstudantil.beneficio;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BeneficioFixo implements PoliticaBeneficio {

    @Override
    public TipoPoliticaBeneficio tipo() {
        return TipoPoliticaBeneficio.FIXO;
    }

    @Override
    public void validarParametros(ParametrosPoliticaBeneficio parametros, int custoBase) {
        int desconto = parametros == null || parametros.getValorDesconto() == null
                ? 0 : parametros.getValorDesconto();
        if (desconto < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O desconto fixo nao pode ser negativo.");
        }
        if (desconto >= custoBase) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O desconto fixo deve ser menor que o custo base da vantagem.");
        }
    }

    @Override
    public ResultadoBeneficio calcular(ContextoBeneficio contexto) {
        int custoBase = contexto.custoBase();
        Integer configurado = contexto.parametros().getValorDesconto();
        int descontoSolicitado = configurado == null ? 0 : Math.max(0, configurado);
        int custoFinal = Math.max(ResultadoBeneficio.CUSTO_MINIMO_MOEDAS, custoBase - descontoSolicitado);
        int descontoReal = custoBase - custoFinal;
        String descricao = descontoReal > 0
                ? "Desconto fixo de " + descontoReal + (descontoReal == 1 ? " moeda" : " moedas")
                : "Preço padrão (sem desconto)";
        return new ResultadoBeneficio(custoBase, custoFinal, descontoReal, tipo(), descricao);
    }
}

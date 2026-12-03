package moedaEstudantil.beneficio;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Contexto do padrao Strategy: delega validacao e calculo a estrategia correspondente
 * sem cadeias crescentes de condicionais (if/switch).
 */
@Component
public class CalculadoraBeneficio {

    private final Map<TipoPoliticaBeneficio, PoliticaBeneficio> estrategias = new EnumMap<>(TipoPoliticaBeneficio.class);

    public CalculadoraBeneficio(List<PoliticaBeneficio> politicas) {
        for (PoliticaBeneficio politica : politicas) {
            estrategias.put(politica.tipo(), politica);
        }
    }

    /** Fabrica conveniente para testes unitarios sem subir o contexto Spring. */
    public static CalculadoraBeneficio padrao() {
        return new CalculadoraBeneficio(List.of(
                new BeneficioFixo(),
                new BeneficioPercentual(),
                new BeneficioProgressivo(),
                new BeneficioPorPontuacao()
        ));
    }

    public PoliticaBeneficio resolver(TipoPoliticaBeneficio tipo) {
        TipoPoliticaBeneficio efetivo = tipo == null ? TipoPoliticaBeneficio.FIXO : tipo;
        PoliticaBeneficio estrategia = estrategias.get(efetivo);
        if (estrategia == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Politica de beneficio nao suportada: " + efetivo);
        }
        return estrategia;
    }

    public void validar(TipoPoliticaBeneficio tipo, ParametrosPoliticaBeneficio parametros, int custoBase) {
        resolver(tipo).validarParametros(parametros, custoBase);
    }

    public ResultadoBeneficio calcular(TipoPoliticaBeneficio tipo, ContextoBeneficio contexto) {
        return calcular(resolver(tipo), contexto);
    }

    /** Permite passar diretamente qualquer estrategia concreta (forma classica do Strategy). */
    public ResultadoBeneficio calcular(PoliticaBeneficio estrategia, ContextoBeneficio contexto) {
        Objects.requireNonNull(estrategia, "A estrategia de beneficio e obrigatoria.");
        Objects.requireNonNull(contexto, "O contexto de beneficio e obrigatorio.");
        return estrategia.calcular(contexto);
    }
}

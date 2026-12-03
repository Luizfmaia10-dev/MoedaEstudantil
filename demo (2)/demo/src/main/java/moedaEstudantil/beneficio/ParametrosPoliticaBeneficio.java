package moedaEstudantil.beneficio;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Parametros configuraveis da politica de beneficio associada a uma Vantagem.
 * Cada estrategia utiliza e valida apenas os campos relevantes ao seu algoritmo.
 */
@Embeddable
public class ParametrosPoliticaBeneficio {

    @Column(name = "politica_valor_desconto")
    private Integer valorDesconto;

    @Column(name = "politica_percentual_por_resgate")
    private Integer percentualPorResgate;

    @Column(name = "politica_percentual_maximo")
    private Integer percentualMaximo;

    @Column(name = "politica_pontuacao_minima")
    private Integer pontuacaoMinima;

    public ParametrosPoliticaBeneficio() {}

    public ParametrosPoliticaBeneficio(Integer valorDesconto, Integer percentualPorResgate,
                                       Integer percentualMaximo, Integer pontuacaoMinima) {
        this.valorDesconto = valorDesconto;
        this.percentualPorResgate = percentualPorResgate;
        this.percentualMaximo = percentualMaximo;
        this.pontuacaoMinima = pontuacaoMinima;
    }

    public static ParametrosPoliticaBeneficio fixo(int descontoMoedas) {
        return new ParametrosPoliticaBeneficio(descontoMoedas, null, null, null);
    }

    public static ParametrosPoliticaBeneficio percentual(int percentualDesconto) {
        return new ParametrosPoliticaBeneficio(percentualDesconto, null, null, null);
    }

    public static ParametrosPoliticaBeneficio progressivo(int percentualPorResgate, int percentualMaximo) {
        return new ParametrosPoliticaBeneficio(null, percentualPorResgate, percentualMaximo, null);
    }

    public static ParametrosPoliticaBeneficio porPontuacao(int pontuacaoMinima, int percentualDesconto) {
        return new ParametrosPoliticaBeneficio(percentualDesconto, null, null, pontuacaoMinima);
    }

    public Integer getValorDesconto() { return valorDesconto; }
    public void setValorDesconto(Integer valorDesconto) { this.valorDesconto = valorDesconto; }

    public Integer getPercentualPorResgate() { return percentualPorResgate; }
    public void setPercentualPorResgate(Integer percentualPorResgate) { this.percentualPorResgate = percentualPorResgate; }

    public Integer getPercentualMaximo() { return percentualMaximo; }
    public void setPercentualMaximo(Integer percentualMaximo) { this.percentualMaximo = percentualMaximo; }

    public Integer getPontuacaoMinima() { return pontuacaoMinima; }
    public void setPontuacaoMinima(Integer pontuacaoMinima) { this.pontuacaoMinima = pontuacaoMinima; }
}

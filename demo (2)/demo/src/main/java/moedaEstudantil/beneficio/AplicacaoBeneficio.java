package moedaEstudantil.beneficio;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;

/**
 * Snapshot imutavel da aplicacao de beneficio gravado no ResgateVantagem,
 * acompanhando a maquina de estados: PENDENTE -> CALCULADA -> APLICADA | REJEITADA.
 */
@Embeddable
public class AplicacaoBeneficio {

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "beneficio_status", length = 20)
    private StatusAplicacaoBeneficio status;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "beneficio_tipo_politica", length = 30)
    private TipoPoliticaBeneficio tipoPolitica;

    @Column(name = "beneficio_custo_original")
    private Integer custoOriginal;

    @Column(name = "beneficio_desconto")
    private Integer desconto;

    @Column(name = "beneficio_custo_final")
    private Integer custoFinal;

    @Column(name = "beneficio_descricao", length = 255)
    private String descricaoAplicada;

    @Column(name = "beneficio_motivo_rejeicao", length = 255)
    private String motivoRejeicao;

    protected AplicacaoBeneficio() {}

    public static AplicacaoBeneficio pendente() {
        AplicacaoBeneficio app = new AplicacaoBeneficio();
        app.status = StatusAplicacaoBeneficio.PENDENTE;
        return app;
    }

    public void registrarCalculo(ResultadoBeneficio resultado) {
        if (this.status != StatusAplicacaoBeneficio.PENDENTE) {
            throw new IllegalStateException("A aplicacao de beneficio so pode ser calculada a partir do estado PENDENTE.");
        }
        Objects.requireNonNull(resultado, "Resultado do beneficio e obrigatorio.");
        this.tipoPolitica = resultado.tipoPolitica();
        this.custoOriginal = resultado.custoOriginal();
        this.desconto = resultado.desconto();
        this.custoFinal = resultado.custoFinal();
        this.descricaoAplicada = resultado.descricaoAplicada();
        this.status = StatusAplicacaoBeneficio.CALCULADA;
    }

    public void aplicar() {
        if (this.status != StatusAplicacaoBeneficio.CALCULADA) {
            throw new IllegalStateException("A aplicacao de beneficio so pode ser aplicada a partir do estado CALCULADA.");
        }
        this.status = StatusAplicacaoBeneficio.APLICADA;
    }

    public void rejeitar(String motivo) {
        if (this.status != StatusAplicacaoBeneficio.PENDENTE && this.status != StatusAplicacaoBeneficio.CALCULADA) {
            throw new IllegalStateException("Nao e possivel rejeitar uma aplicacao de beneficio no estado " + this.status + ".");
        }
        this.motivoRejeicao = motivo;
        this.status = StatusAplicacaoBeneficio.REJEITADA;
    }

    public StatusAplicacaoBeneficio getStatus() { return status; }
    public TipoPoliticaBeneficio getTipoPolitica() { return tipoPolitica; }
    public Integer getCustoOriginal() { return custoOriginal; }
    public Integer getDesconto() { return desconto; }
    public Integer getCustoFinal() { return custoFinal; }
    public String getDescricaoAplicada() { return descricaoAplicada; }
    public String getMotivoRejeicao() { return motivoRejeicao; }
}

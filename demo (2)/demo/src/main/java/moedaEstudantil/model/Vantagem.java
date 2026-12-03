package moedaEstudantil.model;

import jakarta.persistence.*;
import moedaEstudantil.beneficio.ParametrosPoliticaBeneficio;
import moedaEstudantil.beneficio.TipoPoliticaBeneficio;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "vantagem")
public class Vantagem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String descricao;
    private String fotoUrl;
    private Integer custoMoedas;

    @Enumerated(EnumType.STRING)
    private CategoriaVantagem categoria = CategoriaVantagem.PRODUTO;

    // Exclusao logica: preserva o historico de resgates que referenciam a vantagem
    private Boolean ativa = true;

    // Estrategia de calculo de beneficio escolhida pela empresa parceira
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tipo_politica", length = 30)
    private TipoPoliticaBeneficio tipoPolitica = TipoPoliticaBeneficio.FIXO;

    @Embedded
    private ParametrosPoliticaBeneficio parametrosPolitica = new ParametrosPoliticaBeneficio();

    @ManyToOne
    @JoinColumn(name = "empresa_id")
    private EmpresaParceira empresa;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
    public Integer getCustoMoedas() { return custoMoedas; }
    public void setCustoMoedas(Integer custoMoedas) { this.custoMoedas = custoMoedas; }
    public CategoriaVantagem getCategoria() { return categoria == null ? CategoriaVantagem.PRODUTO : categoria; }
    public void setCategoria(CategoriaVantagem categoria) { this.categoria = categoria; }
    public Boolean getAtiva() { return ativa == null || ativa; }
    public void setAtiva(Boolean ativa) { this.ativa = ativa; }
    public TipoPoliticaBeneficio getTipoPolitica() {
        return tipoPolitica == null ? TipoPoliticaBeneficio.FIXO : tipoPolitica;
    }
    public void setTipoPolitica(TipoPoliticaBeneficio tipoPolitica) {
        this.tipoPolitica = tipoPolitica == null ? TipoPoliticaBeneficio.FIXO : tipoPolitica;
    }
    public ParametrosPoliticaBeneficio getParametrosPolitica() {
        return parametrosPolitica == null ? new ParametrosPoliticaBeneficio() : parametrosPolitica;
    }
    public void setParametrosPolitica(ParametrosPoliticaBeneficio parametrosPolitica) {
        this.parametrosPolitica = parametrosPolitica == null ? new ParametrosPoliticaBeneficio() : parametrosPolitica;
    }
    public EmpresaParceira getEmpresa() { return empresa; }
    public void setEmpresa(EmpresaParceira empresa) { this.empresa = empresa; }
}

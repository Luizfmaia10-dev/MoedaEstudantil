package moedaEstudantil.dto;

import moedaEstudantil.model.CategoriaVantagem;

public class VantagemDTO {
    private Long id;
    private String nome;
    private String descricao;
    private String fotoUrl;
    private Integer custoMoedas;
    private Boolean ativa;
    private String tipoPolitica;
    private Integer valorDesconto;
    private Integer percentualPorResgate;
    private Integer percentualMaximo;
    private Integer pontuacaoMinima;
    private Long empresaId;
    private String empresaNome;
    private CategoriaVantagem categoria;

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

    public Boolean getAtiva() { return ativa; }
    public void setAtiva(Boolean ativa) { this.ativa = ativa; }

    public String getTipoPolitica() { return tipoPolitica; }
    public void setTipoPolitica(String tipoPolitica) { this.tipoPolitica = tipoPolitica; }

    public Integer getValorDesconto() { return valorDesconto; }
    public void setValorDesconto(Integer valorDesconto) { this.valorDesconto = valorDesconto; }

    public Integer getPercentualPorResgate() { return percentualPorResgate; }
    public void setPercentualPorResgate(Integer percentualPorResgate) { this.percentualPorResgate = percentualPorResgate; }

    public Integer getPercentualMaximo() { return percentualMaximo; }
    public void setPercentualMaximo(Integer percentualMaximo) { this.percentualMaximo = percentualMaximo; }

    public Integer getPontuacaoMinima() { return pontuacaoMinima; }
    public void setPontuacaoMinima(Integer pontuacaoMinima) { this.pontuacaoMinima = pontuacaoMinima; }

    public Long getEmpresaId() { return empresaId; }
    public void setEmpresaId(Long empresaId) { this.empresaId = empresaId; }

    public String getEmpresaNome() { return empresaNome; }
    public void setEmpresaNome(String empresaNome) { this.empresaNome = empresaNome; }

    public CategoriaVantagem getCategoria() { return categoria; }
    public void setCategoria(CategoriaVantagem categoria) { this.categoria = categoria; }
}

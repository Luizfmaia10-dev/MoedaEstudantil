package moedaEstudantil.model;

import jakarta.persistence.*;
import moedaEstudantil.beneficio.AplicacaoBeneficio;
import moedaEstudantil.resgate.StatusResgate;

@Entity
@DiscriminatorValue("RESGATE")
public class ResgateVantagem extends TransacaoGeral {
    @Enumerated(EnumType.STRING)
    @Column(name = "status_resgate")
    private StatusResgate status = StatusResgate.SOLICITADO;

    @Column(name = "codigo_cupom", unique = true)
    private String codigoCupom;

    @Enumerated(EnumType.STRING)
    private TipoDocumentoResgate tipoDocumento;

    private java.util.Date dataValidadeDocumento;

    @Lob
    @Column(length = 10000)
    private String conteudoDocumento;

    private String tituloDocumento;

    @ManyToOne
    @JoinColumn(name = "aluno_id")
    private Aluno aluno;

    @ManyToOne
    @JoinColumn(name = "vantagem_id")
    private Vantagem vantagem;

    // Snapshot imutavel da politica aplicada no momento do resgate
    @Embedded
    private AplicacaoBeneficio aplicacaoBeneficio;

    public String getCodigoCupom() { return codigoCupom; }
    public void setCodigoCupom(String codigoCupom) { this.codigoCupom = codigoCupom; }
    public TipoDocumentoResgate getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(TipoDocumentoResgate tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public java.util.Date getDataValidadeDocumento() { return dataValidadeDocumento; }
    public void setDataValidadeDocumento(java.util.Date dataValidadeDocumento) { this.dataValidadeDocumento = dataValidadeDocumento; }
    public String getConteudoDocumento() { return conteudoDocumento; }
    public void setConteudoDocumento(String conteudoDocumento) { this.conteudoDocumento = conteudoDocumento; }
    public String getTituloDocumento() { return tituloDocumento; }
    public void setTituloDocumento(String tituloDocumento) { this.tituloDocumento = tituloDocumento; }
    public Aluno getAluno() { return aluno; }
    public void setAluno(Aluno aluno) { this.aluno = aluno; }
    public Vantagem getVantagem() { return vantagem; }
    public void setVantagem(Vantagem vantagem) { this.vantagem = vantagem; }
    public AplicacaoBeneficio getAplicacaoBeneficio() { return aplicacaoBeneficio; }
    public void setAplicacaoBeneficio(AplicacaoBeneficio aplicacaoBeneficio) { this.aplicacaoBeneficio = aplicacaoBeneficio; }
    public StatusResgate getStatus() {
        return status == null ? StatusResgate.AGUARDANDO_UTILIZACAO : status;
    }
    public void setStatus(StatusResgate status) { this.status = status; }
}

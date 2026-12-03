package moedaEstudantil.model;

import jakarta.persistence.*;
import moedaEstudantil.beneficio.AplicacaoBeneficio;

@Entity
@DiscriminatorValue("RESGATE")
public class ResgateVantagem extends TransacaoGeral {
    private String codigoCupom;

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
    public Aluno getAluno() { return aluno; }
    public void setAluno(Aluno aluno) { this.aluno = aluno; }
    public Vantagem getVantagem() { return vantagem; }
    public void setVantagem(Vantagem vantagem) { this.vantagem = vantagem; }
    public AplicacaoBeneficio getAplicacaoBeneficio() { return aplicacaoBeneficio; }
    public void setAplicacaoBeneficio(AplicacaoBeneficio aplicacaoBeneficio) { this.aplicacaoBeneficio = aplicacaoBeneficio; }
}

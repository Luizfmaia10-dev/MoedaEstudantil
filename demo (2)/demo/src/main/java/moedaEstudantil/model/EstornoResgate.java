package moedaEstudantil.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Mantem o debito original e registra separadamente a devolucao das moedas. */
@Entity
@DiscriminatorValue("ESTORNO_RESGATE")
public class EstornoResgate extends TransacaoGeral {
    @ManyToOne
    @JoinColumn(name = "resgate_origem_id", unique = true)
    private ResgateVantagem resgate;

    public ResgateVantagem getResgate() { return resgate; }
    public void setResgate(ResgateVantagem resgate) { this.resgate = resgate; }
}

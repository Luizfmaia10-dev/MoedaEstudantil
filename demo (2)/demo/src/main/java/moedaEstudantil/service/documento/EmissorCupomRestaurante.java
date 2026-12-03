package moedaEstudantil.service.documento;

import moedaEstudantil.model.CategoriaVantagem;
import org.springframework.stereotype.Component;

@Component
public class EmissorCupomRestaurante extends EmissorDocumentoResgate {
    @Override
    public CategoriaVantagem categoria() {
        return CategoriaVantagem.RESTAURANTE;
    }

    @Override
    protected DocumentoResgate criarDocumento(ContextoDocumentoResgate c, String codigo) {
        String conteudo = "Codigo: " + codigo + "\nResgate: " + c.resgateId()
                + "\nAluno: " + c.alunoNome() + "\nRestaurante: " + c.empresaNome()
                + "\nVantagem: " + c.vantagemNome() + "\nDesconto/beneficio: " + c.beneficio()
                + "\nInstrucoes de uso: apresente este cupom no estabelecimento antes do pagamento.";
        return new CupomRestaurante(codigo, c.resgateId(), c.emissao(), c.validade(),
                "Cupom de restaurante - " + c.vantagemNome(), conteudo);
    }
}

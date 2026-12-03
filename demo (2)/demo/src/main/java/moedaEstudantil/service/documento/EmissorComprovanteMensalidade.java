package moedaEstudantil.service.documento;

import moedaEstudantil.model.CategoriaVantagem;
import org.springframework.stereotype.Component;

@Component
public class EmissorComprovanteMensalidade extends EmissorDocumentoResgate {
    @Override
    public CategoriaVantagem categoria() {
        return CategoriaVantagem.MENSALIDADE;
    }

    @Override
    protected DocumentoResgate criarDocumento(ContextoDocumentoResgate c, String codigo) {
        String conteudo = "Codigo: " + codigo + "\nResgate: " + c.resgateId()
                + "\nAluno: " + c.alunoNome() + "\nEmpresa: " + c.empresaNome()
                + "\nMensalidade: " + c.vantagemNome() + "\nValor/descricao do beneficio: " + c.beneficio()
                + "\nEste comprovante identifica o aluno beneficiado.";
        return new ComprovanteMensalidade(codigo, c.resgateId(), c.emissao(), c.validade(),
                "Comprovante de beneficio em mensalidade - " + c.vantagemNome(), conteudo);
    }
}

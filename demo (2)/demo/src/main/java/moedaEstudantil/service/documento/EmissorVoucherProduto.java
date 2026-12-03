package moedaEstudantil.service.documento;

import moedaEstudantil.model.CategoriaVantagem;
import org.springframework.stereotype.Component;

@Component
public class EmissorVoucherProduto extends EmissorDocumentoResgate {
    @Override
    public CategoriaVantagem categoria() {
        return CategoriaVantagem.PRODUTO;
    }

    @Override
    protected DocumentoResgate criarDocumento(ContextoDocumentoResgate c, String codigo) {
        String conteudo = "Codigo: " + codigo + "\nResgate: " + c.resgateId()
                + "\nAluno: " + c.alunoNome() + "\nProduto: " + c.vantagemNome()
                + "\nEmpresa: " + c.empresaNome() + "\nDescricao: " + c.beneficio()
                + "\nInstrucoes de retirada: apresente este voucher na empresa parceira.";
        return new VoucherProduto(codigo, c.resgateId(), c.emissao(), c.validade(),
                "Voucher de produto - " + c.vantagemNome(), conteudo);
    }
}

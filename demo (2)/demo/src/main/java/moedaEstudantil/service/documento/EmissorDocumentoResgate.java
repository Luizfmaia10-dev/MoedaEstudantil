package moedaEstudantil.service.documento;

import moedaEstudantil.model.CategoriaVantagem;

import java.util.UUID;

public abstract class EmissorDocumentoResgate {

    public final DocumentoResgate emitir(ContextoDocumentoResgate contexto) {
        validar(contexto);
        String codigo = "DOC-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 8).toUpperCase();
        return criarDocumento(contexto, codigo);
    }

    public abstract CategoriaVantagem categoria();

    protected abstract DocumentoResgate criarDocumento(ContextoDocumentoResgate contexto, String codigo);

    private void validar(ContextoDocumentoResgate c) {
        if (c == null || c.resgateId() == null || c.emissao() == null || c.validade() == null
                || vazio(c.alunoNome()) || vazio(c.vantagemNome()) || vazio(c.empresaNome()) || vazio(c.beneficio())) {
            throw new IllegalArgumentException("Contexto do documento incompleto.");
        }
        if (!c.validade().after(c.emissao())) {
            throw new IllegalArgumentException("A validade deve ser posterior a emissao.");
        }
    }

    private boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}

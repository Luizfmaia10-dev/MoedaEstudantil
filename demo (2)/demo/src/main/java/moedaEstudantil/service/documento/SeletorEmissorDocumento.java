package moedaEstudantil.service.documento;

import moedaEstudantil.model.CategoriaVantagem;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class SeletorEmissorDocumento {
    private final Map<CategoriaVantagem, EmissorDocumentoResgate> emissores;

    public SeletorEmissorDocumento(List<EmissorDocumentoResgate> implementacoes) {
        EnumMap<CategoriaVantagem, EmissorDocumentoResgate> mapa = new EnumMap<>(CategoriaVantagem.class);
        for (EmissorDocumentoResgate emissor : implementacoes) {
            if (mapa.put(emissor.categoria(), emissor) != null) {
                throw new IllegalStateException("Mais de um emissor para " + emissor.categoria());
            }
        }
        this.emissores = Map.copyOf(mapa);
    }

    public EmissorDocumentoResgate selecionar(CategoriaVantagem categoria) {
        EmissorDocumentoResgate emissor = categoria == null ? null : emissores.get(categoria);
        if (emissor == null) throw new IllegalArgumentException("Categoria sem emissor: " + categoria);
        return emissor;
    }
}

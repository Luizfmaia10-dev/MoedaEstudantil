package moedaEstudantil.dto;

import moedaEstudantil.model.CategoriaVantagem;
import java.util.List;

public record CatalogoVantagemDTO(Long alunoId, String alunoNome, int saldo, List<Item> vantagens) {
    public record Item(
            Long id,
            String nome,
            String descricao,
            String fotoUrl,
            int custoMoedas,
            int custoOriginal,
            int desconto,
            String tipoPolitica,
            String descricaoBeneficio,
            Long empresaId,
            String empresaNome,
            CategoriaVantagem categoria
    ) {}
}

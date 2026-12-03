package moedaEstudantil.repository;

import moedaEstudantil.model.TransacaoGeral;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransacaoRepository extends JpaRepository<TransacaoGeral, Long> {
    List<TransacaoGeral> findByContaIdOrderByDataHoraDescIdDesc(Long contaId);

    @Query("select count(r) from ResgateVantagem r where r.aluno.id = :alunoId")
    long countResgatesByAlunoId(@Param("alunoId") Long alunoId);

    @Query("select coalesce(sum(e.quantidade), 0) from Envio e "
            + "where e.aluno.id = :alunoId and e.tipoMovimentacao = moedaEstudantil.model.TipoTransacao.ENTRADA")
    Long somarMoedasRecebidasPorAlunoId(@Param("alunoId") Long alunoId);
}

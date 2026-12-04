package moedaEstudantil.repository;

import jakarta.persistence.LockModeType;
import moedaEstudantil.model.TransacaoGeral;
import moedaEstudantil.model.ResgateVantagem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransacaoRepository extends JpaRepository<TransacaoGeral, Long> {
    List<TransacaoGeral> findByContaIdOrderByDataHoraDescIdDesc(Long contaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ResgateVantagem r where r.id = :id")
    Optional<ResgateVantagem> findResgateById(@Param("id") Long id);

    @Query("select count(r) from ResgateVantagem r where r.aluno.id = :alunoId")
    long countResgatesByAlunoId(@Param("alunoId") Long alunoId);

    @Query("select coalesce(sum(e.quantidade), 0) from Envio e "
            + "where e.aluno.id = :alunoId and e.tipoMovimentacao = moedaEstudantil.model.TipoTransacao.ENTRADA")
    Long somarMoedasRecebidasPorAlunoId(@Param("alunoId") Long alunoId);
}

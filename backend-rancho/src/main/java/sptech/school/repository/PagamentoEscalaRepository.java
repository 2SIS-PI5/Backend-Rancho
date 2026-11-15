package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.PagamentoEscala;

import java.util.List;

public interface PagamentoEscalaRepository extends JpaRepository<PagamentoEscala, Long> {

    boolean existsByEscalaFuncionarioId(Long escalaFuncionarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
         SELECT ef FROM EscalaFuncionario ef
         WHERE NOT EXISTS (
         SELECT pe
         FROM PagamentoEscala pe
         WHERE pe.escalaFuncionario.id = ef.id
         )
         ORDER BY ef.funcionario.nome, ef.escala.dataEscala
    """)
    List<EscalaFuncionario> findEscalasAindaNaoPagas();

    boolean existsByEscalaFuncionarioEscalaId(Long escalaId);
}

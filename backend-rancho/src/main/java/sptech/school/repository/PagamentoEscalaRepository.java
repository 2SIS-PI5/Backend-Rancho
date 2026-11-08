package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.PagamentoEscala;

import java.util.List;
import java.time.LocalDate;

public interface PagamentoEscalaRepository extends JpaRepository<PagamentoEscala, Long> {

    boolean existsByEscalaFuncionarioId(Long escalaFuncionarioId);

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

    @Query("""
        SELECT ef FROM EscalaFuncionario ef
        JOIN FETCH ef.escala e
        JOIN FETCH ef.funcionario f
        LEFT JOIN FETCH f.setor
        WHERE e.dataEscala BETWEEN :inicio AND :fim
          AND e.dataEscala <= :hoje
          AND NOT EXISTS (
            SELECT pe FROM PagamentoEscala pe
            WHERE pe.escalaFuncionario.id = ef.id
          )
        ORDER BY f.nome, e.dataEscala
        """)
    List<EscalaFuncionario> findEscalasSemPagamento(LocalDate inicio, LocalDate fim, LocalDate hoje);

    @Query("""
        SELECT COUNT(ef) FROM EscalaFuncionario ef
        WHERE ef.escala.dataEscala <= :hoje
          AND ef.escala.dataEscala > :fim
          AND NOT EXISTS (
            SELECT pe FROM PagamentoEscala pe
            WHERE pe.escalaFuncionario.id = ef.id
          )
        """)
    long countEscalasSemPagamentoDepois(LocalDate fim, LocalDate hoje);

    @Query("""
        SELECT MIN(ef.escala.dataEscala) FROM EscalaFuncionario ef
        WHERE ef.escala.dataEscala <= :hoje
          AND NOT EXISTS (
            SELECT pe FROM PagamentoEscala pe
            WHERE pe.escalaFuncionario.id = ef.id
          )
        """)
    LocalDate menorEscalaSemPagamento(LocalDate hoje);

    boolean existsByEscalaFuncionarioEscalaId(Long escalaId);
}

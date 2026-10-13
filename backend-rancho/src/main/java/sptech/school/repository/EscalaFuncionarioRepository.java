package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sptech.school.entity.EscalaFuncionario;

import java.time.LocalDate;
import java.util.List;

public interface EscalaFuncionarioRepository
        extends JpaRepository<EscalaFuncionario, Long> {

    List<EscalaFuncionario> findByEscalaId(Long escalaId);

    @Query("""
    SELECT COUNT(DISTINCT ef.funcionario.id)
    FROM EscalaFuncionario ef
    WHERE ef.escala.dataEscala BETWEEN :inicio AND :fim
    """)
    Long contarFuncionariosNoPeriodo(
            LocalDate inicio,
            LocalDate fim
    );

    @Query("""
    SELECT ef
    FROM EscalaFuncionario ef
    JOIN FETCH ef.escala e
    JOIN FETCH ef.funcionario f
    WHERE e.dataEscala BETWEEN :inicio AND :fim
    ORDER BY e.dataEscala, f.nome
    """)
    List<EscalaFuncionario> buscarPorPeriodo(
            LocalDate inicio,
            LocalDate fim
    );


}
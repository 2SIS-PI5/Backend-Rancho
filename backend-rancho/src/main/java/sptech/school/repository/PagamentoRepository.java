package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sptech.school.entity.Pagamento;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    Optional<Pagamento> findTopByLoteGeracaoIsNotNullOrderByIdDesc();

    @Query("""
        SELECT p
        FROM Pagamento p
        JOIN FETCH p.funcionario f
        JOIN FETCH f.setor
        WHERE p.loteGeracao = :lote
        ORDER BY p.periodoInicio ASC, p.id ASC
        """)
    List<Pagamento> buscarPorLote(String lote);

    @Query("""
    SELECT DISTINCT p
    FROM Pagamento p
    JOIN FETCH p.funcionario f
    JOIN FETCH p.escalas pe
    JOIN FETCH pe.escalaFuncionario ef
    JOIN FETCH ef.escala e
    WHERE p.status = 'PAGO'
      AND e.dataEscala BETWEEN :inicio AND :fim
""")
    List<Pagamento> buscarPagosPelasDatasTrabalhadas(
            LocalDate inicio,
            LocalDate fim
    );

    @Query("""
        SELECT DISTINCT p
        FROM Pagamento p
        JOIN FETCH p.funcionario f
        JOIN FETCH p.escalas pe
        JOIN FETCH pe.escalaFuncionario ef
        JOIN FETCH ef.escala e
        WHERE e.dataEscala BETWEEN :inicio AND :fim
        """)
    List<Pagamento> buscarParaRelatorio(LocalDate inicio, LocalDate fim);
}
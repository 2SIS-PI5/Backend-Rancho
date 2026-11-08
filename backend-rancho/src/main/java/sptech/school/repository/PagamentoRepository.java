package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sptech.school.entity.Pagamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    @Query("""
    SELECT COALESCE(SUM(p.valor), 0) FROM Pagamento p
    WHERE p.formaPagamento = 'PIX' AND p.status = 'PAGO'
      AND p.periodoInicio BETWEEN :inicio AND :fim
    """)
    BigDecimal somarPagoPix(
            LocalDate inicio,
            LocalDate fim
    );

    @Query("""
    SELECT COALESCE(SUM(p.valor), 0) FROM Pagamento p
    WHERE p.formaPagamento = 'DINHEIRO' AND p.status = 'PAGO'
      AND p.periodoInicio BETWEEN :inicio AND :fim
    """)
    BigDecimal somarPagoDinheiro(
            LocalDate inicio,
            LocalDate fim
    );

    @Query("""
    SELECT COALESCE(SUM(p.valor), 0) FROM Pagamento p
    WHERE p.periodoInicio BETWEEN :inicio AND :fim
    """)
    BigDecimal somarCustoTotalMO(
            LocalDate inicio,
            LocalDate fim
    );

    Optional<Pagamento> findTopByOrderByIdDesc();

    @Query("""
        SELECT DISTINCT p FROM Pagamento p
        JOIN FETCH p.funcionario f
        LEFT JOIN FETCH f.setor
        JOIN FETCH p.escalas pe
        JOIN FETCH pe.escalaFuncionario ef
        JOIN FETCH ef.escala e
        WHERE p.periodoInicio BETWEEN :inicio AND :fim
          AND (:status IS NULL OR p.status = :status)
          AND (:setor IS NULL OR f.setor.nome = :setor)
        ORDER BY p.periodoInicio, f.nome
        """)
    List<Pagamento> buscarDaSemana(LocalDate inicio, LocalDate fim,
                                    sptech.school.entity.enums.StatusPagamento status,
                                    String setor);

    @Query("SELECT MIN(p.periodoInicio) FROM Pagamento p")
    LocalDate menorPeriodoInicio();

    @Query("""
        SELECT COUNT(p) FROM Pagamento p
        WHERE p.status = 'PENDENTE' AND p.periodoInicio < :inicio
          AND p.periodoInicio <= :fimAtual
        """)
    long countPendentesAntes(LocalDate inicio, LocalDate fimAtual);

    @Query("""
        SELECT COALESCE(SUM(p.valor), 0) FROM Pagamento p
        WHERE p.status = 'PENDENTE' AND p.periodoInicio < :inicio
          AND p.periodoInicio <= :fimAtual
        """)
    BigDecimal somarPendentesAntes(LocalDate inicio, LocalDate fimAtual);

    @Query("""
        SELECT MIN(p.periodoInicio) FROM Pagamento p
        WHERE p.status = 'PENDENTE' AND p.periodoInicio < :inicio
          AND p.periodoInicio <= :fimAtual
        """)
    LocalDate menorPendenteAntes(LocalDate inicio, LocalDate fimAtual);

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

    List<Pagamento> findByPeriodoInicioGreaterThanEqualOrderByPeriodoInicioAsc(
            LocalDate periodoInicio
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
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
    SELECT COALESCE(SUM(p.valor), 0)
    FROM Pagamento p
    WHERE p.formaPagamento = 'PIX'
      AND p.status = 'PAGO'
      AND p.periodoInicio >= :inicio
      AND p.periodoFim <= :fim
    """)
    BigDecimal somarPagoPix(
            LocalDate inicio,
            LocalDate fim
    );

    @Query("""
    SELECT COALESCE(SUM(p.valor), 0)
    FROM Pagamento p
    WHERE p.formaPagamento = 'DINHEIRO'
      AND p.status = 'PAGO'
      AND p.periodoInicio >= :inicio
      AND p.periodoFim <= :fim
    """)
    BigDecimal somarPagoDinheiro(
            LocalDate inicio,
            LocalDate fim
    );

    @Query("""
    SELECT COALESCE(SUM(p.valor), 0)
    FROM Pagamento p
    WHERE p.periodoInicio >= :inicio
      AND p.periodoFim <= :fim
    """)
    BigDecimal somarCustoTotalMO(
            LocalDate inicio,
            LocalDate fim
    );

    Optional<Pagamento> findTopByOrderByIdDesc();

    @Query("""
    SELECT p
    FROM Pagamento p
    WHERE p.status = 'PENDENTE'
      AND p.periodoInicio = :inicio
      AND p.periodoFim = :fim
      AND (:setor IS NULL OR p.funcionario.setor.nome = :setor)
    ORDER BY p.funcionario.nome
    """)
    List<Pagamento> buscarPendentes(
            LocalDate inicio,
            LocalDate fim,
            String setor
    );

                @Query("""
                SELECT p
                FROM Pagamento p
                WHERE p.status = 'PENDENTE'
                        AND (:setor IS NULL OR p.funcionario.setor.nome = :setor)
                ORDER BY p.funcionario.nome
                """)
                List<Pagamento> buscarTodosPendentes(String setor);


    @Query("""
    SELECT p
    FROM Pagamento p
    WHERE p.status = 'PAGO'
      AND p.periodoInicio = :inicio
      AND p.periodoFim = :fim
      AND (:setor IS NULL OR p.funcionario.setor.nome = :setor)
    ORDER BY p.funcionario.nome
    """)
    List<Pagamento> buscarPagos(
            LocalDate inicio,
            LocalDate fim,
            String setor
    );


    @Query("""
    SELECT p
    FROM Pagamento p
    WHERE p.periodoInicio = :inicio
      AND p.periodoFim = :fim
      AND (:setor IS NULL OR p.funcionario.setor.nome = :setor)
    ORDER BY p.funcionario.nome
    """)
    List<Pagamento> buscarTodos(
            LocalDate inicio,
            LocalDate fim,
            String setor
    );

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
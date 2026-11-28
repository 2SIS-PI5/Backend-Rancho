package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import sptech.school.dto.projection.MediaAvaliacaoProjection;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.time.LocalDateTime;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {

    interface ResumoAvaliacao {
        Long getFuncionarioId();
        Double getMedia();
        Long getQuantidade();
    }

    List<Avaliacao> findByFuncionario(Funcionario funcionario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT a FROM Avaliacao a
            JOIN FETCH a.funcionario f
            WHERE a.id IN :ids
            ORDER BY a.id
            """)
    List<Avaliacao> findAllByIdForEmailUpdate(@Param("ids") List<Long> ids);

    @Query("""
            SELECT a FROM Avaliacao a JOIN FETCH a.funcionario f
            WHERE a.emailEnviadoEm IS NULL
            AND a.descricao IS NOT NULL AND LENGTH(TRIM(a.descricao)) > 0
            AND a.criadoEm >= :inicio AND a.criadoEm < :fim
            AND COALESCE(a.emailTentativas, 0) < :maxTentativas
            AND f.status = sptech.school.entity.enums.StatusFuncionario.ATIVO
            AND f.email IS NOT NULL AND TRIM(f.email) <> ''
            ORDER BY f.id, a.criadoEm
            """)
    List<Avaliacao> buscarPendentesParaEmail(@Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim, @Param("maxTentativas") int maxTentativas);

    @Query("""
            SELECT COUNT(a) FROM Avaliacao a
            WHERE a.emailEnviadoEm IS NULL
            AND a.descricao IS NOT NULL AND LENGTH(TRIM(a.descricao)) > 0
            AND a.criadoEm >= :inicio AND a.criadoEm < :fim
            AND COALESCE(a.emailTentativas, 0) < :maxTentativas
            AND a.funcionario.status = sptech.school.entity.enums.StatusFuncionario.ATIVO
            AND (a.funcionario.email IS NULL OR TRIM(a.funcionario.email) = '')
            """)
    long countPendentesSemEmail(@Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim, @Param("maxTentativas") int maxTentativas);

    @Query("""
            SELECT COUNT(a) FROM Avaliacao a
            WHERE a.emailEnviadoEm IS NULL
            AND a.criadoEm >= :inicio AND a.criadoEm < :fim
            AND (a.descricao IS NULL OR LENGTH(TRIM(a.descricao)) = 0)
            """)
    long countPendentesSemComentario(@Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim);

    interface NotaResumo {
        Integer getNota();
        Long getQuantidade();
    }

    @Query("SELECT a.nota AS nota, COUNT(a) AS quantidade FROM Avaliacao a " +
            "WHERE a.funcionario.id = :funcionarioId GROUP BY a.nota")
    List<NotaResumo> buscarResumoPorNota(@Param("funcionarioId") Long funcionarioId);

    @Query("SELECT COUNT(a) FROM Avaliacao a WHERE a.funcionario.id = :funcionarioId " +
            "AND a.descricao IS NOT NULL AND TRIM(a.descricao) <> ''")
    long countComComentarios(@Param("funcionarioId") Long funcionarioId);

    @Query("SELECT a FROM Avaliacao a WHERE a.funcionario.id = :funcionarioId " +
            "AND (:nota IS NULL OR a.nota = :nota) " +
            "AND (:comComentarios = false OR (a.descricao IS NOT NULL AND TRIM(a.descricao) <> '')) " +
            "ORDER BY CASE WHEN a.criadoEm IS NULL THEN 1 ELSE 0 END, a.criadoEm DESC, a.id DESC")
    List<Avaliacao> buscarFiltradas(@Param("funcionarioId") Long funcionarioId,
            @Param("nota") Integer nota, @Param("comComentarios") boolean comComentarios, Pageable pageable);

    @Query("""
            SELECT a.funcionario.id AS funcionarioId, AVG(a.nota) AS media, COUNT(a) AS quantidade
            FROM Avaliacao a
            GROUP BY a.funcionario.id
            """)
    List<ResumoAvaliacao> buscarResumoPorFuncionario();

    @Query("""
    SELECT
        a.funcionario.id AS funcionarioId,
        AVG(a.nota) AS media,
        COUNT(a.id) AS quantidade
    FROM Avaliacao a
    GROUP BY a.funcionario.id
""")
    List<MediaAvaliacaoProjection> buscarMediasPorFuncionario();
}
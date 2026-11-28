package sptech.school.repository;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import sptech.school.entity.Escala;
import sptech.school.entity.enums.Turno;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EscalaRepository extends JpaRepository<Escala, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Escala e WHERE e.id = :id")
    Optional<Escala> findByIdForUpdate(@Param("id") Long id);

    Optional<Escala> findByDataEscalaAndTurno(LocalDate dataEscala, Turno turno);

    List<Escala> findByDataEscalaGreaterThanEqualOrderByDataEscalaAsc(
            LocalDate dataEscala
    );

    boolean existsByDataEscalaAndTurnoAndIdNot(LocalDate dataEscala, Turno turno, Long id);
}
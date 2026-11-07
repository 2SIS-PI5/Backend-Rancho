package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sptech.school.entity.Escala;
import sptech.school.entity.enums.Turno;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EscalaRepository extends JpaRepository<Escala, Long> {
    Optional<Escala> findByDataEscalaAndTurno(LocalDate dataEscala, Turno turno);

    List<Escala> findByDataEscalaGreaterThanEqualOrderByDataEscalaAsc(
            LocalDate dataEscala
    );

    boolean existsByDataEscalaAndTurnoAndIdNot(LocalDate dataEscala, Turno turno, Long id);
}
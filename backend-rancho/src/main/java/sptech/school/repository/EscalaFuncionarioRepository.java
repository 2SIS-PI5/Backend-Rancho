package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sptech.school.entity.EscalaFuncionario;

import java.util.List;
import java.util.Optional;

public interface EscalaFuncionarioRepository
        extends JpaRepository<EscalaFuncionario, Long> {

    List<EscalaFuncionario> findByEscalaId(Long escalaId);

    Optional<EscalaFuncionario> findByEscalaIdAndFuncionarioId(
            Long escalaId,
            Long funcionarioId
    );

    boolean existsByEscalaIdAndFuncionarioId(
            Long escalaId,
            Long funcionarioId
    );
}
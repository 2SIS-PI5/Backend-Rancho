package sptech.school.repository;

import sptech.school.entity.EnderecoFuncionario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EnderecoFuncionarioRepository extends JpaRepository<EnderecoFuncionario, Long> {
    Optional<EnderecoFuncionario> findByFuncionarioId(Long id);
}

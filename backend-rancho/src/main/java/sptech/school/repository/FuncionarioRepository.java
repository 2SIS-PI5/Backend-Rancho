package sptech.school.repository;

import sptech.school.entity.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Long> {
    List<Funcionario> findAllByOrderByCriadoEmDesc();
    List<Funcionario> findByNomeContainingIgnoreCase(String nome);
    List<Funcionario> findBySetorId(Long setorId);
}

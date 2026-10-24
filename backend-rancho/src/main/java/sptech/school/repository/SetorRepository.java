package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sptech.school.entity.Setor;

public interface SetorRepository extends JpaRepository<Setor, Long> {
    boolean existsByNomeIgnoreCase(String nome);
    java.util.Optional<Setor> findByNomeIgnoreCase(String nome);
}

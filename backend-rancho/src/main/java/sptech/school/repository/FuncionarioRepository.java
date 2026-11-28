package sptech.school.repository;

import sptech.school.entity.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Long> {
    @Query("""
            SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END
            FROM Funcionario f
            WHERE LOWER(TRIM(f.email)) = LOWER(TRIM(:email))
            AND (:id IS NULL OR f.id <> :id)
            """)
    boolean existsEmailNormalizado(@Param("email") String email, @Param("id") Long id);

    List<Funcionario> findAllByOrderByCriadoEmDesc();
    List<Funcionario> findByNomeContainingIgnoreCase(String nome);
    List<Funcionario> findBySetorId(Long setorId);
}

package sptech.school.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;

import java.util.List;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {

    interface ResumoAvaliacao {
        Long getFuncionarioId();
        Double getMedia();
        Long getQuantidade();
    }

    List<Avaliacao> findByFuncionario(Funcionario funcionario);

    @Query("""
            SELECT a.funcionario.id AS funcionarioId, AVG(a.nota) AS media, COUNT(a) AS quantidade
            FROM Avaliacao a
            GROUP BY a.funcionario.id
            """)
    List<ResumoAvaliacao> buscarResumoPorFuncionario();
}
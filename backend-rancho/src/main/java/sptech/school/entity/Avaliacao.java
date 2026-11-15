package sptech.school.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "avaliacoes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Avaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fk_funcionario")
    private Funcionario funcionario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "avaliador_id")
    private Usuario avaliador;

    @Column(name = "avaliador_nome", length = 255)
    private String avaliadorNome;

    @Column(nullable = false)
    private Integer nota;

    @Column(length = 255)
    private String descricao;

    private LocalDateTime criadoEm;

    private LocalDateTime emailEnviadoEm;

    private Integer emailTentativas;

    @Column(length = 255)
    private String emailUltimoErro;

    @PrePersist
    void aoPersistir() {
        if (criadoEm == null) criadoEm = LocalDateTime.now();
    }
}

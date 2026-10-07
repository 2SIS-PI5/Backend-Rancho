package sptech.school.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "escala_funcionarios", uniqueConstraints = {
        @UniqueConstraint(
                columnNames = {"fk_escala", "fk_funcionario"})})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EscalaFuncionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fk_escala", nullable = false)
    private Escala escala;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fk_funcionario", nullable = false)
    private Funcionario funcionario;
}

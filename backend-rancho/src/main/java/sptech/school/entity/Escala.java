package sptech.school.entity;

import jakarta.persistence.*;
import lombok.*;
import sptech.school.entity.enums.Turno;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "escala", uniqueConstraints = {
        @UniqueConstraint(
                name = "uq_escala_data_turno",
                columnNames = {"data_escala", "turno"})})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Escala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "data_escala", nullable = false)
    private LocalDate dataEscala;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Turno turno;

    @Column(name = "criado_em")
    private LocalDateTime criadoEm;

    @OneToMany(
            mappedBy = "escala",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<EscalaFuncionario> funcionarios = new ArrayList<>();
}
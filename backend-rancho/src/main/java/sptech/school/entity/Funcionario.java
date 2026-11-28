package sptech.school.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import sptech.school.entity.enums.StatusFuncionario;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "funcionario", uniqueConstraints = {
        @UniqueConstraint(name = "uq_funcionario_email", columnNames = "email")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Funcionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fk_setor")
    private Setor setor;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 20)
    private String telefone;

    @Column(length = 254)
    private String email;

    @Column(name = "valor_diaria", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorDiaria;

    @Column(name = "chave_pix", columnDefinition = "TEXT")
    private String chavePix;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatusFuncionario status;

    @Column(name = "criado_em")
    private LocalDateTime criadoEm;

    @Column(name = "ajuda_transporte")
    private Boolean ajudaTransporte;
}
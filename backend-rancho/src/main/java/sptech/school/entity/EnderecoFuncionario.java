package sptech.school.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "endereco_funcionario", uniqueConstraints = {
                @UniqueConstraint(name = "uq_endereco_funcionario", columnNames = "fk_funcionario")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EnderecoFuncionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "fk_funcionario", nullable = false)
    private Funcionario funcionario;

    @Column(nullable = false, length = 9)
    private String cep;

    @Column(length = 255)
    private String logradouro;

    @Column(length = 20)
    private String numero;

    @Column(length = 100)
    private String complemento;

    @Column(length = 100)
    private String bairro;

    @Column(length = 100)
    private String cidade;

    @Column(length = 2)
    private String estado;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "distancia_km", precision = 8, scale = 2)
    private BigDecimal distanciaKm;
}
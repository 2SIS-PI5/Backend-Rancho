package sptech.school.entity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "pagamento_escalas", uniqueConstraints = {
        @UniqueConstraint(name = "uq_pagamento_escala",
                        columnNames = "fk_escala_funcionario")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PagamentoEscala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_pagamento", nullable = false)
    private Pagamento pagamento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_escala_funcionario", nullable = false)
    private EscalaFuncionario escalaFuncionario;
}

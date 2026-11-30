package sptech.school.entity;

import jakarta.persistence.*;
import lombok.*;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.StatusPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pagamento", indexes = {
        @Index(name = "idx_pagamento_lote_geracao", columnList = "lote_geracao")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_funcionario", nullable = false)
    private Funcionario funcionario;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_pagamento")
    private LocalDate dataPagamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento")
    private FormaPagamento formaPagamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPagamento status = StatusPagamento.PENDENTE;

    @OneToMany(
            mappedBy = "pagamento",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<PagamentoEscala> escalas = new ArrayList<>();

    @Column(nullable = false)
    private LocalDate periodoInicio;

    @Column(nullable = false)
    private LocalDate periodoFim;

    @Column(name = "lote_geracao", length = 36)
    private String loteGeracao;
    
    @Version
    private Long versao;
}

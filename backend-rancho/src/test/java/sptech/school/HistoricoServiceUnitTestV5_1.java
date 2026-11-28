package sptech.school;

import org.junit.jupiter.api.Test;
import sptech.school.dto.response.HistoricoFuncionarioResponse;
import sptech.school.dto.response.HistoricoPagamentoResponse;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Escala;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;
import sptech.school.entity.Pagamento;
import sptech.school.entity.PagamentoEscala;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.StatusPagamento;
import sptech.school.service.HistoricoService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class HistoricoServiceUnitTestV5_1 {

    @Test
    void status_no_payment() {
        // Create service with mocked repositories
        var pagamentoRepo = mock(sptech.school.repository.PagamentoRepository.class);
        var escalaRepo = mock(sptech.school.repository.EscalaFuncionarioRepository.class);
        var setorRepo = mock(sptech.school.repository.SetorRepository.class);
        HistoricoService svc = new HistoricoService(pagamentoRepo, escalaRepo, setorRepo);

        when(escalaRepo.buscarPorPeriodo(any(), any())).thenReturn(List.of());
        when(pagamentoRepo.buscarPagosPelasDatasTrabalhadas(any(), any())).thenReturn(List.of());

        var list = svc.buscarFuncionarios(LocalDate.now().minusDays(5), LocalDate.now());
        assertTrue(list.isEmpty());
    }

    // Additional tests for partial/complete payments are deferred because they require entity linking.
    @Test
    void placeholder_compile_only() {
        assertTrue(true);
    }

    @Test
    void status_partial_and_full_and_overpayment() {
        var pagamentoRepo = mock(sptech.school.repository.PagamentoRepository.class);
        var escalaRepo = mock(sptech.school.repository.EscalaFuncionarioRepository.class);
        var setorRepo = mock(sptech.school.repository.SetorRepository.class);
        HistoricoService svc = new HistoricoService(pagamentoRepo, escalaRepo, setorRepo);

        // Build funcionario with diaria 100, two distinct dias worked
        sptech.school.entity.Funcionario f = new sptech.school.entity.Funcionario();
        f.setId(1L);
        f.setNome("T");
        f.setValorDiaria(new BigDecimal("100.00"));
        sptech.school.entity.Escala e1 = new sptech.school.entity.Escala(); e1.setDataEscala(LocalDate.of(2023,1,1)); e1.setTurno(sptech.school.entity.enums.Turno.DIA);
        sptech.school.entity.Escala e2 = new sptech.school.entity.Escala(); e2.setDataEscala(LocalDate.of(2023,1,2)); e2.setTurno(sptech.school.entity.enums.Turno.DIA);
        sptech.school.entity.EscalaFuncionario ef1 = new sptech.school.entity.EscalaFuncionario(); ef1.setEscala(e1); ef1.setFuncionario(f);
        sptech.school.entity.EscalaFuncionario ef2 = new sptech.school.entity.EscalaFuncionario(); ef2.setEscala(e2); ef2.setFuncionario(f);
        sptech.school.entity.Setor setor = new sptech.school.entity.Setor(); setor.setNome("Geral");
        f.setSetor(setor);
        when(escalaRepo.buscarPorPeriodo(any(), any())).thenReturn(List.of(ef1, ef2));

        // Case 1: no pagamentos -> A_GERAR
        when(pagamentoRepo.buscarPagosPelasDatasTrabalhadas(any(), any())).thenReturn(List.of());
        var lista1 = svc.buscarFuncionarios(LocalDate.of(2023,1,1), LocalDate.of(2023,1,2));
        assertEquals(1, lista1.size());
        assertEquals("A_GERAR", lista1.get(0).getStatusPagamento());

        // Case 2: partial payment of 100 (only one day)
        sptech.school.entity.Pagamento p1 = new sptech.school.entity.Pagamento();
        p1.setFuncionario(f);
        p1.setValor(new BigDecimal("100.00"));
        sptech.school.entity.PagamentoEscala pe1 = new sptech.school.entity.PagamentoEscala(); pe1.setEscalaFuncionario(ef1); pe1.setPagamento(p1);
        p1.setEscalas(List.of(pe1));
        p1.setStatus(sptech.school.entity.enums.StatusPagamento.PAGO);
        p1.setFormaPagamento(sptech.school.entity.enums.FormaPagamento.PIX);
        when(pagamentoRepo.buscarPagosPelasDatasTrabalhadas(any(), any())).thenReturn(List.of(p1));
        var lista2 = svc.buscarFuncionarios(LocalDate.of(2023,1,1), LocalDate.of(2023,1,2));
        assertEquals(1, lista2.size());
        assertEquals("PARCIAL", lista2.get(0).getStatusPagamento());

        // Case 3: additional payment covers second day -> full
        sptech.school.entity.Pagamento p2 = new sptech.school.entity.Pagamento();
        p2.setFuncionario(f);
        p2.setValor(new BigDecimal("100.00"));
        sptech.school.entity.PagamentoEscala pe2 = new sptech.school.entity.PagamentoEscala(); pe2.setEscalaFuncionario(ef2); pe2.setPagamento(p2);
        p2.setEscalas(List.of(pe2));
        p2.setStatus(sptech.school.entity.enums.StatusPagamento.PAGO);
        p2.setFormaPagamento(sptech.school.entity.enums.FormaPagamento.PIX);
        when(pagamentoRepo.buscarPagosPelasDatasTrabalhadas(any(), any())).thenReturn(List.of(p1, p2));
        var lista3 = svc.buscarFuncionarios(LocalDate.of(2023,1,1), LocalDate.of(2023,1,2));
        assertEquals(1, lista3.size());
        assertEquals("PAGO", lista3.get(0).getStatusPagamento());

        // Case 4: overpayment (single pagamento with valor 300 for two days)
        sptech.school.entity.Pagamento p3 = new sptech.school.entity.Pagamento();
        p3.setFuncionario(f);
        p3.setValor(new BigDecimal("300.00"));
        sptech.school.entity.PagamentoEscala pe3a = new sptech.school.entity.PagamentoEscala(); pe3a.setEscalaFuncionario(ef1); pe3a.setPagamento(p3);
        sptech.school.entity.PagamentoEscala pe3b = new sptech.school.entity.PagamentoEscala(); pe3b.setEscalaFuncionario(ef2); pe3b.setPagamento(p3);
        p3.setEscalas(List.of(pe3a, pe3b));
        p3.setStatus(sptech.school.entity.enums.StatusPagamento.PAGO);
        p3.setFormaPagamento(sptech.school.entity.enums.FormaPagamento.PIX);
        when(pagamentoRepo.buscarPagosPelasDatasTrabalhadas(any(), any())).thenReturn(List.of(p3));
        var lista4 = svc.buscarFuncionarios(LocalDate.of(2023,1,1), LocalDate.of(2023,1,2));
        assertEquals(1, lista4.size());
        assertEquals("PAGO", lista4.get(0).getStatusPagamento());
    }
}

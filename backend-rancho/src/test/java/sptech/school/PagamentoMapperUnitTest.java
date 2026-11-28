package sptech.school;

import org.junit.jupiter.api.Test;
import sptech.school.entity.Pagamento;
import sptech.school.entity.Funcionario;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Escala;
import sptech.school.entity.PagamentoEscala;
import sptech.school.mapper.PagamentoMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class PagamentoMapperUnitTest {
    @Test
    void calcula_valor_diaria_por_distinct_dates() {
        Pagamento pagamento = new Pagamento();
        Funcionario f = new Funcionario();
        f.setId(1L);
        f.setNome("A");
        sptech.school.entity.Setor s = new sptech.school.entity.Setor(); s.setNome("Teste");
        f.setSetor(s);
        pagamento.setFuncionario(f);
        pagamento.setValor(new BigDecimal("300.00"));
        // two escalas but same date -> should count as 1 paid day; mapper should use distinct dates
        Escala e1 = new Escala(); e1.setDataEscala(LocalDate.of(2023,1,1)); e1.setTurno(sptech.school.entity.enums.Turno.DIA);
        EscalaFuncionario ef1 = new EscalaFuncionario(); ef1.setEscala(e1); ef1.setFuncionario(f);
        EscalaFuncionario ef2 = new EscalaFuncionario(); ef2.setEscala(e1); ef2.setFuncionario(f);
        PagamentoEscala pe1 = new PagamentoEscala(); pe1.setEscalaFuncionario(ef1);
        PagamentoEscala pe2 = new PagamentoEscala(); pe2.setEscalaFuncionario(ef2);
        pagamento.setEscalas(List.of(pe1, pe2));

        PagamentoMapper mapper = new PagamentoMapper();
        var resp = mapper.toResponse(pagamento);
        // Expected: distinct dates = 1 -> diaria = 300.00
        assertEquals(new BigDecimal("300.00"), resp.getValorDiaria());
        assertEquals(new BigDecimal("300.00"), resp.getValorAPagar());
    }

    @Test
    void multiple_distinct_dates() {
        Pagamento pagamento = new Pagamento();
        Funcionario f = new Funcionario(); f.setId(2L); f.setNome("B"); sptech.school.entity.Setor s = new sptech.school.entity.Setor(); s.setNome("Teste"); f.setSetor(s);
        pagamento.setFuncionario(f);
        pagamento.setValor(new BigDecimal("300.00"));
        Escala e1 = new Escala(); e1.setDataEscala(LocalDate.of(2023,1,1)); e1.setTurno(sptech.school.entity.enums.Turno.DIA);
        Escala e2 = new Escala(); e2.setDataEscala(LocalDate.of(2023,1,2)); e2.setTurno(sptech.school.entity.enums.Turno.DIA);
        EscalaFuncionario ef1 = new EscalaFuncionario(); ef1.setEscala(e1); ef1.setFuncionario(f);
        EscalaFuncionario ef2 = new EscalaFuncionario(); ef2.setEscala(e2); ef2.setFuncionario(f);
        PagamentoEscala pe1 = new PagamentoEscala(); pe1.setEscalaFuncionario(ef1);
        PagamentoEscala pe2 = new PagamentoEscala(); pe2.setEscalaFuncionario(ef2);
        pagamento.setEscalas(List.of(pe1, pe2));
        PagamentoMapper mapper = new PagamentoMapper();
        var resp = mapper.toResponse(pagamento);
        // 2 distinct dates -> diaria = 150.00
        assertEquals(new BigDecimal("150.00"), resp.getValorDiaria());
        assertEquals(new BigDecimal("300.00"), resp.getValorAPagar());
    }

    @Test
    void fallback_when_no_escalas() {
        Pagamento pagamento = new Pagamento();
        Funcionario f = new Funcionario(); f.setId(3L); f.setNome("C"); sptech.school.entity.Setor s = new sptech.school.entity.Setor(); s.setNome("Teste"); f.setSetor(s);
        f.setValorDiaria(new BigDecimal("123.45"));
        pagamento.setFuncionario(f);
        pagamento.setValor(null);
        pagamento.setEscalas(List.of());
        PagamentoMapper mapper = new PagamentoMapper();
        var resp = mapper.toResponse(pagamento);
        // fallback to current funcionario.valorDiaria
        assertEquals(new BigDecimal("123.45"), resp.getValorDiaria());
    }
}

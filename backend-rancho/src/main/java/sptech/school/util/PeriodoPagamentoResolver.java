package sptech.school.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

public final class PeriodoPagamentoResolver {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private PeriodoPagamentoResolver() {
    }

    public static Semana semanaDe(LocalDate data) {
        LocalDate inicio = data.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new Semana(inicio, inicio.plusDays(6));
    }

    public static Semana semanaAtual() {
        return semanaDe(LocalDate.now(SAO_PAULO));
    }

    public static boolean ehFutura(LocalDate inicio) {
        return inicio.isAfter(semanaAtual().inicio());
    }

    public record Semana(LocalDate inicio, LocalDate fim) {
    }
}

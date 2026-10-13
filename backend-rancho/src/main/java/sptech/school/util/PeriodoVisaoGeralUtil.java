package sptech.school.util;

import sptech.school.entity.enums.PeriodoVisaoGeral;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

public class PeriodoVisaoGeralUtil {

    public static LocalDate calcularInicio(PeriodoVisaoGeral periodo) {

        LocalDate hoje = LocalDate.now(
                ZoneId.of("America/Sao_Paulo")
        );

        return switch (periodo) {

            case SEMANAL ->
                    hoje.with(
                            TemporalAdjusters.previousOrSame(
                                    DayOfWeek.MONDAY
                            )
                    );

            case MENSAL ->
                    hoje.withDayOfMonth(1);

            case SEMESTRAL ->
                    hoje.withDayOfMonth(1).minusMonths(5);

            case ANUAL ->
                    hoje.withDayOfMonth(1).minusMonths(11);
        };
    }

    public static LocalDate calcularFim(PeriodoVisaoGeral periodo) {

        LocalDate hoje = LocalDate.now(
                ZoneId.of("America/Sao_Paulo")
        );

        return switch (periodo) {

            case SEMANAL ->
                    hoje.with(
                            TemporalAdjusters.nextOrSame(
                                    DayOfWeek.SUNDAY
                            )
                    );

            case MENSAL, SEMESTRAL, ANUAL ->
                    hoje.with(
                            TemporalAdjusters.lastDayOfMonth()
                    );
        };
    }
}
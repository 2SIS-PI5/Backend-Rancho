package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import sptech.school.dto.response.*;
import sptech.school.entity.enums.PeriodoVisaoGeral;
import sptech.school.util.PeriodoVisaoGeralUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class VisaoGeralService {

    private final HistoricoService historicoService;

    private static final Locale LOCALE_BRASILEIRO = Locale.forLanguageTag("pt-BR");

    private static final DateTimeFormatter FORMATO_MES =
            DateTimeFormatter.ofPattern("MMMM", LOCALE_BRASILEIRO);

    public VisaoGeralKpiResponse buscarKpis(PeriodoVisaoGeral periodo) {

        LocalDate inicio = PeriodoVisaoGeralUtil.calcularInicio(periodo);
        LocalDate fim = PeriodoVisaoGeralUtil.calcularFim(periodo);

        log.info("Buscando KPIs da visão geral. Período: {} até {}", inicio, fim);

        HistoricoResumoResponse resumo = historicoService.buscarResumo(inicio, fim);

        return new VisaoGeralKpiResponse(resumo.getCustoTotalMaoObra(), resumo.getPagoDinheiro(),
                resumo.getPagoPix(), resumo.getQuantidadeFuncionarios());
    }

    public List<VisaoGeralCustoPeriodoResponse> buscarCustosPorPeriodo(PeriodoVisaoGeral periodo) {

        LocalDate inicio = PeriodoVisaoGeralUtil.calcularInicio(periodo);
        LocalDate fim = PeriodoVisaoGeralUtil.calcularFim(periodo);

        log.info("Buscando custos para o gráfico. Período: {} até {}", inicio, fim);

        return switch (periodo) {
            case SEMANAL -> buscarCustosSemanais(inicio, fim);
            case MENSAL -> buscarCustosMensais(inicio, fim);
            case SEMESTRAL -> buscarCustosPorMes(inicio, fim);
            case ANUAL -> buscarCustosPorMes(inicio, fim);
        };
    }

    private List<VisaoGeralCustoPeriodoResponse> buscarCustosSemanais(LocalDate inicio, LocalDate fim) {

        List<VisaoGeralCustoPeriodoResponse> resultados =
                new ArrayList<>();

        String[] diasDaSemana = {
                "Segunda-feira",
                "Terça-feira",
                "Quarta-feira",
                "Quinta-feira",
                "Sexta-feira",
                "Sábado",
                "Domingo"
        };

        LocalDate data = inicio;

        while (!data.isAfter(fim)) {
            int indiceDia = data.getDayOfWeek().getValue() - 1;

            resultados.add(criarResultado(diasDaSemana[indiceDia], data, data));

            data = data.plusDays(1);
        }

        return resultados;
    }

    private List<VisaoGeralCustoPeriodoResponse> buscarCustosMensais(
            LocalDate inicio,
            LocalDate fim
    ) {
        List<VisaoGeralCustoPeriodoResponse> resultados = new ArrayList<>();

        LocalDate inicioSemana = inicio.with(
                java.time.temporal.TemporalAdjusters.previousOrSame(
                        java.time.DayOfWeek.MONDAY
                )
        );

        int numeroSemana = 1;

        while (!inicioSemana.isAfter(fim)) {

            LocalDate fimSemana = inicioSemana.plusDays(6);

            // Limita o cálculo aos dias do mês selecionado.
            LocalDate dataInicioCalculo = inicioSemana.isBefore(inicio)
                    ? inicio
                    : inicioSemana;

            LocalDate dataFimCalculo = fimSemana.isAfter(fim)
                    ? fim
                    : fimSemana;

            String nomePeriodo = "Semana " + numeroSemana
                    + " (" + dataInicioCalculo.format(
                    DateTimeFormatter.ofPattern("dd/MM")
            )
                    + " - " + dataFimCalculo.format(
                    DateTimeFormatter.ofPattern("dd/MM")
            ) + ")";

            resultados.add(criarResultado(
                    nomePeriodo,
                    dataInicioCalculo,
                    dataFimCalculo
            ));

            inicioSemana = inicioSemana.plusWeeks(1);
            numeroSemana++;
        }

        return resultados;
    }


    private List<VisaoGeralCustoPeriodoResponse> buscarCustosPorMes(LocalDate inicio, LocalDate fim) {

        List<VisaoGeralCustoPeriodoResponse> resultados =
                new ArrayList<>();

        YearMonth mesAtual = YearMonth.from(inicio);
        YearMonth ultimoMes = YearMonth.from(fim);

        while (!mesAtual.isAfter(ultimoMes)) {

            LocalDate dataInicio = mesAtual.atDay(1);
            LocalDate dataFim = mesAtual.atEndOfMonth();

            String nomeMes = mesAtual.format(FORMATO_MES);
            nomeMes = nomeMes.substring(0, 1).toUpperCase(LOCALE_BRASILEIRO)
                    + nomeMes.substring(1);

            resultados.add(criarResultado(nomeMes, dataInicio, dataFim));

            mesAtual = mesAtual.plusMonths(1);
        }

        return resultados;
    }

    private VisaoGeralCustoPeriodoResponse criarResultado(String nomePeriodo, LocalDate inicio, LocalDate fim) {

        HistoricoResumoResponse resumo = historicoService.buscarResumo(inicio, fim);

        return new VisaoGeralCustoPeriodoResponse(nomePeriodo, inicio, fim, resumo.getCustoTotalMaoObra());
    }

    public List<VisaoGeralCustoSetorResponse> buscarCustosPorSetor(PeriodoVisaoGeral periodo) {

        LocalDate inicio = PeriodoVisaoGeralUtil.calcularInicio(periodo);
        LocalDate fim = PeriodoVisaoGeralUtil.calcularFim(periodo);

        log.info("Buscando custos por setor. Período: {} até {}", inicio, fim);

        List<HistoricoFuncionarioResponse> funcionarios = historicoService.buscarFuncionarios(inicio, fim);

        List<String> setores = List.of("Cozinha", "Salão", "Atividades");

        java.math.BigDecimal custoTotalGeral = funcionarios.stream()
                .map(HistoricoFuncionarioResponse::getValorTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        return setores.stream()
                .map(setor -> {

                    List<HistoricoFuncionarioResponse> funcionariosSetor =
                            funcionarios.stream()
                                    .filter(f -> f.getSetor().equalsIgnoreCase(setor))
                                    .toList();

                    java.math.BigDecimal custoTotalSetor =
                            funcionariosSetor.stream()
                                    .map(HistoricoFuncionarioResponse::getValorTotal)
                                    .reduce(
                                            java.math.BigDecimal.ZERO,
                                            java.math.BigDecimal::add
                                    );

                    long qtdFuncionarios = funcionariosSetor.stream()
                            .map(HistoricoFuncionarioResponse::getFuncionarioId)
                            .distinct()
                            .count();

                    java.math.BigDecimal porcentagem =
                            custoTotalGeral.compareTo(java.math.BigDecimal.ZERO) == 0
                                    ? java.math.BigDecimal.ZERO
                                    : custoTotalSetor
                                    .multiply(java.math.BigDecimal.valueOf(100))
                                    .divide(
                                            custoTotalGeral,
                                            2,
                                            java.math.RoundingMode.HALF_UP
                                    );

                    return new VisaoGeralCustoSetorResponse(setor, custoTotalSetor, porcentagem, qtdFuncionarios);
                })
                .toList();
    }

    public List<VisaoGeralCustoSetorPeriodoResponse> buscarEvolucaoCustosPorSetor(
            PeriodoVisaoGeral periodo
    ) {
        LocalDate inicio = PeriodoVisaoGeralUtil.calcularInicio(periodo);
        LocalDate fim = PeriodoVisaoGeralUtil.calcularFim(periodo);

        List<VisaoGeralCustoPeriodoResponse> periodos =
                buscarCustosPorPeriodo(periodo);

        return periodos.stream()
                .map(p -> {
                    return calcularCustosSetorPeriodo(
                            p.getPeriodo(),
                            p.getDataInicio(),
                            p.getDataFim()
                    );
                })
                .toList();
    }

    private VisaoGeralCustoSetorPeriodoResponse calcularCustosSetorPeriodo(String nomePeriodo,
            LocalDate inicio, LocalDate fim) {
        List<VisaoGeralCustoSetorResponse> custos =
                historicoService.buscarCustosPorSetor(inicio, fim);

        BigDecimal custoCozinha = BigDecimal.ZERO;
        BigDecimal custoSalao = BigDecimal.ZERO;
        BigDecimal custoAtividades = BigDecimal.ZERO;

        for (VisaoGeralCustoSetorResponse custo : custos) {
            switch (custo.getSetor().toLowerCase(Locale.ROOT)) {
                case "cozinha" ->
                        custoCozinha = custo.getCustoTotal();
                case "salão" ->
                        custoSalao = custo.getCustoTotal();
                case "atividades" ->
                        custoAtividades = custo.getCustoTotal();
            }
        }

        return new VisaoGeralCustoSetorPeriodoResponse(nomePeriodo, inicio, fim, custoCozinha, custoSalao, custoAtividades);
    }
}
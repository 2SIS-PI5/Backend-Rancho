package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sptech.school.dto.response.*;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Pagamento;
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.repository.PagamentoRepository;
import sptech.school.repository.SetorRepository;
import sptech.school.entity.Funcionario;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Slf4j
public class HistoricoService {

    private final PagamentoRepository pagamentoRepository;
    private final EscalaFuncionarioRepository escalaFuncionarioRepository;
    private final SetorRepository setorRepository;

    public HistoricoResumoResponse buscarResumo(LocalDate inicio, LocalDate fim) {

        log.info("Buscando resumo do histórico. Período: {} até {}", inicio, fim);

        List<HistoricoFuncionarioResponse> funcionarios =
                buscarFuncionarios(inicio, fim);

        BigDecimal custoTotalMaoObra = funcionarios.stream()
                .map(HistoricoFuncionarioResponse::getValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pagoDinheiro = funcionarios.stream()
                .flatMap(f -> f.getPagamentos().stream())
                .filter(p -> p.getFormaPagamento().name().equals("DINHEIRO"))
                .map(HistoricoPagamentoResponse::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pagoPix = funcionarios.stream()
                .flatMap(f -> f.getPagamentos().stream())
                .filter(p -> p.getFormaPagamento().name().equals("PIX"))
                .map(HistoricoPagamentoResponse::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Long quantidadeFuncionarios = funcionarios.stream().count();

        HistoricoResumoResponse resumo = new HistoricoResumoResponse(
                custoTotalMaoObra,
                pagoDinheiro,
                pagoPix,
                quantidadeFuncionarios
        );
        BigDecimal previsto = funcionarios.stream().map(HistoricoFuncionarioResponse::getValorPrevisto)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pago = funcionarios.stream().map(HistoricoFuncionarioResponse::getValorPago)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        resumo.setTotalPrevisto(previsto);
        resumo.setTotalPago(pago);
        resumo.setTotalPendente(previsto.subtract(pago).max(BigDecimal.ZERO));
        resumo.setQuantidadePagos(funcionarios.stream().filter(f -> "PAGO".equals(f.getStatusPagamento())).count());
        resumo.setQuantidadePendentes(funcionarios.stream().filter(f -> !"PAGO".equals(f.getStatusPagamento())).count());
        return resumo;
    }

    public List<HistoricoFuncionarioResponse> buscarFuncionarios(
            LocalDate inicio,
            LocalDate fim) {

        log.info(
                "Buscando funcionários do histórico. Período: {} até {}",
                inicio, fim
        );

        List<EscalaFuncionario> escalas =
                escalaFuncionarioRepository.buscarPorPeriodo(inicio, fim);

        List<Pagamento> pagamentos =
                pagamentoRepository.buscarPagosPelasDatasTrabalhadas(inicio, fim);

        Map<Long, List<EscalaFuncionario>> escalasPorFuncionario =
                escalas.stream()
                        .collect(Collectors.groupingBy(
                                ef -> ef.getFuncionario().getId()
                        ));

        Map<Long, List<Pagamento>> pagamentosPorFuncionario =
                pagamentos.stream()
                        .collect(Collectors.groupingBy(
                                p -> p.getFuncionario().getId()
                        ));

        return escalasPorFuncionario.entrySet()
                .stream()
                .map(entry -> {

                    Long funcionarioId = entry.getKey();

                    List<EscalaFuncionario> escalasFuncionario =
                            entry.getValue();

                    Funcionario funcionario =
                            escalasFuncionario.get(0).getFuncionario();

                    int diasTrabalhados = (int) escalasFuncionario.stream()
                            .map(ef -> ef.getEscala().getDataEscala())
                            .distinct()
                            .count();

                    List<Pagamento> pagamentosFuncionario =
                            pagamentosPorFuncionario.getOrDefault(
                                    funcionarioId,
                                    List.of()
                            );

                    List<HistoricoPagamentoResponse> pagamentosResponse =
                            pagamentosFuncionario.stream()
                                    .map(p -> {

                                        Set<LocalDate> datasPagas =
                                                p.getEscalas().stream()
                                                        .filter(pe -> {
                                                            LocalDate data =
                                                                    pe.getEscalaFuncionario()
                                                                            .getEscala()
                                                                            .getDataEscala();

                                                            return !data.isBefore(inicio)
                                                                    && !data.isAfter(fim);
                                                        })
                                                        .map(pe -> pe.getEscalaFuncionario()
                                                                .getEscala().getDataEscala())
                                                        .collect(Collectors.toSet());
                                        long diasPagosNoPeriodo = datasPagas.size();
                                        long diasNoPagamento = p.getEscalas().stream()
                                                .map(pe -> pe.getEscalaFuncionario()
                                                        .getEscala().getDataEscala())
                                                .distinct()
                                                .count();

                                        BigDecimal valorNoPeriodo = diasNoPagamento == 0
                                                ? BigDecimal.ZERO
                                                : p.getValor()
                                                        .multiply(BigDecimal.valueOf(diasPagosNoPeriodo))
                                                        .divide(BigDecimal.valueOf(diasNoPagamento), 2,
                                                                java.math.RoundingMode.HALF_UP);

                                        return new HistoricoPagamentoResponse(
                                                valorNoPeriodo,
                                                p.getFormaPagamento()
                                        );
                                    })
                                    .filter(p -> p.getValor().compareTo(
                                            BigDecimal.ZERO) > 0)
                                    .toList();

                    BigDecimal valorTotal = pagamentosResponse.stream()
                            .map(HistoricoPagamentoResponse::getValor)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    HistoricoFuncionarioResponse resposta = new HistoricoFuncionarioResponse(
                            funcionario.getId(),
                            funcionario.getNome(),
                            funcionario.getSetor().getNome(),
                            diasTrabalhados,
                            valorTotal,
                            pagamentosResponse
                    );
                    BigDecimal diaria = funcionario.getValorDiaria();
                    BigDecimal previsto = diaria.multiply(BigDecimal.valueOf(diasTrabalhados));
                    resposta.setDatas(escalasFuncionario.stream()
                            .map(ef -> new HistoricoDataResponse(ef.getEscala().getDataEscala(),
                                    ef.getEscala().getTurno().name()))
                            .distinct().toList());
                    resposta.setValorDiaria(diaria);
                    resposta.setValorPrevisto(previsto);
                    resposta.setValorPago(valorTotal);
                    // Status PAGO only when valorPago equals previsto (all days paid).
                    if (valorTotal.compareTo(previsto) >= 0) {
                        resposta.setStatusPagamento("PAGO");
                    } else if (valorTotal.compareTo(BigDecimal.ZERO) > 0) {
                        resposta.setStatusPagamento("PARCIAL");
                    } else {
                        resposta.setStatusPagamento("A_GERAR");
                    }
                    resposta.setFormaPagamento(pagamentosResponse.isEmpty() ? null :
                            pagamentosResponse.get(0).getFormaPagamento().name());
                    return resposta;
                })
                .toList();
    }

    public List<HistoricoDetalhePeriodoResponse> buscarDetalhesPeriodo(
            LocalDate inicio,
            LocalDate fim
    ) {
        log.info(
                "Buscando detalhes das escalas. Período: {} até {}",
                inicio,
                fim
        );

        List<EscalaFuncionario> escalas = escalaFuncionarioRepository.buscarPorPeriodo(inicio, fim);

        Map<LocalDate, List<EscalaFuncionario>> escalasPorDia =
                escalas.stream()
                        .collect(Collectors.groupingBy(
                                ef -> ef.getEscala().getDataEscala(),
                                TreeMap::new,
                                Collectors.toList()
                        ));

        return escalasPorDia.entrySet()
                .stream()
                .flatMap(entry -> {

                    LocalDate dia = entry.getKey();

                    return entry.getValue().stream()
                            .collect(Collectors.groupingBy(
                                    ef -> ef.getEscala().getTurno(),
                                    TreeMap::new,
                                    Collectors.toList()
                            ))
                            .entrySet().stream()
                            .map(turnoEntry -> {
                                List<HistoricoDetalheFuncionarioResponse> funcionarios =
                                        turnoEntry.getValue()
                                                .stream()
                                                .map(ef -> ef.getFuncionario())
                                                .collect(Collectors.toMap(
                                                        funcionario -> funcionario.getId(),
                                                        funcionario -> new HistoricoDetalheFuncionarioResponse(
                                                                funcionario.getId(),
                                                                funcionario.getNome(),
                                                                funcionario.getSetor().getNome()
                                                        ),
                                                        (f1, f2) -> f1
                                                ))
                                                .values()
                                                .stream()
                                                .sorted((f1, f2) -> f1.getNome().compareTo(f2.getNome()))
                                                .toList();

                                DayOfWeek diaDaSemana = dia.getDayOfWeek();

                                String nomeDiaSemana = diaDaSemana.getDisplayName(
                                        TextStyle.FULL,
                                        Locale.forLanguageTag("pt-BR")
                                );

                                return new HistoricoDetalhePeriodoResponse(
                                        dia,
                                        nomeDiaSemana,
                                        turnoEntry.getKey().name(),
                                        (long) funcionarios.size(),
                                        funcionarios
                                );
                            });
                })
                .toList();
    }

    public List<VisaoGeralCustoSetorResponse> buscarCustosPorSetor(
            LocalDate inicio,
            LocalDate fim
    ) {
        List<HistoricoFuncionarioResponse> funcionarios =
                buscarFuncionarios(inicio, fim);

        List<String> setores = setorRepository.findAll().stream()
                .map(sptech.school.entity.Setor::getNome)
                .filter(Objects::nonNull)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        BigDecimal custoTotalGeral = funcionarios.stream()
                .map(HistoricoFuncionarioResponse::getValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return setores.stream()
                .map(setor -> {
                    List<HistoricoFuncionarioResponse> funcionariosSetor =
                            funcionarios.stream()
                                    .filter(f -> f.getSetor().equalsIgnoreCase(setor))
                                    .toList();

                    BigDecimal custoTotalSetor = funcionariosSetor.stream()
                            .map(HistoricoFuncionarioResponse::getValorTotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    long qtdFuncionarios = funcionariosSetor.stream()
                            .map(HistoricoFuncionarioResponse::getFuncionarioId)
                            .distinct()
                            .count();

                    BigDecimal porcentagem =
                            custoTotalGeral.compareTo(BigDecimal.ZERO) == 0
                                    ? BigDecimal.ZERO
                                    : custoTotalSetor
                                    .multiply(BigDecimal.valueOf(100))
                                    .divide(
                                            custoTotalGeral,
                                            2,
                                            java.math.RoundingMode.HALF_UP
                                    );

                    return new VisaoGeralCustoSetorResponse(
                            setor,
                            custoTotalSetor,
                            porcentagem,
                            qtdFuncionarios
                    );
                })
                .toList();
    }
}

package sptech.school.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Pagamento;
import sptech.school.entity.PagamentoEscala;
import sptech.school.entity.Setor;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.PeriodoVisaoGeral;
import sptech.school.entity.enums.StatusPagamento;
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.repository.PagamentoRepository;
import sptech.school.repository.SetorRepository;
import sptech.school.util.PeriodoVisaoGeralUtil;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.ChronoUnit;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EscalaFuncionarioRepository escalaFuncionarioRepository;
    private final PagamentoRepository pagamentoRepository;
    private final SetorRepository setorRepository;

    @Transactional(readOnly = true)
    public byte[] gerarPdf(PeriodoVisaoGeral periodo, LocalDate referencia, Long setorId) {
        Janela janela = janela(periodo, referencia);
        Janela anterior = anterior(janela);
        Dados dados = calcular(periodo, janela.inicio(), janela.fim(), setorId);
        Dados dadosAnteriores = calcular(periodo, anterior.inicio(), anterior.fim(), setorId);
        String html = html(periodo, janela, dados, dadosAnteriores, setorId);

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            new PdfRendererBuilder()
                    .useFastMode()
                    .useSVGDrawer(new BatikSVGDrawer())
                    .withHtmlContent(html, null)
                    .toStream(output)
                    .run();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Não foi possível gerar o relatório PDF.", exception);
        }
    }

    public String nomeArquivo(PeriodoVisaoGeral periodo, LocalDate referencia) {
        Janela janela = janela(periodo, referencia);
        return janela.inicio() + "_" + janela.fim();
    }

    private Janela janela(PeriodoVisaoGeral periodo, LocalDate referencia) {
        if (referencia == null) {
            return new Janela(PeriodoVisaoGeralUtil.calcularInicio(periodo), PeriodoVisaoGeralUtil.calcularFim(periodo));
        }
        return switch (periodo) {
            case SEMANAL -> new Janela(referencia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                    referencia.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));
            case MENSAL -> new Janela(referencia.withDayOfMonth(1), referencia.with(TemporalAdjusters.lastDayOfMonth()));
            case SEMESTRAL -> new Janela(referencia.withDayOfMonth(1).minusMonths(5), referencia.with(TemporalAdjusters.lastDayOfMonth()));
            case ANUAL -> new Janela(referencia.withDayOfMonth(1).minusMonths(11), referencia.with(TemporalAdjusters.lastDayOfMonth()));
        };
    }

    private Janela anterior(Janela janela) {
        long dias = ChronoUnit.DAYS.between(janela.inicio(), janela.fim()) + 1;
        return new Janela(janela.inicio().minusDays(dias), janela.inicio().minusDays(1));
    }

    private Dados calcular(PeriodoVisaoGeral periodo, LocalDate inicio, LocalDate fim, Long setorId) {
        List<EscalaFuncionario> escalas = escalaFuncionarioRepository.buscarPorPeriodo(inicio, fim).stream()
                .filter(ef -> setorId == null || Objects.equals(ef.getFuncionario().getSetor().getId(), setorId))
                .toList();
        List<Pagamento> pagamentos = pagamentoRepository.buscarParaRelatorio(inicio, fim);
        Map<Long, PessoaBuilder> pessoas = new LinkedHashMap<>();
        for (EscalaFuncionario escala : escalas) {
            Funcionario funcionario = escala.getFuncionario();
            PessoaBuilder pessoa = pessoas.computeIfAbsent(funcionario.getId(), id -> new PessoaBuilder(funcionario));
            pessoa.datas.put(escala.getEscala().getDataEscala(), escala.getEscala().getTurno().name());
        }

        Map<Long, List<PagamentoEscala>> pagosPorPessoa = new LinkedHashMap<>();
        for (Pagamento pagamento : pagamentos) {
            List<PagamentoEscala> vinculosNoPeriodo = pagamento.getEscalas().stream()
                    .filter(vinculo -> {
                        LocalDate data = vinculo.getEscalaFuncionario().getEscala().getDataEscala();
                        return !data.isBefore(inicio) && !data.isAfter(fim)
                                && pessoas.containsKey(pagamento.getFuncionario().getId());
                    })
                    .toList();
            if (vinculosNoPeriodo.isEmpty()) continue;
            Set<LocalDate> diasNoPagamento = pagamento.getEscalas().stream()
                    .map(vinculo -> vinculo.getEscalaFuncionario().getEscala().getDataEscala())
                    .collect(Collectors.toSet());
            Set<LocalDate> diasNoPeriodo = vinculosNoPeriodo.stream()
                    .map(vinculo -> vinculo.getEscalaFuncionario().getEscala().getDataEscala())
                    .collect(Collectors.toSet());
            for (PagamentoEscala vinculo : pagamento.getEscalas()) {
                LocalDate data = vinculo.getEscalaFuncionario().getEscala().getDataEscala();
                if (data.isBefore(inicio) || data.isAfter(fim) || !pessoas.containsKey(pagamento.getFuncionario().getId())) continue;
                if (pagamento.getStatus() == StatusPagamento.PAGO) {
                    pagosPorPessoa.computeIfAbsent(pagamento.getFuncionario().getId(), id -> new ArrayList<>()).add(vinculo);
                }
            }
            if (pagamento.getStatus() == StatusPagamento.PAGO) {
                // Distribute payment across days in the original payment, rounding per-day
                // but ensure sum of distributed amounts equals original pagamento.getValor().
                int totalDiasPagamento = Math.max(1, diasNoPagamento.size());
                BigDecimal valorTotal = pagamento.getValor();
                BigDecimal diariaExata = valorTotal.divide(BigDecimal.valueOf(totalDiasPagamento), 10, RoundingMode.HALF_UP);
                List<LocalDate> dias = new ArrayList<>(diasNoPeriodo);
                dias.sort(Comparator.naturalOrder());
                BigDecimal acumulado = BigDecimal.ZERO;
                BigDecimal valorNoPeriodo = BigDecimal.ZERO;
                for (int i = 0; i < dias.size(); i++) {
                    BigDecimal parcela;
                    // For non-last days, round the exact daily amount; last day gets the residual to reconcile exactly
                    if (i < dias.size() - 1) {
                        parcela = diariaExata.setScale(2, RoundingMode.HALF_UP);
                        acumulado = acumulado.add(parcela);
                    } else {
                        parcela = valorTotal.subtract(acumulado).setScale(2, RoundingMode.HALF_UP);
                        // Ensure no negative rounding artefact
                        if (parcela.compareTo(BigDecimal.ZERO) < 0) parcela = BigDecimal.ZERO;
                        acumulado = acumulado.add(parcela);
                    }
                    LocalDate dia = dias.get(i);
                    if (!dia.isBefore(inicio) && !dia.isAfter(fim)) {
                        valorNoPeriodo = valorNoPeriodo.add(parcela);
                    }
                }
                pessoas.get(pagamento.getFuncionario().getId())
                        .adicionarPagamento(pagamento.getFormaPagamento(), valorNoPeriodo, pagamento.getDataPagamento());
            }
        }

        List<Pessoa> pessoasFinal = pessoas.values().stream()
                .filter(pessoa -> !pessoa.datas.isEmpty())
                .map(pessoa -> pessoa.finalizar(pagosPorPessoa.getOrDefault(pessoa.id, List.of()))).toList();
        BigDecimal previsto = pessoasFinal.stream().map(Pessoa::valorPrevisto).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pago = pessoasFinal.stream().map(Pessoa::valorPago).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Set<Pessoa>> porSetor = pessoasFinal.stream().collect(Collectors.groupingBy(Pessoa::setor, TreeMap::new, Collectors.toSet()));
        List<SetorResumo> setores = setorRepository.findAll().stream().map(setor -> {
            List<Pessoa> lista = new ArrayList<>(porSetor.getOrDefault(setor.getNome(), Set.of()));
            BigDecimal valor = lista.stream().map(Pessoa::valorPrevisto).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal valorPago = lista.stream().map(Pessoa::valorPago).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new SetorResumo(setor.getNome(), valor, valorPago, valor.subtract(valorPago).max(BigDecimal.ZERO), lista.size());
        }).toList();
        List<Metodo> metodos = metodoResumo(pessoasFinal);
        List<Serie> serie = construirSeries(periodo, inicio, fim, pessoasFinal);
        long fins = escalas.stream().map(ef -> ef.getEscala().getDataEscala()).distinct().filter(data -> data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY).count();
        long sabados = escalas.stream().filter(ef -> ef.getEscala().getDataEscala().getDayOfWeek() == DayOfWeek.SATURDAY).count();
        long domingos = escalas.stream().filter(ef -> ef.getEscala().getDataEscala().getDayOfWeek() == DayOfWeek.SUNDAY).count();
        return new Dados(inicio, fim, previsto, pago, pessoasFinal, setores, metodos, serie, fins, sabados, domingos);
    }

    private List<Serie> construirSeries(PeriodoVisaoGeral periodo, LocalDate inicio, LocalDate fim, List<Pessoa> pessoas) {
        Map<LocalDate, Serie> series = new TreeMap<>();
        if (periodo == PeriodoVisaoGeral.SEMANAL) {
            for (LocalDate data = inicio; !data.isAfter(fim); data = data.plusDays(1)) {
                if (data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    series.put(data, new Serie(data, rotuloSerie(periodo, data)));
                }
            }
        } else if (periodo == PeriodoVisaoGeral.MENSAL) {
            LocalDate sabado = inicio.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            for (; !sabado.isAfter(fim); sabado = sabado.plusWeeks(1)) {
                series.put(sabado, new Serie(sabado, rotuloSerie(periodo, sabado)));
            }
        } else {
            for (YearMonth mes = YearMonth.from(inicio); !mes.isAfter(YearMonth.from(fim)); mes = mes.plusMonths(1)) {
                LocalDate chave = mes.atDay(1);
                series.put(chave, new Serie(chave, rotuloSerie(periodo, chave)));
            }
        }
        for (Pessoa pessoa : pessoas) {
            for (LocalDate data : pessoa.datas.keySet()) {
                LocalDate chave = chaveSerie(periodo, data);
                Serie serie = series.computeIfAbsent(chave, key -> new Serie(key, rotuloSerie(periodo, key)));
                serie.total = serie.total.add(pessoa.valorDiaria);
                serie.setores.merge(pessoa.setor, pessoa.valorDiaria, BigDecimal::add);
            }
        }
        return new ArrayList<>(series.values());
    }

    private LocalDate chaveSerie(PeriodoVisaoGeral periodo, LocalDate data) {
        return switch (periodo) {
            case SEMANAL -> data;
            case MENSAL -> data.getDayOfWeek() == DayOfWeek.SUNDAY ? data.minusDays(1) : data;
            case SEMESTRAL, ANUAL -> data.withDayOfMonth(1);
        };
    }

    private String rotuloSerie(PeriodoVisaoGeral periodo, LocalDate chave) {
        return switch (periodo) {
            case SEMANAL -> chave.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.forLanguageTag("pt-BR"))
                    + " " + chave.format(DateTimeFormatter.ofPattern("dd/MM"));
            case MENSAL -> {
                LocalDate domingo = chave.plusDays(1);
                yield chave.format(DateTimeFormatter.ofPattern("dd/MM")) + "–" + domingo.format(DateTimeFormatter.ofPattern("dd/MM"));
            }
            case SEMESTRAL, ANUAL -> chave.format(DateTimeFormatter.ofPattern("MMM/yy", java.util.Locale.forLanguageTag("pt-BR")));
        };
    }

    private List<Metodo> metodoResumo(List<Pessoa> pessoas) {
        Map<String, BigDecimal> valores = new LinkedHashMap<>();
        pessoas.forEach(pessoa -> pessoa.valoresPorForma.forEach((forma, valor) -> valores.merge(forma, valor, BigDecimal::add)));
        BigDecimal total = valores.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return valores.entrySet().stream().map(entry -> new Metodo(entry.getKey(), entry.getValue(), total.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : entry.getValue().multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP))).toList();
    }

    private String html(PeriodoVisaoGeral periodo, Janela janela, Dados dados, Dados anterior, Long setorId) {
        BigDecimal pendente = dados.previsto.subtract(dados.pago).max(BigDecimal.ZERO);
        String setorFiltro = setorId == null
                ? "Todos os setores"
                : setorRepository.findById(setorId).map(Setor::getNome).orElse("Setor " + setorId);
        StringBuilder body = new StringBuilder();
        body.append("<!DOCTYPE html><html xmlns='http://www.w3.org/1999/xhtml'><head><meta charset='UTF-8'/><style>")
                .append("@page{size:A4 portrait;margin:16mm 14mm 18mm 14mm;@bottom-center{content:'Gerado pelo sistema · Rancho do Comanche · página ' counter(page) ' de ' counter(pages);color:#64748b;font-size:8pt}}body{font-family:Arial,sans-serif;color:#0f172a;font-size:10pt}h1{font-size:22pt;margin:0;color:#f04a00}h2{font-size:14pt;border-bottom:2px solid #f04a00;padding-bottom:5px}.header{border-bottom:5px solid #f04a00;padding-bottom:12px}.muted{color:#64748b}.cards{display:table;width:100%;table-layout:fixed;margin:15px 0}.card{display:table-cell;width:20%;padding:9px;background:#fff7ed;border-right:7px solid #fff}.card:last-child{border-right:0}.card b{display:block;font-size:15pt;margin-top:5px}.grid{display:table;width:100%;table-layout:fixed;border-collapse:separate;border-spacing:15px 0}.grid td{display:table-cell;width:50%;vertical-align:top}.bar{height:8px;background:#e5e7eb;margin:4px 0 8px}.fill{height:100%;background:#f04a00}.evolution{page-break-inside:avoid}.sector{page-break-inside:avoid;margin-top:15px}.sectorTitle{padding:7px;background:#fff7ed;border-left:4px solid #f04a00;font-size:12pt;font-weight:bold}.sector table{width:100%;border-collapse:collapse}.sector th{background:#fff7ed;text-align:left}.sector td,.sector th{padding:6px;border-bottom:1px solid #e5e7eb}.num{text-align:right}.pending{background:#fffbeb;padding:9px;margin-top:18px}.check{display:inline-block;width:9px;height:9px;border:1px solid #64748b;margin-right:5px;vertical-align:-1px}.chartEmpty{text-align:center;color:#64748b;height:260px;padding-top:120px;box-sizing:border-box}.insights li{margin:4px 0}")
                .append("</style></head><body>")
                .append("<div class='header'><h1>Rancho do Comanche</h1><div>Relatório de Mão de Obra</div><div class='muted'>")
                .append(escape(periodo.name())).append(" · ").append(DATA.format(janela.inicio())).append(" a ").append(DATA.format(janela.fim()))
                .append(" · ").append(escape(setorFiltro)).append(" · Gerado em ").append(DATA_HORA.format(LocalDateTime.now(ZONA))).append("</div></div>")
                .append("<div class='cards'>").append(card("Previsto", dinheiro(dados.previsto))).append(card("Pago", dinheiro(dados.pago))).append(card("Pendente", dinheiro(pendente))).append(card("Equipe", String.valueOf(dados.pessoas.size()))).append(card("Média/pessoa", dinheiro(dados.pessoas.isEmpty() ? BigDecimal.ZERO : dados.previsto.divide(BigDecimal.valueOf(dados.pessoas.size()), 2, RoundingMode.HALF_UP)))).append("</div>")
                .append("<h2>Insights</h2><ul class='insights'>").append(insights(dados, anterior, pendente)).append("</ul>")
                .append("<div class='evolution'><h2>Evolução</h2><p class='muted'>").append(subtituloSerie(periodo)).append("</p>")
                .append(svgEvolucao(periodo, dados.serie)).append("</div>")
                .append("<table class='grid'><tr><td><h2>Setores</h2>").append(barras(dados.setores, dados.previsto)).append("</td><td><h2>Métodos de pagamento</h2>").append(metodosHtml(dados.metodos)).append("<p>Sábado: ").append(dados.sabados).append(" ").append(plural(dados.sabados, "escala", "escalas")).append(" · Domingo: ").append(dados.domingos).append(" ").append(plural(dados.domingos, "escala", "escalas")).append("</p></td></tr></table>")
                .append("<h2>Detalhamento</h2>");
        dados.setores.stream().filter(setor -> dados.pessoas.stream().anyMatch(pessoa -> pessoa.setor.equals(setor.nome))).forEach(setor -> {
            body.append("<div class='sector'><div class='sectorTitle'>").append(escape(setor.nome)).append(" · ").append(dinheiro(setor.previsto)).append("</div><table><thead><tr><th>Funcionário</th><th>Dias</th><th>Diária</th><th>Transporte</th><th>Previsto</th><th>Pago</th><th>Status</th></tr></thead><tbody>");
            dados.pessoas.stream().filter(pessoa -> pessoa.setor.equals(setor.nome)).forEach(pessoa -> body.append("<tr><td>").append(escape(pessoa.nome)).append("</td><td>").append(pessoa.datas.size()).append("</td><td class='num'>").append(dinheiro(pessoa.valorDiaria)).append("</td><td>").append(pessoa.transporte ? "Sim" : "Não").append("</td><td class='num'>").append(dinheiro(pessoa.valorPrevisto)).append("</td><td class='num'>").append(dinheiro(pessoa.valorPago)).append("</td><td>").append(escape(pessoa.status)).append("</td></tr>"));
            body.append("</tbody></table></div>");
        });
        body.append("<div class='pending'><h2>Pendências para pagamento</h2>");
        dados.pessoas.stream().filter(pessoa -> pessoa.valorPrevisto.subtract(pessoa.valorPago).compareTo(BigDecimal.ZERO) > 0).forEach(pessoa -> body.append("<span class='check'></span>").append(escape(pessoa.nome)).append(" · ").append(escape(pessoa.setor)).append(" · ").append(dinheiro(pessoa.valorPrevisto.subtract(pessoa.valorPago))).append(" · PIX: ").append(escape(mask(pessoa.chavePix))).append("<br/>"));
        body.append("</div></body></html>");
        return body.toString();
    }

    private String card(String nome, String valor) { return "<div class='card'><span class='muted'>" + nome + "</span><b>" + valor + "</b></div>"; }
    private String dinheiro(BigDecimal valor) { return NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("pt-BR")).format(valor.setScale(2, RoundingMode.HALF_UP)); }
    private String barras(List<SetorResumo> setores, BigDecimal total) { StringBuilder html = new StringBuilder(); for (SetorResumo setor : setores) { BigDecimal percentual = total.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : setor.previsto.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP); html.append("<div>").append(escape(setor.nome)).append(" <b class='num'>").append(dinheiro(setor.previsto)).append("</b><div class='bar'><div class='fill' style='width:").append(percentual).append("%'></div></div></div>"); } return html.toString(); }
    private String metodosHtml(List<Metodo> metodos) { StringBuilder html = new StringBuilder(); for (Metodo metodo : metodos) html.append("<p><b>").append(escape(metodo.nome)).append("</b>: ").append(dinheiro(metodo.valor)).append(" ( ").append(metodo.percentual).append("% )</p>"); return html.toString(); }
    private String insights(Dados dados, Dados anterior, BigDecimal pendente) { List<String> itens = new ArrayList<>(); if (anterior.previsto.compareTo(BigDecimal.ZERO) > 0) { BigDecimal delta = dados.previsto.subtract(anterior.previsto); BigDecimal percentual = delta.multiply(BigDecimal.valueOf(100)).divide(anterior.previsto, 1, RoundingMode.HALF_UP); itens.add("O previsto é " + dinheiro(dados.previsto) + ", variação de " + percentual + "% frente ao período anterior."); } if (!dados.setores.isEmpty()) itens.add("O setor de maior custo previsto é " + dados.setores.stream().max(Comparator.comparing(SetorResumo::previsto)).orElseThrow().nome + "."); if (pendente.compareTo(BigDecimal.ZERO) > 0) itens.add("Existem " + dinheiro(pendente) + " pendentes para conferência."); return itens.stream().limit(5).map(item -> "<li>" + escape(item) + "</li>").collect(Collectors.joining()); }
    private String subtituloSerie(PeriodoVisaoGeral periodo) {
        return switch (periodo) {
            case SEMANAL -> "Custo previsto por dia (sáb/dom)";
            case MENSAL -> "Custo previsto por fim de semana";
            case SEMESTRAL, ANUAL -> "Custo previsto por mês";
        };
    }

    private String svgEvolucao(PeriodoVisaoGeral periodo, List<Serie> series) {
        if (series.isEmpty()) return "<div class='chartEmpty'>Sem dados no período</div>";
        BigDecimal maior = series.stream().map(serie -> serie.total).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal passo = niceStep(maior);
        BigDecimal max = passo.multiply(BigDecimal.valueOf(5));
        int left = 62, top = 28, bottom = 205, plotHeight = bottom - top, plotWidth = 620;
        int slot = Math.max(1, plotWidth / series.size());
        int barWidth = Math.min(56, Math.max(8, (int) (slot * 0.6)));
        List<String> setores = series.stream().flatMap(serie -> serie.setores.keySet().stream()).distinct().toList();
        StringBuilder svg = new StringBuilder("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 700 260' width='100%' height='260' font-family='Helvetica, Arial, sans-serif'>");
        for (int linha = 0; linha <= 5; linha++) {
            int y = bottom - (plotHeight * linha / 5);
            BigDecimal valor = max.multiply(BigDecimal.valueOf(linha)).divide(BigDecimal.valueOf(5), 2, RoundingMode.HALF_UP);
            svg.append("<line x1='").append(left).append("' y1='").append(y).append("' x2='682' y2='").append(y).append("' stroke='#e5e7eb' stroke-width='1'/>")
                    .append("<text x='4' y='").append(y + 4).append("' font-size='11' fill='#64748b'>").append(escape(compacto(valor))).append("</text>");
        }
        svg.append("<line x1='").append(left).append("' y1='").append(bottom).append("' x2='682' y2='").append(bottom).append("' stroke='#64748b' stroke-width='1'/>");
        for (int indice = 0; indice < series.size(); indice++) {
            Serie serie = series.get(indice);
            int centro = left + slot * indice + slot / 2;
            int x = centro - barWidth / 2;
            int alturaTotal = maior.signum() == 0 ? 0 : serie.total.multiply(BigDecimal.valueOf(plotHeight)).divide(max, 0, RoundingMode.HALF_UP).intValue();
            int yAtual = bottom;
            for (String setor : setores) {
                BigDecimal valor = serie.setores.getOrDefault(setor, BigDecimal.ZERO);
                int altura = maior.signum() == 0 ? 0 : valor.multiply(BigDecimal.valueOf(plotHeight)).divide(max, 0, RoundingMode.HALF_UP).intValue();
                if (altura > 0) {
                    yAtual -= altura;
                    svg.append("<rect x='").append(x).append("' y='").append(yAtual).append("' width='").append(barWidth).append("' height='").append(altura).append("' fill='").append(corSetor(setor)).append("'/>");
                }
            }
            if (serie.total.signum() > 0) {
                svg.append("<text x='").append(centro).append("' y='").append(Math.max(16, bottom - alturaTotal - 6)).append("' text-anchor='middle' font-size='11' font-weight='bold' fill='#0f172a'>").append(escape(dinheiro(serie.total))).append("</text>");
            } else {
                svg.append("<text x='").append(centro).append("' y='").append(bottom - 6).append("' text-anchor='middle' font-size='11' fill='#64748b'>—</text>");
            }
            svg.append("<text x='").append(centro).append("' y='225' text-anchor='middle' font-size='11' fill='#0f172a'>").append(escape(serie.nome)).append("</text>");
        }
        int legendaX = left;
        for (String setor : setores) {
            svg.append("<rect x='").append(legendaX).append("' y='240' width='10' height='10' fill='").append(corSetor(setor)).append("'/>")
                    .append("<text x='").append(legendaX + 14).append("' y='249' font-size='11' fill='#0f172a'>").append(escape(setor)).append("</text>");
            legendaX += 90 + setor.length() * 4;
        }
        return svg.append("</svg>").toString();
    }

    private BigDecimal niceStep(BigDecimal maior) {
        if (maior == null || maior.signum() <= 0) return BigDecimal.TEN;
        double bruto = maior.doubleValue() / 5d;
        double magnitude = Math.pow(10, Math.floor(Math.log10(bruto)));
        double normalizado = bruto / magnitude;
        double arredondado = normalizado <= 1 ? 1 : normalizado <= 2 ? 2 : normalizado <= 5 ? 5 : 10;
        return BigDecimal.valueOf(arredondado * magnitude).setScale(2, RoundingMode.CEILING);
    }

    private String compacto(BigDecimal valor) {
        if (valor.compareTo(BigDecimal.valueOf(1000)) >= 0) {
            return "R$ " + valor.divide(BigDecimal.valueOf(1000), 1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + " mil";
        }
        return "R$ " + valor.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private String corSetor(String setor) {
        return switch (setor == null ? "" : setor.toLowerCase(java.util.Locale.ROOT)) {
            case "cozinha" -> "#16a34a";
            case "salão", "salao" -> "#2563eb";
            case "atividades" -> "#9333ea";
            case "garçom", "garcom" -> "#ea580c";
            default -> "#94a3b8";
        };
    }

    private String plural(long quantidade, String singular, String plural) {
        return quantidade == 1 ? singular : plural;
    }
    private String mask(String chave) { if (chave == null || chave.isBlank()) return "—"; String limpa = chave.trim(); return "*".repeat(Math.max(0, limpa.length() - 4)) + limpa.substring(Math.max(0, limpa.length() - 4)); }
    private String escape(String valor) { return valor == null ? "" : valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }

    private record Janela(LocalDate inicio, LocalDate fim) { }
    private record SetorResumo(String nome, BigDecimal previsto, BigDecimal pago, BigDecimal pendente, int quantidade) { }
    private record Metodo(String nome, BigDecimal valor, BigDecimal percentual) { }
    private static class Serie { LocalDate chave; String nome; BigDecimal total = BigDecimal.ZERO; Map<String, BigDecimal> setores = new LinkedHashMap<>(); Serie(LocalDate chave, String nome) { this.chave = chave; this.nome = nome; } }
    private record Dados(LocalDate inicio, LocalDate fim, BigDecimal previsto, BigDecimal pago, List<Pessoa> pessoas, List<SetorResumo> setores, List<Metodo> metodos, List<Serie> serie, long finsDeSemana, long sabados, long domingos) { }
    private static class PessoaBuilder {
        final Long id; final String nome; final String setor; final BigDecimal valorDiaria; final String chavePix; final boolean transporte; final Map<LocalDate, String> datas = new TreeMap<>(); final Map<String, BigDecimal> valoresPorForma = new LinkedHashMap<>(); BigDecimal valorPago = BigDecimal.ZERO; LocalDate dataPagamento;
        PessoaBuilder(Funcionario funcionario) { id = funcionario.getId(); nome = funcionario.getNome(); setor = funcionario.getSetor().getNome(); valorDiaria = funcionario.getValorDiaria(); chavePix = funcionario.getChavePix(); transporte = Boolean.TRUE.equals(funcionario.getAjudaTransporte()); }
        void adicionarPagamento(FormaPagamento forma, BigDecimal valor, LocalDate data) { if (forma != null) valoresPorForma.merge(forma.name(), valor, BigDecimal::add); valorPago = valorPago.add(valor); dataPagamento = data; }
        Pessoa finalizar(List<PagamentoEscala> pagos) { BigDecimal previsto = valorDiaria.multiply(BigDecimal.valueOf(datas.size())); String status = pagos.isEmpty() ? "A_GERAR" : pagos.size() >= datas.size() ? "PAGO" : "PENDENTE"; return new Pessoa(nome, setor, datas, valorDiaria, transporte, chavePix, previsto, valorPago, status, valoresPorForma.keySet().stream().collect(Collectors.joining(", ")), dataPagamento, valoresPorForma); }
    }
    private record Pessoa(String nome, String setor, Map<LocalDate, String> datas, BigDecimal valorDiaria, boolean transporte, String chavePix, BigDecimal valorPrevisto, BigDecimal valorPago, String status, String formaPagamento, LocalDate dataPagamento, Map<String, BigDecimal> valoresPorForma) { }
}

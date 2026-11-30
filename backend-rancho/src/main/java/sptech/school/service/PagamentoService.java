package sptech.school.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sptech.school.dto.response.PagamentoResponse;
import sptech.school.dto.response.PagamentoResumoResponse;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.PagamentoEscala;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.StatusPagamento;
import sptech.school.mapper.PagamentoMapper;
import sptech.school.repository.PagamentoEscalaRepository;
import sptech.school.repository.PagamentoRepository;
import sptech.school.entity.Pagamento;
import sptech.school.config.RanchoTime;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final PagamentoEscalaRepository pagamentoEscalaRepository;
    private final PagamentoMapper pagamentoMapper;

    @Transactional
    public Map<String, Object> gerarPagamentos() {

        log.info("Iniciando geração de pagamentos.");

        List<EscalaFuncionario> escalasNaoPagas =
                pagamentoEscalaRepository.findEscalasAindaNaoPagas(
                        LocalDate.now(RanchoTime.CLOCK).with(
                                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));

        if (escalasNaoPagas.isEmpty()) {
            log.info("Não existem escalas pendentes de pagamento.");

            return Map.of(
                    "quantidadeGerada", 0,
                    "ultimaEscalaData", ""
            );
        }

        LocalDate periodoInicio = escalasNaoPagas.stream()
                .map(ef -> ef.getEscala().getDataEscala())
                .min(LocalDate::compareTo)
                .orElseThrow();

        LocalDate periodoFim = escalasNaoPagas.stream()
                .map(ef -> ef.getEscala().getDataEscala())
                .max(LocalDate::compareTo)
                .orElseThrow();

        Map<Long, List<EscalaFuncionario>> escalasPorFuncionario =
                escalasNaoPagas.stream()
                        .collect(Collectors.groupingBy(
                                ef -> ef.getFuncionario().getId()
                        ));

        List<Pagamento> cicloAtivo = buscarCicloAtivo();
        String lote = cicloAtivo.isEmpty()
                ? UUID.randomUUID().toString()
                : cicloAtivo.getFirst().getLoteGeracao();

        int quantidadeGerada = 0;

        for (Map.Entry<Long, List<EscalaFuncionario>> entrada
                : escalasPorFuncionario.entrySet()) {

            Long funcionarioId = entrada.getKey();

            List<EscalaFuncionario> participacoes = entrada.getValue();

            BigDecimal valorDiaria =
                    participacoes.get(0).getFuncionario().getValorDiaria();

            // Count distinct dates that are still unpaid for this employee, considering already paid dates
            List<LocalDate> datasParticipacoes = participacoes.stream()
                    .map(ef -> ef.getEscala().getDataEscala())
                    .distinct()
                    .toList();

            // Fetch already paid pagamentos for these dates (repository expects start/end period)
            LocalDate inicioConsulta = datasParticipacoes.stream().min(LocalDate::compareTo).orElse(periodoInicio);
            LocalDate fimConsulta = datasParticipacoes.stream().max(LocalDate::compareTo).orElse(periodoFim);
            List<Pagamento> pagamentosPagos = pagamentoRepository.buscarPagosPelasDatasTrabalhadas(inicioConsulta, fimConsulta);

            // Determine which dates are already settled (appear in existing pagamentos' escalas)
            java.util.Set<LocalDate> datasPagas = pagamentosPagos.stream()
                    .filter(p -> p.getFuncionario().getId().equals(funcionarioId))
                    .flatMap(p -> p.getEscalas().stream())
                    .map(pe -> pe.getEscalaFuncionario().getEscala().getDataEscala())
                    .collect(Collectors.toSet());

            long diasAPagar = datasParticipacoes.stream()
                    .filter(d -> !datasPagas.contains(d))
                    .count();

            BigDecimal valorTotal = valorDiaria.multiply(BigDecimal.valueOf(diasAPagar));

            Pagamento pagamento = new Pagamento();
            pagamento.setPeriodoInicio(periodoInicio);
            pagamento.setPeriodoFim(periodoFim);
            pagamento.setFuncionario(participacoes.get(0).getFuncionario());
            pagamento.setValor(valorTotal);
            pagamento.setLoteGeracao(lote);

            pagamentoRepository.save(pagamento);

            for (EscalaFuncionario participacao : participacoes) {

                PagamentoEscala pagamentoEscala = new PagamentoEscala();

                pagamentoEscala.setPagamento(pagamento);
                pagamentoEscala.setEscalaFuncionario(participacao);

                pagamentoEscalaRepository.save(pagamentoEscala);
                pagamento.getEscalas().add(pagamentoEscala);
            }

            quantidadeGerada++;

            log.info(
                    "Grupo de pagamento processado. funcionarioId={}, escalas={}",
                    funcionarioId,
                    participacoes.size()
            );
        }

        return Map.of(
                "quantidadeGerada", quantidadeGerada,
                "ultimaEscalaData", periodoFim.toString()
        );
    }

    @Transactional
    public PagamentoResponse pagar(Long pagamentoId, FormaPagamento formaPagamento) {
        log.info("Iniciando pagamento. Pagamento ID: {}, Forma: {}", pagamentoId, formaPagamento);

        Pagamento pagamento = pagamentoRepository.findById(pagamentoId)
                .orElseThrow(() -> new RuntimeException("Pagamento não encontrado."));

        if (pagamento.getStatus() == StatusPagamento.PAGO) {
            throw new RuntimeException("Pagamento já foi realizado.");
        }

        if (formaPagamento == null) {
            throw new RuntimeException("A forma de pagamento é obrigatória.");
        }

        validarCicloAtivo(pagamento);
        pagamento.setFormaPagamento(formaPagamento);
        pagamento.setStatus(StatusPagamento.PAGO);
        pagamento.setDataPagamento(LocalDate.now(RanchoTime.CLOCK));

        // save will trigger optimistic locking via @Version on Pagamento entity
        pagamentoRepository.save(pagamento);

        log.info("Pagamento realizado com sucesso. pagamentoId={}, forma={}",
                pagamento.getId(),
                pagamento.getFormaPagamento());

        return pagamentoMapper.toResponse(pagamento);
    }

    @Transactional
    public PagamentoResponse desfazer(Long pagamentoId) {
        log.info("Desfazendo pagamento. Pagamento ID: {}", pagamentoId);

        Pagamento pagamento = pagamentoRepository.findById(pagamentoId)
                .orElseThrow(() -> new RuntimeException("Pagamento não encontrado."));

        if (pagamento.getStatus() != StatusPagamento.PAGO) {
            throw new RuntimeException("Este pagamento ainda não foi realizado.");
        }

        validarCicloAtivo(pagamento);
        FormaPagamento formaAnterior = pagamento.getFormaPagamento();

        pagamento.setStatus(StatusPagamento.PENDENTE);
        pagamento.setFormaPagamento(null);
        pagamento.setDataPagamento(null);

        pagamentoRepository.save(pagamento);

        log.info("Pagamento desfeito. pagamentoId={}, formaAnterior={}",
                pagamento.getId(), formaAnterior);

        return pagamentoMapper.toResponse(pagamento);
    }

    @Transactional
    public PagamentoResumoResponse resumoPeriodo() {

        log.info("Iniciando consulta do resumo do período.");

        List<Pagamento> pagamentos = buscarCicloAtivo();

        if (pagamentos.isEmpty()) {

            return pagamentoMapper.toResumoResponse(
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    null
            );
        }

        BigDecimal totalPagoPix = somarPagos(pagamentos, FormaPagamento.PIX);
        BigDecimal totalPagoDinheiro = somarPagos(pagamentos, FormaPagamento.DINHEIRO);
        BigDecimal custoTotalMO = pagamentos.stream()
                .map(Pagamento::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        log.info("Resumo calculado. PIX: {}, Dinheiro: {}, Custo total M.O.: {}", totalPagoPix,
                totalPagoDinheiro, custoTotalMO);

        PagamentoResumoResponse resumo = pagamentoMapper.toResumoResponse(
                totalPagoPix, totalPagoDinheiro, custoTotalMO, null);
        resumo.setInicio(pagamentos.stream().map(Pagamento::getPeriodoInicio)
                .min(LocalDate::compareTo).orElseThrow());
        resumo.setFim(pagamentos.stream().map(Pagamento::getPeriodoFim)
                .max(LocalDate::compareTo).orElseThrow());
        return resumo;
    }

    @Transactional
    public List<PagamentoResponse> listarPendentes(String setor) {

        log.info("Listando pagamentos pendentes. Setor: {}",
                setor == null ? "TODOS" : setor);

        List<Pagamento> pagamentos = buscarCicloAtivo()
                .stream()
                .filter(p -> p.getStatus() == StatusPagamento.PENDENTE)
                .filter(p -> setor == null ||
                        p.getFuncionario().getSetor().getNome().equals(setor))
                .toList();

        log.info("Pagamentos pendentes encontrados: {}", pagamentos.size());

        return pagamentoMapper.toResponseList(pagamentos);
    }

    @Transactional
    public List<PagamentoResponse> listarPagos(String setor) {

        log.info("Listando pagamentos realizados. Setor: {}",
                setor == null ? "TODOS" : setor);

        List<Pagamento> pagamentos = buscarCicloAtivo()
                .stream()
                .filter(p -> p.getStatus() == StatusPagamento.PAGO)
                .filter(p -> setor == null ||
                        p.getFuncionario().getSetor().getNome().equals(setor))
                .toList();

        log.info("Pagamentos realizados encontrados: {}", pagamentos.size());

        return pagamentoMapper.toResponseList(pagamentos);
    }

    @Transactional
    public List<PagamentoResponse> listarTodos(String setor) {

        log.info("Listando pagamentos visíveis. Setor: {}",
                setor == null ? "TODOS" : setor);

        List<Pagamento> pagamentos = buscarCicloAtivo()
                .stream()
                .filter(p -> setor == null ||
                        p.getFuncionario().getSetor().getNome().equals(setor))
                .toList();

        log.info("Pagamentos encontrados: {}", pagamentos.size());

        return pagamentoMapper.toResponseList(pagamentos);
    }

    private List<Pagamento> buscarCicloAtivo() {
        Pagamento ultimo = pagamentoRepository.findTopByLoteGeracaoIsNotNullOrderByIdDesc()
                .orElse(null);
        if (ultimo == null) {
            return List.of();
        }

        List<Pagamento> pagamentos = pagamentoRepository.buscarPorLote(ultimo.getLoteGeracao());
        if (pagamentos.stream().anyMatch(p -> p.getStatus() == StatusPagamento.PENDENTE)) {
            return pagamentos;
        }

        LocalDate ultimaQuitacao = pagamentos.stream()
                .map(Pagamento::getDataPagamento)
                .filter(java.util.Objects::nonNull)
                .max(LocalDate::compareTo)
                .orElseThrow(() -> new IllegalStateException("Lote quitado sem data de pagamento."));
        if (!LocalDate.now(RanchoTime.CLOCK).isBefore(ultimaQuitacao.plusDays(2))) {
            return List.of();
        }
        return pagamentos;
    }

    private BigDecimal somarPagos(List<Pagamento> pagamentos, FormaPagamento forma) {
        return pagamentos.stream()
                .filter(p -> p.getStatus() == StatusPagamento.PAGO && p.getFormaPagamento() == forma)
                .map(Pagamento::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void validarCicloAtivo(Pagamento pagamento) {
        boolean ativo = buscarCicloAtivo().stream()
                .anyMatch(p -> p.getId().equals(pagamento.getId()));
        if (!ativo) {
            throw new RuntimeException("Não é permitido alterar pagamento fora do ciclo ativo.");
        }
    }

}

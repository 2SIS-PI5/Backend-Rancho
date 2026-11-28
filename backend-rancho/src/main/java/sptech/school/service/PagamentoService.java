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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
                pagamentoEscalaRepository.findEscalasAindaNaoPagas();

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

            pagamentoRepository.save(pagamento);

            for (EscalaFuncionario participacao : participacoes) {

                PagamentoEscala pagamentoEscala = new PagamentoEscala();

                pagamentoEscala.setPagamento(pagamento);
                pagamentoEscala.setEscalaFuncionario(participacao);

                pagamentoEscalaRepository.save(pagamentoEscala);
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

        pagamento.setFormaPagamento(formaPagamento);
        pagamento.setStatus(StatusPagamento.PAGO);
        pagamento.setDataPagamento(LocalDate.now());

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

        Pagamento ultimoPagamento = pagamentoRepository.findTopByOrderByIdDesc().orElse(null);

        if (ultimoPagamento == null) {

            return pagamentoMapper.toResumoResponse(
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    null
            );
        }

        LocalDate inicio = ultimoPagamento.getPeriodoInicio();
        LocalDate fim = ultimoPagamento.getPeriodoFim();

        log.info("Período utilizado no resumo: {} até {}", inicio, fim);

        BigDecimal totalPagoPix = pagamentoRepository.somarPagoPix(inicio, fim);

        BigDecimal totalPagoDinheiro = pagamentoRepository.somarPagoDinheiro(inicio, fim);

        BigDecimal custoTotalMO = pagamentoRepository.somarCustoTotalMO(inicio, fim);

        log.info("Resumo calculado. PIX: {}, Dinheiro: {}, Custo total M.O.: {}", totalPagoPix,
                totalPagoDinheiro, custoTotalMO);

        return pagamentoMapper.toResumoResponse(totalPagoPix, totalPagoDinheiro, custoTotalMO, ultimoPagamento);
    }

    @Transactional
    public List<PagamentoResponse> listarPendentes(String setor) {

        log.info("Listando pagamentos pendentes. Setor: {}",
                setor == null ? "TODOS" : setor);

        List<Pagamento> pagamentos = pagamentoRepository
                .buscarPagamentosPendentes()
                .stream()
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

        LocalDate dataLimite = LocalDate.now().minusDays(3);

        List<Pagamento> pagamentos = pagamentoRepository
                .buscarPagamentosVisiveis(dataLimite)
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

        LocalDate dataLimite = LocalDate.now().minusDays(3);

        List<Pagamento> pagamentos = pagamentoRepository
                .buscarPagamentosVisiveis(dataLimite)
                .stream()
                .filter(p -> setor == null ||
                        p.getFuncionario().getSetor().getNome().equals(setor))
                .toList();

        log.info("Pagamentos encontrados: {}", pagamentos.size());

        return pagamentoMapper.toResponseList(pagamentos);
    }

}

package sptech.school.service;

import org.springframework.transaction.annotation.Transactional;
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
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.entity.Pagamento;
import sptech.school.util.PeriodoPagamentoResolver;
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
    private final EscalaFuncionarioRepository escalaFuncionarioRepository;


    @Transactional
    public Map<String, Object> gerarPagamentos(LocalDate inicioSolicitado) {

        log.info("Iniciando geração de pagamentos.");

        PeriodoPagamentoResolver.Semana semana = PeriodoPagamentoResolver.semanaDe(
                inicioSolicitado == null ? LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")) : inicioSolicitado);
        if (PeriodoPagamentoResolver.ehFutura(semana.inicio())) {
            throw new IllegalArgumentException("Não é possível gerar pagamentos de semanas futuras.");
        }
        LocalDate hoje = LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
        List<EscalaFuncionario> escalasNaoPagas = pagamentoEscalaRepository
                .findEscalasSemPagamento(semana.inicio(), semana.fim(), hoje);

        int jaExistentes = pagamentoRepository.buscarDaSemana(
                semana.inicio(), semana.fim(), null, null).size();

        Map<Long, List<EscalaFuncionario>> escalasPorFuncionario =
                escalasNaoPagas.stream()
                        .collect(Collectors.groupingBy(
                                ef -> ef.getFuncionario().getId()
                        ));

        log.info(
                "Foram encontrados {} funcionários com pagamentos pendentes.",
                escalasPorFuncionario.size()
        );

        int quantidadeGerada = 0;

        for (Map.Entry<Long, List<EscalaFuncionario>> entrada
                : escalasPorFuncionario.entrySet()) {

            Long funcionarioId = entrada.getKey();

            List<EscalaFuncionario> participacoes = entrada.getValue();

            BigDecimal valorDiaria =
                    participacoes.get(0).getFuncionario().getValorDiaria();

            BigDecimal valorTotal = valorDiaria.multiply(
                    BigDecimal.valueOf(participacoes.size())
            );

            Pagamento pagamento = new Pagamento();
            pagamento.setPeriodoInicio(semana.inicio());
            pagamento.setPeriodoFim(semana.fim());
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
                    "Funcionário ID: {}, escalas: {}, diária: R${}, total: R${}",
                    funcionarioId,
                    participacoes.size(),
                    valorDiaria,
                    valorTotal
            );
        }

        return Map.of("quantidadeGerada", quantidadeGerada,
                "geradas", quantidadeGerada, "jaExistentes", jaExistentes);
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

        pagamentoRepository.save(pagamento);

        log.info("Pagamento realizado com sucesso. ID: {}, Funcionário: {}, Valor: {}, Forma: {}",
                pagamento.getId(), pagamento.getFuncionario().getNome(), pagamento.getValor(),
                pagamento.getFormaPagamento());

        return pagamentoMapper.toResponse(pagamento);
    }

    @Transactional(readOnly = true)
    public PagamentoResumoResponse resumoPeriodo(LocalDate inicioSolicitado) {

        log.info("Iniciando consulta do resumo do período.");
        PeriodoPagamentoResolver.Semana semana = PeriodoPagamentoResolver.semanaDe(
                inicioSolicitado == null ? PeriodoPagamentoResolver.semanaAtual().inicio() : inicioSolicitado);
        LocalDate inicio = semana.inicio();
        LocalDate fim = semana.fim();
        LocalDate hoje = LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
        PeriodoPagamentoResolver.Semana atual = PeriodoPagamentoResolver.semanaAtual();

        log.info("Período utilizado no resumo: {} até {}", inicio, fim);

        BigDecimal totalPagoPix = pagamentoRepository.somarPagoPix(inicio, fim);

        BigDecimal totalPagoDinheiro = pagamentoRepository.somarPagoDinheiro(inicio, fim);

        BigDecimal custoTotalMO = pagamentoRepository.somarCustoTotalMO(inicio, fim);

        log.info("Resumo calculado. PIX: {}, Dinheiro: {}, Custo total M.O.: {}", totalPagoPix,
                totalPagoDinheiro, custoTotalMO);

        PagamentoResumoResponse response = pagamentoMapper.toResumoResponse(
                totalPagoPix, totalPagoDinheiro, custoTotalMO, null);
        response.setInicio(inicio);
        response.setFim(fim);
        response.setSemanaAtualInicio(atual.inicio());
        LocalDate primeira = escalaFuncionarioRepository.menorDataEscala();
        LocalDate menorPagamento = pagamentoRepository.menorPeriodoInicio();
        if (menorPagamento != null && (primeira == null || menorPagamento.isBefore(primeira))) primeira = menorPagamento;
        response.setPrimeiraSemanaInicio(primeira == null
                ? atual.inicio() : PeriodoPagamentoResolver.semanaDe(primeira).inicio());
        response.setEscalasSemPagamento(pagamentoEscalaRepository
                .findEscalasSemPagamento(inicio, fim, hoje).size());
        PagamentoResumoResponse.OutrasSemanas outras = new PagamentoResumoResponse.OutrasSemanas();
        outras.setPendentesQuantidade(pagamentoRepository.countPendentesAntes(inicio, atual.fim()));
        outras.setPendentesValor(pagamentoRepository.somarPendentesAntes(inicio, atual.fim()));
        outras.setAGerarQuantidade(pagamentoEscalaRepository.countEscalasSemPagamentoDepois(fim, hoje));
        LocalDate antigaPendente = pagamentoRepository.menorPendenteAntes(inicio, atual.fim());
        LocalDate antigaEscala = pagamentoEscalaRepository.menorEscalaSemPagamento(hoje);
        LocalDate antiga = antigaPendente;
        if (antigaEscala != null && (antiga == null || antigaEscala.isBefore(antiga))) antiga = antigaEscala;
        if (antiga != null && antiga.isBefore(inicio)) outras.setSemanaMaisAntigaInicio(
                PeriodoPagamentoResolver.semanaDe(antiga).inicio());
        response.setOutrasSemanas(outras);
        return response;
    }

    @Transactional(readOnly = true)
    public List<PagamentoResponse> listarPendentes(String setor, LocalDate inicioSolicitado) {

        log.info("Listando pagamentos pendentes. Setor: {}",
                setor == null ? "TODOS" : setor);

        PeriodoPagamentoResolver.Semana semana = PeriodoPagamentoResolver.semanaDe(
                inicioSolicitado == null ? PeriodoPagamentoResolver.semanaAtual().inicio() : inicioSolicitado);
        List<Pagamento> pagamentos = pagamentoRepository.buscarDaSemana(
                semana.inicio(), semana.fim(), StatusPagamento.PENDENTE, setor);

        log.info("Pagamentos pendentes encontrados: {}", pagamentos.size());

        return pagamentoMapper.toResponseList(pagamentos);
    }


    @Transactional(readOnly = true)
    public List<PagamentoResponse> listarPagos(String setor, LocalDate inicioSolicitado) {

        log.info("Listando pagamentos realizados. Setor: {}",
                setor == null ? "TODOS" : setor);

        PeriodoPagamentoResolver.Semana semana = PeriodoPagamentoResolver.semanaDe(
                inicioSolicitado == null ? PeriodoPagamentoResolver.semanaAtual().inicio() : inicioSolicitado);
        List<Pagamento> pagamentos = pagamentoRepository.buscarDaSemana(
                semana.inicio(), semana.fim(), StatusPagamento.PAGO, setor);

        log.info("Pagamentos realizados encontrados: {}", pagamentos.size());

        return pagamentoMapper.toResponseList(pagamentos);
    }


    @Transactional(readOnly = true)
    public List<PagamentoResponse> listarTodos(String setor, LocalDate inicioSolicitado) {

        log.info("Listando todos os pagamentos. Setor: {}",
                setor == null ? "TODOS" : setor);

        PeriodoPagamentoResolver.Semana semana = PeriodoPagamentoResolver.semanaDe(
                inicioSolicitado == null ? PeriodoPagamentoResolver.semanaAtual().inicio() : inicioSolicitado);
        List<Pagamento> pagamentos = pagamentoRepository.buscarDaSemana(
                semana.inicio(), semana.fim(), null, setor);

        log.info("Total de pagamentos encontrados: {}", pagamentos.size());

        return pagamentoMapper.toResponseList(pagamentos);
    }

}
package sptech.school;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sptech.school.entity.Escala;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;
import sptech.school.entity.Pagamento;
import sptech.school.entity.PagamentoEscala;
import sptech.school.dto.response.HistoricoFuncionarioResponse;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.StatusPagamento;
import sptech.school.entity.enums.Turno;
import sptech.school.mapper.PagamentoMapper;
import sptech.school.repository.PagamentoEscalaRepository;
import sptech.school.repository.PagamentoRepository;
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.repository.SetorRepository;
import sptech.school.service.HistoricoService;
import sptech.school.service.PagamentoService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class PagamentoServiceTest {

    private PagamentoRepository pagamentoRepository;
    private PagamentoEscalaRepository pagamentoEscalaRepository;
    private PagamentoService service;

    @BeforeEach
    void setUp() {
        pagamentoRepository = mock(PagamentoRepository.class);
        pagamentoEscalaRepository = mock(PagamentoEscalaRepository.class);
        service = new PagamentoService(
                pagamentoRepository,
                pagamentoEscalaRepository,
                mock(PagamentoMapper.class));
    }

    @Test
    void calculaDiariasPorFuncionarioEQuantidadeDeDias() {
        Funcionario funcionarioA = funcionario(1L, "100.00", true);
        Funcionario funcionarioB = funcionario(2L, "125.50", false);
        List<EscalaFuncionario> participacoes = List.of(
                participacao(funcionarioA, "2026-01-03"),
                participacao(funcionarioA, "2026-01-04"),
                participacao(funcionarioB, "2026-01-03"));
        when(pagamentoEscalaRepository.findEscalasAindaNaoPagas(any())).thenReturn(participacoes);

        service.gerarPagamentos();

        ArgumentCaptor<sptech.school.entity.Pagamento> captor =
                ArgumentCaptor.forClass(sptech.school.entity.Pagamento.class);
        verify(pagamentoRepository, times(2)).save(captor.capture());
        Map<Long, BigDecimal> valores = captor.getAllValues().stream()
                .collect(java.util.stream.Collectors.toMap(
                        pagamento -> pagamento.getFuncionario().getId(),
                        sptech.school.entity.Pagamento::getValor));

        assertEquals(new BigDecimal("200.00"), valores.get(1L));
        assertEquals(new BigDecimal("125.50"), valores.get(2L));
        verify(pagamentoEscalaRepository, times(3)).save(any());
    }

    @Test
    void geraPagamentoUmaVezPorDiaMesmoComDoisTurnos() {
        Funcionario funcionario = funcionario(1L, "150.00", false);
        when(pagamentoEscalaRepository.findEscalasAindaNaoPagas(any())).thenReturn(List.of(
                participacao(funcionario, "2026-01-03", 10L, Turno.DIA),
                participacao(funcionario, "2026-01-03", 11L, Turno.NOITE)));

        service.gerarPagamentos();

        ArgumentCaptor<Pagamento> captor = ArgumentCaptor.forClass(Pagamento.class);
        verify(pagamentoRepository).save(captor.capture());
        assertEquals(new BigDecimal("150.00"), captor.getValue().getValor());
        verify(pagamentoEscalaRepository, times(2)).save(any());
    }

    @Test
    void historicoUsaValorPagoPersistidoMesmoAposAlteracaoDaDiariaEDoisTurnos() {
        Funcionario funcionario = funcionario(1L, "230.00", false);
        funcionario.setSetor(setor("Cozinha"));
        EscalaFuncionario dia = participacao(funcionario, "2026-01-03", 10L, Turno.DIA);
        EscalaFuncionario noite = participacao(funcionario, "2026-01-03", 11L, Turno.NOITE);
        Pagamento pagamento = pagamento(funcionario, "150.00", List.of(dia, noite));
        when(pagamentoRepository.buscarPagosPelasDatasTrabalhadas(any(), any()))
                .thenReturn(List.of(pagamento));
        EscalaFuncionarioRepository memberships = mock(EscalaFuncionarioRepository.class);
        when(memberships.buscarPorPeriodo(any(), any()))
                .thenReturn(List.of(dia, noite));
        HistoricoService historico = new HistoricoService(
                pagamentoRepository, memberships, mock(SetorRepository.class));

        HistoricoFuncionarioResponse resumo = historico.buscarFuncionarios(
                LocalDate.of(2026, 1, 3), LocalDate.of(2026, 1, 3)).get(0);

        assertEquals(1, resumo.getDiasTrabalhados());
        assertEquals(new BigDecimal("150.00"), resumo.getValorPago());
        assertEquals(new BigDecimal("150.00"), resumo.getPagamentos().get(0).getValor());
    }

    @Test
    void historicoRateiaValorPersistidoPorDiasEmConsultaParcial() {
        Funcionario funcionario = funcionario(1L, "150.00", false);
        funcionario.setSetor(setor("Cozinha"));
        EscalaFuncionario primeiroDia = participacao(funcionario, "2026-01-03", 10L, Turno.DIA);
        EscalaFuncionario segundoDia = participacao(funcionario, "2026-01-04", 11L, Turno.DIA);
        Pagamento pagamento = pagamento(funcionario, "200.00", List.of(primeiroDia, segundoDia));
        when(pagamentoRepository.buscarPagosPelasDatasTrabalhadas(any(), any()))
                .thenReturn(List.of(pagamento));
        EscalaFuncionarioRepository memberships = mock(EscalaFuncionarioRepository.class);
        when(memberships.buscarPorPeriodo(any(), any()))
                .thenReturn(List.of(primeiroDia));
        HistoricoService historico = new HistoricoService(
                pagamentoRepository, memberships, mock(SetorRepository.class));

        HistoricoFuncionarioResponse resumo = historico.buscarFuncionarios(
                LocalDate.of(2026, 1, 3), LocalDate.of(2026, 1, 3)).get(0);

        assertEquals(new BigDecimal("100.00"), resumo.getValorPago());
    }

    @Test
    void ajudaTransporteNaoAlteraValorQuandoRegraAtualCalculaSomenteDiarias() {
        Funcionario funcionario = funcionario(1L, "150.00", true);
        when(pagamentoEscalaRepository.findEscalasAindaNaoPagas(any()))
                .thenReturn(List.of(participacao(funcionario, "2026-01-03")));

        service.gerarPagamentos();

        ArgumentCaptor<sptech.school.entity.Pagamento> captor =
                ArgumentCaptor.forClass(sptech.school.entity.Pagamento.class);
        verify(pagamentoRepository).save(captor.capture());
        assertEquals(new BigDecimal("150.00"), captor.getValue().getValor());
    }

    @Test
    void naoGeraPagamentoQuandoTodasAsEscalasJaEstaoVinculadas() {
        when(pagamentoEscalaRepository.findEscalasAindaNaoPagas(any())).thenReturn(List.of());

        Map<String, Object> resultado = service.gerarPagamentos();

        assertEquals(0, resultado.get("quantidadeGerada"));
        verifyNoInteractions(pagamentoRepository);
    }

    @Test
    void pagamentoDeOutroFuncionarioNaMesmaDataNaoReduzDiarias() {
        Funcionario funcionarioPago = funcionario(1L, "100.00", false);
        Funcionario funcionarioPendente = funcionario(2L, "125.50", false);
        EscalaFuncionario participacaoPaga = participacao(funcionarioPago, "2026-01-03");
        when(pagamentoEscalaRepository.findEscalasAindaNaoPagas(any()))
                .thenReturn(List.of(participacao(funcionarioPendente, "2026-01-03")));
        when(pagamentoRepository.buscarPagosPelasDatasTrabalhadas(any(), any()))
                .thenReturn(List.of(pagamento(funcionarioPago, "100.00", List.of(participacaoPaga))));

        service.gerarPagamentos();

        ArgumentCaptor<Pagamento> captor = ArgumentCaptor.forClass(Pagamento.class);
        verify(pagamentoRepository).save(captor.capture());
        assertEquals(new BigDecimal("125.50"), captor.getValue().getValor());
    }

    @Test
    void agregaTotaisPorSetorIncluindoSetoresSemMovimento() {
        Setor cozinha = setor("Cozinha");
        Setor garcom = setor("Garçom");
        SetorRepository setores = mock(SetorRepository.class);
        when(setores.findAll()).thenReturn(List.of(cozinha, garcom));
        HistoricoService historico = spy(new HistoricoService(
                mock(PagamentoRepository.class),
                mock(EscalaFuncionarioRepository.class),
                setores));
        doReturn(List.of(
                historicoFuncionario(1L, "Cozinha", "100.00"),
                historicoFuncionario(2L, "Garçom", "80.00")))
                .when(historico).buscarFuncionarios(any(), any());

        var totais = historico.buscarCustosPorSetor(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 7));

        assertEquals(List.of("Cozinha", "Garçom"),
                totais.stream().map(item -> item.getSetor()).toList());
        assertEquals(new BigDecimal("100.00"), totais.get(0).getCustoTotal());
        assertEquals(new BigDecimal("80.00"), totais.get(1).getCustoTotal());
    }

    private Funcionario funcionario(Long id, String diaria, boolean ajudaTransporte) {
        Funcionario funcionario = new Funcionario();
        funcionario.setId(id);
        funcionario.setNome("Funcionário " + id);
        funcionario.setValorDiaria(new BigDecimal(diaria));
        funcionario.setAjudaTransporte(ajudaTransporte);
        return funcionario;
    }

    private EscalaFuncionario participacao(Funcionario funcionario, String data) {
        return participacao(funcionario, data, Long.valueOf(data.substring(data.length() - 2)), Turno.DIA);
    }

    private EscalaFuncionario participacao(Funcionario funcionario, String data, Long id, Turno turno) {
        Escala escala = new Escala();
        escala.setId(id);
        escala.setDataEscala(LocalDate.parse(data));
        escala.setTurno(turno);

        EscalaFuncionario participacao = new EscalaFuncionario();
        participacao.setId(id);
        participacao.setFuncionario(funcionario);
        participacao.setEscala(escala);
        return participacao;
    }

    private Pagamento pagamento(Funcionario funcionario, String valor, List<EscalaFuncionario> participacoes) {
        Pagamento pagamento = new Pagamento();
        pagamento.setFuncionario(funcionario);
        pagamento.setValor(new BigDecimal(valor));
        pagamento.setStatus(StatusPagamento.PAGO);
        pagamento.setFormaPagamento(FormaPagamento.PIX);
        pagamento.setPeriodoInicio(LocalDate.of(2026, 1, 3));
        pagamento.setPeriodoFim(LocalDate.of(2026, 1, 4));
        pagamento.setDataPagamento(LocalDate.of(2026, 1, 5));
        List<PagamentoEscala> links = participacoes.stream().map(participacao -> {
            PagamentoEscala link = new PagamentoEscala();
            link.setPagamento(pagamento);
            link.setEscalaFuncionario(participacao);
            return link;
        }).toList();
        pagamento.setEscalas(links);
        return pagamento;
    }

    private Setor setor(String nome) {
        Setor setor = new Setor();
        setor.setNome(nome);
        return setor;
    }

    private HistoricoFuncionarioResponse historicoFuncionario(Long id, String setor, String valor) {
        return new HistoricoFuncionarioResponse(
                id, "Funcionário " + id, setor, 1, new BigDecimal(valor),
                List.of(), List.of(), new BigDecimal(valor),
                new BigDecimal(valor), BigDecimal.ZERO, null, "PENDENTE");
    }
}

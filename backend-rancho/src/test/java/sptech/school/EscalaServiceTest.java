package sptech.school;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.mockito.ArgumentCaptor;
import sptech.school.dto.request.EscalaRequest;
import sptech.school.dto.response.EscalaFuncionarioResponse;
import sptech.school.dto.response.EscalaResponse;
import sptech.school.entity.Escala;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.entity.enums.Turno;
import sptech.school.mapper.EscalaMapper;
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.repository.EscalaRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.PagamentoEscalaRepository;
import sptech.school.service.EscalaService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class EscalaServiceTest {

    private EscalaRepository escalaRepository;
    private EscalaFuncionarioRepository escalaFuncionarioRepository;
    private PagamentoEscalaRepository pagamentoEscalaRepository;
    private FuncionarioRepository funcionarioRepository;
    private EscalaMapper escalaMapper;
    private EscalaService service;

    @BeforeEach
    void setUp() {
        escalaRepository = mock(EscalaRepository.class);
        escalaFuncionarioRepository = mock(EscalaFuncionarioRepository.class);
        pagamentoEscalaRepository = mock(PagamentoEscalaRepository.class);
        funcionarioRepository = mock(FuncionarioRepository.class);
        escalaMapper = mock(EscalaMapper.class);
        service = new EscalaService(escalaRepository, escalaFuncionarioRepository,
                pagamentoEscalaRepository, funcionarioRepository, escalaMapper);
        when(escalaMapper.toFuncionarioResponse(any())).thenReturn(new EscalaFuncionarioResponse());
        when(escalaMapper.toResponse(any(), anyList())).thenReturn(new EscalaResponse());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-03-14", "2026-03-15", "2026-03-16"})
    void editarReconciliaFuncionariosIgualmenteEmSabadoDomingoEDiaUtil(String data) {
        LocalDate dataEscala = LocalDate.parse(data);
        Escala escala = escala(10L, dataEscala);
        Funcionario removido = funcionario(1L);
        Funcionario novoA = funcionario(2L);
        Funcionario novoB = funcionario(3L);
        EscalaFuncionario vinculoAtual = vinculo(100L, escala, removido);
        configurarEdicao(escala, List.of(vinculoAtual));
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(novoA));
        when(funcionarioRepository.findById(3L)).thenReturn(Optional.of(novoB));

        EscalaRequest request = request(dataEscala.plusDays(1), List.of(2L, 3L));

        service.editar(10L, request);

        verify(escalaFuncionarioRepository).delete(vinculoAtual);
        ArgumentCaptor<EscalaFuncionario> captor = ArgumentCaptor.forClass(EscalaFuncionario.class);
        verify(escalaFuncionarioRepository, times(2)).save(captor.capture());
        assertEquals(List.of(2L, 3L), captor.getAllValues().stream()
                .map(item -> item.getFuncionario().getId()).sorted().toList());
        assertEquals(dataEscala.plusDays(1), escala.getDataEscala());
    }

    @Test
    void editarSemListaDeFuncionariosPreservaVinculosExistentes() {
        Escala escala = escala(10L, LocalDate.of(2026, 3, 16));
        EscalaFuncionario vinculoAtual = vinculo(100L, escala, funcionario(1L));
        configurarEdicao(escala, List.of(vinculoAtual));
        when(funcionarioRepository.findById(1L))
                .thenReturn(Optional.of(vinculoAtual.getFuncionario()));
        EscalaRequest request = new EscalaRequest();
        request.setDataEscala(LocalDate.of(2026, 3, 17));
        request.setTurno(Turno.NOITE);

        service.editar(10L, request);

        verify(escalaFuncionarioRepository, never()).delete(any());
        verify(escalaFuncionarioRepository, never()).save(any());
        verify(funcionarioRepository).findById(1L);
        verifyNoMoreInteractions(funcionarioRepository);
        assertEquals(LocalDate.of(2026, 3, 17), escala.getDataEscala());
        assertEquals(Turno.NOITE, escala.getTurno());
    }

    @Test
    void editarDeduplicaIdsRepetidosAntesDeCriarVinculos() {
        Escala escala = escala(10L, LocalDate.of(2026, 3, 16));
        configurarEdicao(escala, List.of());
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(funcionario(2L)));

        service.editar(10L, request(escala.getDataEscala(), List.of(2L, 2L)));

        verify(escalaFuncionarioRepository, times(1)).save(any(EscalaFuncionario.class));
    }

    @Test
    void editarRejeitaAdicionarFuncionarioInativo() {
        Escala escala = escala(10L, LocalDate.of(2026, 3, 16));
        configurarEdicao(escala, List.of());
        Funcionario inativo = funcionario(2L);
        inativo.setStatus(StatusFuncionario.INATIVO);
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(inativo));

        assertThrows(RuntimeException.class,
                () -> service.editar(10L, request(escala.getDataEscala(), List.of(2L))));

        verify(escalaFuncionarioRepository, never()).save(any());
    }

    @Test
    void criarRejeitaAdicionarFuncionarioInativo() {
        EscalaRequest request = request(LocalDate.of(2026, 3, 16), List.of(2L));
        Funcionario inativo = funcionario(2L);
        inativo.setStatus(StatusFuncionario.INATIVO);
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(inativo));

        assertThrows(RuntimeException.class, () -> service.criar(request));

        verify(escalaFuncionarioRepository, never()).save(any());
    }

    @Test
    void editarPreservaVinculoHistoricoMesmoSeFuncionarioInativo() {
        Escala escala = escala(10L, LocalDate.of(2026, 3, 16));
        Funcionario inativo = funcionario(1L);
        inativo.setStatus(StatusFuncionario.INATIVO);
        EscalaFuncionario vinculoAtual = vinculo(100L, escala, inativo);
        configurarEdicao(escala, List.of(vinculoAtual));
        when(funcionarioRepository.findById(1L)).thenReturn(Optional.of(inativo));

        service.editar(10L, request(escala.getDataEscala(), List.of(1L)));

        verify(escalaFuncionarioRepository, never()).delete(any());
        verify(escalaFuncionarioRepository, never()).save(any());
    }

    @Test
    void editarCarregaEscalaComBloqueioDeEscrita() throws Exception {
        Lock lock = EscalaRepository.class.getMethod("findByIdForUpdate", Long.class)
                .getAnnotation(Lock.class);

        assertEquals(LockModeType.PESSIMISTIC_WRITE, lock.value());
    }

    private void configurarEdicao(Escala escala, List<EscalaFuncionario> atuais) {
        when(escalaRepository.findByIdForUpdate(escala.getId())).thenReturn(Optional.of(escala));
        when(escalaRepository.existsByDataEscalaAndTurnoAndIdNot(
                any(LocalDate.class), any(Turno.class), eq(escala.getId()))).thenReturn(false);
        when(escalaFuncionarioRepository.findByEscalaId(escala.getId())).thenReturn(atuais);
    }

    private EscalaRequest request(LocalDate data, List<Long> funcionariosIds) {
        EscalaRequest request = new EscalaRequest();
        request.setDataEscala(data);
        request.setTurno(Turno.DIA);
        request.setFuncionariosIds(funcionariosIds);
        return request;
    }

    private Escala escala(Long id, LocalDate data) {
        Escala escala = new Escala();
        escala.setId(id);
        escala.setDataEscala(data);
        escala.setTurno(Turno.DIA);
        return escala;
    }

    private Funcionario funcionario(Long id) {
        Funcionario funcionario = new Funcionario();
        funcionario.setId(id);
        funcionario.setNome("Audit employee " + id);
        funcionario.setStatus(StatusFuncionario.ATIVO);
        return funcionario;
    }

    private EscalaFuncionario vinculo(Long id, Escala escala, Funcionario funcionario) {
        EscalaFuncionario vinculo = new EscalaFuncionario();
        vinculo.setId(id);
        vinculo.setEscala(escala);
        vinculo.setFuncionario(funcionario);
        return vinculo;
    }
}

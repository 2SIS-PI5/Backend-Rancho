package sptech.school;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sptech.school.dto.request.FuncionarioRequest;
import sptech.school.entity.EnderecoFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.repository.EnderecoFuncionarioRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.SetorRepository;
import sptech.school.service.FuncionarioService;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class FuncionarioServiceTest {

    private FuncionarioRepository funcionarios;
    private SetorRepository setores;
    private EnderecoFuncionarioRepository enderecos;
    private FuncionarioService service;

    @BeforeEach
    void setUp() {
        funcionarios = mock(FuncionarioRepository.class);
        setores = mock(SetorRepository.class);
        enderecos = mock(EnderecoFuncionarioRepository.class);
        service = new FuncionarioService(funcionarios, setores, enderecos, mock(AvaliacaoRepository.class));
    }

    @Test
    void rejeitaEmailDuplicadoComCaixaOuEspacosDiferentesAoCriar() {
        FuncionarioRequest request = request("  Employee@Example.com ");
        when(funcionarios.existsEmailNormalizado("employee@example.com", null)).thenReturn(true);

        assertThrows(RuntimeException.class, () -> service.criar(request));

        verify(funcionarios, never()).save(any());
    }

    @Test
    void permiteManterEmailDoProprioFuncionarioAoEditar() {
        Funcionario existente = funcionario(7L, "employee@example.com");
        Setor setor = setor();
        EnderecoFuncionario endereco = new EnderecoFuncionario();
        endereco.setFuncionario(existente);
        when(funcionarios.findById(7L)).thenReturn(Optional.of(existente));
        when(funcionarios.existsEmailNormalizado("employee@example.com", 7L)).thenReturn(false);
        when(setores.findById(1L)).thenReturn(Optional.of(setor));
        when(enderecos.findByFuncionarioId(7L)).thenReturn(Optional.of(endereco));
        when(funcionarios.save(any(Funcionario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.editar(7L, request(" Employee@Example.com "));

        ArgumentCaptor<Funcionario> captor = ArgumentCaptor.forClass(Funcionario.class);
        verify(funcionarios).save(captor.capture());
        assertEquals("employee@example.com", captor.getValue().getEmail());
    }

    @Test
    void rejeitaEmailNormalizadoDeOutroFuncionarioAoEditar() {
        when(funcionarios.findById(7L)).thenReturn(Optional.of(funcionario(7L, "old@example.com")));
        when(funcionarios.existsEmailNormalizado("duplicate@example.com", 7L)).thenReturn(true);

        assertThrows(RuntimeException.class,
                () -> service.editar(7L, request(" Duplicate@Example.com ")));

        verify(funcionarios, never()).save(any());
    }

    private FuncionarioRequest request(String email) {
        FuncionarioRequest request = new FuncionarioRequest();
        request.setNome("Employee test");
        request.setTelefone("(11) 99999-9999");
        request.setEmail(email);
        request.setCep("12345-678");
        request.setChavePix("employee@example.com");
        request.setSetorId(1L);
        request.setValorDiaria(new BigDecimal("120.00"));
        request.setAjudaTransporte(false);
        return request;
    }

    private Funcionario funcionario(Long id, String email) {
        Funcionario funcionario = new Funcionario();
        funcionario.setId(id);
        funcionario.setNome("Employee test");
        funcionario.setEmail(email);
        funcionario.setStatus(StatusFuncionario.ATIVO);
        funcionario.setSetor(setor());
        funcionario.setValorDiaria(new BigDecimal("120.00"));
        funcionario.setAjudaTransporte(false);
        return funcionario;
    }

    private Setor setor() {
        Setor setor = new Setor();
        setor.setId(1L);
        setor.setNome("Cozinha");
        return setor;
    }
}

package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sptech.school.dto.request.FuncionarioRequest;
import sptech.school.dto.response.FuncionarioResponse;
import sptech.school.dto.response.SetorResponse;
import sptech.school.entity.EnderecoFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.mapper.EnderecoFuncionarioMapper;
import sptech.school.mapper.FuncionarioMapper;
import sptech.school.mapper.SetorMapper;
import sptech.school.repository.EnderecoFuncionarioRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.SetorRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FuncionarioService {

    private final FuncionarioRepository funcionarioRepository;
    private final SetorRepository setorRepository;
    private final EnderecoFuncionarioRepository enderecoRepository;

    @Transactional
    public FuncionarioResponse criar(FuncionarioRequest request) {
        log.info("Iniciando cadastro de funcionário: {}", request.getNome());

        Setor setor = setorRepository.findById(request.getSetorId())
                .orElseThrow(() -> new RuntimeException("Setor não encontrado"));

        Funcionario funcionario = FuncionarioMapper.toEntity(request, setor);
        funcionario.setCriadoEm(LocalDateTime.now());
        funcionario.setStatus(StatusFuncionario.ATIVO);

        Funcionario salvo = funcionarioRepository.save(funcionario);

        EnderecoFuncionario endereco =
                EnderecoFuncionarioMapper.toEntity(request.getCep(), salvo);

        EnderecoFuncionario enderecoSalvo = enderecoRepository.save(endereco);

        log.info("Funcionário cadastrado com sucesso. Nome: {}", salvo.getNome());

        return FuncionarioMapper.toResponse(salvo, enderecoSalvo);
    }

    @Transactional
    public FuncionarioResponse editar(Long id, FuncionarioRequest request) {
        log.info("Iniciando edição do funcionário. ID: {}", id);

        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado"));

        Setor novoSetor = setorRepository.findById(request.getSetorId())
                .orElseThrow(() -> new RuntimeException("Setor não encontrado"));

        EnderecoFuncionario endereco = enderecoRepository
                .findByFuncionarioId(funcionario.getId())
                .orElseThrow(() -> new RuntimeException("Endereço não encontrado"));

        endereco.setCep(request.getCep());
        enderecoRepository.save(endereco);

        funcionario.setNome(request.getNome());
        funcionario.setTelefone(request.getTelefone());
        funcionario.setChavePix(request.getChavePix());
        funcionario.setSetor(novoSetor);
        funcionario.setValorDiaria(request.getValorDiaria());
        funcionario.setAjudaTransporte(request.getAjudaTransporte());

        Funcionario salvo = funcionarioRepository.save(funcionario);

        log.info("Funcionário atualizado com sucesso. ID: {}", salvo.getId());

        return FuncionarioMapper.toResponse(salvo, endereco);
    }

    @Transactional
    public void desativarFuncionario(Long id) {
        log.info("Iniciando desativação do funcionário. ID: {}", id);

        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado"));

        funcionario.setStatus(StatusFuncionario.INATIVO);

        funcionarioRepository.save(funcionario);

        log.info("Funcionário desativado com sucesso. ID: {}", id);
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponse> listar() {
        log.info("Buscando todos os funcionários");

        List<Funcionario> funcionarios = funcionarioRepository.findAll();
        log.info("Quantidade de funcionários encontrados: {}", funcionarios.size());
        List<Funcionario> funcionarios =
                funcionarioRepository.findAllByOrderByCriadoEmDesc();

        List<FuncionarioResponse> respostas = funcionarios.stream()
                .map(funcionario -> {
                    EnderecoFuncionario endereco = enderecoRepository
                            .findByFuncionarioId(funcionario.getId())
                            .orElse(null);

        return funcionarios.stream()
                .map(funcionario -> FuncionarioMapper.toResponse(funcionario,
                        enderecoRepository.findByFuncionarioId(funcionario.getId()).orElse(null)))
                    return FuncionarioMapper.toResponse(funcionario, endereco);
                })
                .toList();

        log.info("Quantidade de funcionários encontrados: {}", respostas.size());

        return respostas;
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponse> listarPorSetor(Long setorId) {
        log.info("Buscando funcionários do setor. ID: {}", setorId);

        List<Funcionario> funcionarios =
                funcionarioRepository.findBySetorId(setorId);
        log.info("Funcionários encontrados no setor {}: {}", setorId, funcionarios.size());

        List<FuncionarioResponse> respostas = funcionarios.stream()
                .map(funcionario -> {
                    EnderecoFuncionario endereco = enderecoRepository
                            .findByFuncionarioId(funcionario.getId())
                            .orElse(null);

        return funcionarios.stream()
                .map(funcionario -> FuncionarioMapper.toResponse(funcionario,
                        enderecoRepository.findByFuncionarioId(funcionario.getId()).orElse(null)))
                    return FuncionarioMapper.toResponse(funcionario, endereco);
                })
                .toList();

        log.info("Funcionários encontrados no setor {}: {}", setorId, respostas.size());

        return respostas;
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponse> buscarPorNome(String nome) {
        log.info("Buscando funcionários pelo nome: {}", nome);

        List<Funcionario> funcionarios =
                funcionarioRepository.findByNomeContainingIgnoreCase(nome);
        log.info("Funcionários encontrados para '{}': {}", nome, funcionarios.size());

        List<FuncionarioResponse> respostas = funcionarios.stream()
                .map(funcionario -> {
                    EnderecoFuncionario endereco = enderecoRepository
                            .findByFuncionarioId(funcionario.getId())
                            .orElse(null);

                    return FuncionarioMapper.toResponse(funcionario, endereco);
                })
        return funcionarios.stream()
                .map(funcionario -> FuncionarioMapper.toResponse(funcionario,
                        enderecoRepository.findByFuncionarioId(funcionario.getId()).orElse(null)))
                .toList();

        log.info("Funcionários encontrados para '{}': {}", nome, respostas.size());

        return respostas;
    }

    @Transactional(readOnly = true)
    public List<SetorResponse> buscarSetores() {
        log.info("Buscando todos os setores do restaurante");

        List<Setor> setores = setorRepository.findAll();

        log.info("Setores encontrados: {}", setores.size());

        return setores.stream()
                .map(SetorMapper::toResponse)
                .toList();
    }
}
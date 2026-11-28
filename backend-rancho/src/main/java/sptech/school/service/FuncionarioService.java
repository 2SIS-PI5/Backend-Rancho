
package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;

import sptech.school.dto.request.FuncionarioRequest;
import sptech.school.dto.response.FuncionarioResponse;
import sptech.school.dto.response.SetorResponse;
import sptech.school.dto.projection.MediaAvaliacaoProjection;

import sptech.school.entity.EnderecoFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;
import sptech.school.entity.enums.StatusFuncionario;

import sptech.school.mapper.EnderecoFuncionarioMapper;
import sptech.school.mapper.FuncionarioMapper;
import sptech.school.mapper.SetorMapper;

import sptech.school.repository.AvaliacaoRepository;
import sptech.school.repository.EnderecoFuncionarioRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.SetorRepository;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FuncionarioService {

    private final FuncionarioRepository funcionarioRepository;
    private final SetorRepository setorRepository;
    private final EnderecoFuncionarioRepository enderecoRepository;
    private final AvaliacaoRepository avaliacaoRepository;

    @Transactional
    public FuncionarioResponse criar(FuncionarioRequest request) {
        String email = normalizarEmail(request.getEmail());
        if (funcionarioRepository.existsEmailNormalizado(email, null)) {
            throw new RuntimeException("E-mail já cadastrado.");
        }
        Setor setor = setorRepository.findById(request.getSetorId())
                .orElseThrow(() -> new RuntimeException("Setor não encontrado"));

        Funcionario funcionario = FuncionarioMapper.toEntity(request, setor);
        funcionario.setEmail(email);
        funcionario.setCriadoEm(LocalDateTime.now());
        funcionario.setStatus(StatusFuncionario.ATIVO);

        Funcionario salvo = funcionarioRepository.save(funcionario);

        EnderecoFuncionario endereco = EnderecoFuncionarioMapper.toEntity(request.getCep(), salvo);
        EnderecoFuncionario enderecoSalvo = enderecoRepository.save(endereco);

        return FuncionarioMapper.toResponse(salvo, enderecoSalvo, 0.0, 0L);
    }

    @Transactional
    public FuncionarioResponse editar(Long id, FuncionarioRequest request) {
        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado"));

        String email = normalizarEmail(request.getEmail());
        if (funcionarioRepository.existsEmailNormalizado(email, id)) {
            throw new RuntimeException("E-mail já cadastrado.");
        }

        Setor novoSetor = setorRepository.findById(request.getSetorId())
                .orElseThrow(() -> new RuntimeException("Setor não encontrado"));

        EnderecoFuncionario endereco = enderecoRepository.findByFuncionarioId(funcionario.getId())
                .orElseThrow(() -> new RuntimeException("Endereço não encontrado"));

        endereco.setCep(request.getCep());
        enderecoRepository.save(endereco);

        funcionario.setNome(request.getNome());
        funcionario.setTelefone(request.getTelefone());
        funcionario.setEmail(email);
        funcionario.setChavePix(request.getChavePix());
        funcionario.setSetor(novoSetor);
        funcionario.setValorDiaria(request.getValorDiaria());
        funcionario.setAjudaTransporte(request.getAjudaTransporte());

        Funcionario salvo = funcionarioRepository.save(funcionario);

        return FuncionarioMapper.toResponse(salvo, endereco, 0.0, 0L);
    }

    @Transactional
    public void desativarFuncionario(Long id) {
        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado"));

        funcionario.setStatus(StatusFuncionario.INATIVO);
        funcionarioRepository.save(funcionario);
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponse> listar() {
        Map<Long, MediaAvaliacaoProjection> avaliacoes = buscarMapaDeAvaliacoes();

        return funcionarioRepository.findAllByOrderByCriadoEmDesc().stream()
                .map(funcionario -> {
                    MediaAvaliacaoProjection avaliacao = avaliacoes.get(funcionario.getId());

                    return FuncionarioMapper.toResponse(
                            funcionario,
                            enderecoRepository.findByFuncionarioId(funcionario.getId()).orElse(null),
                            avaliacao != null ? avaliacao.getMedia() : 0.0,
                            avaliacao != null ? avaliacao.getQuantidade() : 0L
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponse> listarPorSetor(Long setorId) {
        Map<Long, MediaAvaliacaoProjection> avaliacoes = buscarMapaDeAvaliacoes();

        return funcionarioRepository.findBySetorId(setorId).stream()
                .map(funcionario -> {
                    MediaAvaliacaoProjection avaliacao = avaliacoes.get(funcionario.getId());

                    return FuncionarioMapper.toResponse(
                            funcionario,
                            enderecoRepository.findByFuncionarioId(funcionario.getId()).orElse(null),
                            avaliacao != null ? avaliacao.getMedia() : 0.0,
                            avaliacao != null ? avaliacao.getQuantidade() : 0L
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponse> buscarPorNome(String nome) {
        Map<Long, MediaAvaliacaoProjection> avaliacoes = buscarMapaDeAvaliacoes();

        return funcionarioRepository.findByNomeContainingIgnoreCase(nome).stream()
                .map(funcionario -> {
                    MediaAvaliacaoProjection avaliacao = avaliacoes.get(funcionario.getId());

                    return FuncionarioMapper.toResponse(
                            funcionario,
                            enderecoRepository.findByFuncionarioId(funcionario.getId()).orElse(null),
                            avaliacao != null ? avaliacao.getMedia() : 0.0,
                            avaliacao != null ? avaliacao.getQuantidade() : 0L
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SetorResponse> buscarSetores() {
        return setorRepository.findAll(Sort.by(Sort.Direction.ASC, "nome")).stream()
                .map(SetorMapper::toResponse)
                .toList();
    }

    private Map<Long, MediaAvaliacaoProjection> buscarMapaDeAvaliacoes() {
        return avaliacaoRepository.buscarMediasPorFuncionario()
                .stream()
                .collect(Collectors.toMap(
                        MediaAvaliacaoProjection::getFuncionarioId,
                        avaliacao -> avaliacao
                ));
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sptech.school.dto.request.AvaliacaoRequest;
import sptech.school.dto.response.AvaliacaoFuncionarioResponse;
import sptech.school.dto.response.AvaliacaoResponse;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.mapper.AvaliacaoMapper;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.repository.FuncionarioRepository;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final FuncionarioRepository funcionarioRepository;

    public AvaliacaoResponse avaliar(Long id, AvaliacaoRequest request) {
        log.info("Iniciando avaliação do funcionário ID: {}", id);

        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado"));
        if (funcionario.getStatus() != StatusFuncionario.ATIVO) {
            throw new RuntimeException("Não é possível avaliar funcionário inativo.");
        }

        log.info("Funcionário encontrado: {} - ID: {}", funcionario.getNome(), funcionario.getId());

        Avaliacao avaliacao = AvaliacaoMapper.toEntity(request, funcionario);

        Avaliacao salvo = avaliacaoRepository.save(avaliacao);

        log.info("Avaliação salva com sucesso. Avaliação ID: {}, Funcionário ID: {}", salvo.getId(),
                funcionario.getId());

        return AvaliacaoMapper.toResponse(salvo);
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoFuncionarioResponse> listar(String nome) {

        log.info("Iniciando listagem de funcionários para avaliações");

        List<Funcionario> funcionarios;

        if (nome == null || nome.isBlank()) {
                funcionarios = funcionarioRepository.findAll().stream()
                    .filter(funcionario -> funcionario.getStatus() == StatusFuncionario.ATIVO)
                    .toList();
        } else {
                funcionarios = funcionarioRepository.findByNomeContainingIgnoreCase(nome).stream()
                    .filter(funcionario -> funcionario.getStatus() == StatusFuncionario.ATIVO)
                    .toList();
        }

        log.info("Quantidade de funcionários encontrados: {}", funcionarios.size());
        Map<Long, AvaliacaoRepository.ResumoAvaliacao> resumoAvaliacoes = avaliacaoRepository.buscarResumoPorFuncionario().stream()
            .collect(Collectors.toMap(AvaliacaoRepository.ResumoAvaliacao::getFuncionarioId, Function.identity()));

        return funcionarios.stream().map(funcionario -> {
            AvaliacaoRepository.ResumoAvaliacao resumo = resumoAvaliacoes.get(funcionario.getId());
            log.info("Funcionário: {} - ID: {} - Quantidade de avaliações: {}", funcionario.getNome(),
                funcionario.getId(), resumo == null ? 0 : resumo.getQuantidade());

            return AvaliacaoMapper.toFuncionarioResponse(funcionario,
                resumo == null ? null : resumo.getMedia(),
                resumo == null ? 0L : resumo.getQuantidade());
        }).toList();
    }
}

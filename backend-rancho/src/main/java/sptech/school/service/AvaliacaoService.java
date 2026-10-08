package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sptech.school.dto.request.AvaliacaoRequest;
import sptech.school.dto.response.AvaliacaoFuncionarioResponse;
import sptech.school.dto.response.AvaliacaoResponse;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;
import sptech.school.mapper.AvaliacaoMapper;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.repository.FuncionarioRepository;

import java.util.List;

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

        log.info("Funcionário encontrado: {} - ID: {}", funcionario.getNome(), funcionario.getId());

        Avaliacao avaliacao = AvaliacaoMapper.toEntity(request, funcionario);

        Avaliacao salvo = avaliacaoRepository.save(avaliacao);

        log.info("Avaliação salva com sucesso. Avaliação ID: {}, Funcionário ID: {}", salvo.getId(),
                funcionario.getId());

        return AvaliacaoMapper.toResponse(salvo);
    }

    public List<AvaliacaoFuncionarioResponse> listar(String nome) {

        log.info("Iniciando listagem de funcionários para avaliações");

        List<Funcionario> funcionarios;

        if (nome == null || nome.isBlank()) {
            funcionarios = funcionarioRepository.findAll();
        } else {
            funcionarios = funcionarioRepository.findByNomeContainingIgnoreCase(nome);
        }

        log.info("Quantidade de funcionários encontrados: {}", funcionarios.size());

        return funcionarios.stream().map(funcionario -> {
            List<Avaliacao> avaliacoes = avaliacaoRepository.findByFuncionario(funcionario);

            log.info("Funcionário: {} - ID: {} - Quantidade de avaliações: {}", funcionario.getNome(),
                    funcionario.getId(), avaliacoes.size());

            return AvaliacaoMapper.toFuncionarioResponse(funcionario, avaliacoes);
        }).toList();
    }
}

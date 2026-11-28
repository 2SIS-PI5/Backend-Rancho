package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sptech.school.dto.request.AvaliacaoRequest;
import sptech.school.dto.response.AvaliacaoFuncionarioResponse;
import sptech.school.dto.response.AvaliacaoDetalheResponse;
import sptech.school.dto.response.AvaliacoesDetalheResponse;
import sptech.school.dto.response.ResumoAvaliacoesResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import sptech.school.dto.response.AvaliacaoResponse;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Usuario;
import sptech.school.entity.enums.StatusFuncionario;
import sptech.school.mapper.AvaliacaoMapper;
import sptech.school.repository.AvaliacaoRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.UsuarioRepository;
import sptech.school.security.AuthenticatedUser;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.LinkedHashMap;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Slf4j
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final AvaliacaoEmailService avaliacaoEmailService;

    @Transactional
    public AvaliacaoResponse avaliar(Long id, AvaliacaoRequest request) {
        log.info("Iniciando avaliação do funcionário ID: {}", id);

        Funcionario funcionario = funcionarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado"));
        if (funcionario.getStatus() != StatusFuncionario.ATIVO) {
            throw new RuntimeException("Não é possível avaliar funcionário inativo.");
        }

        log.info("Funcionário encontrado: {} - ID: {}", funcionario.getNome(), funcionario.getId());

        Avaliacao avaliacao = AvaliacaoMapper.toEntity(request, funcionario);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) {
            throw new AuthenticationCredentialsNotFoundException("Usuário autenticado não encontrado.");
        }
        Usuario avaliador = usuarioRepository.findById(principal.getId())
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException(
                        "Usuário autenticado não encontrado."));
        avaliacao.setAvaliador(avaliador);
        avaliacao.setAvaliadorNome(avaliador.getNome());

        Avaliacao salvo = avaliacaoRepository.save(avaliacao);

        log.info("Avaliação salva com sucesso. Avaliação ID: {}, Funcionário ID: {}", salvo.getId(),
                funcionario.getId());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    avaliacaoEmailService.enviarAvaliacao(salvo.getId());
                } catch (RuntimeException exception) {
                    log.error("Falha ao processar e-mail da avaliação ID {} após confirmação. tipoErro={}",
                            salvo.getId(), exception.getClass().getSimpleName());
                }
            }
        });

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

    @Transactional(readOnly = true)
    public AvaliacoesDetalheResponse listarDetalhes(Long funcionarioId, Integer nota, boolean comComentarios) {
        if (nota != null && (nota < 1 || nota > 5)) {
            throw new IllegalArgumentException("A nota deve estar entre 1 e 5.");
        }
        funcionarioRepository.findById(funcionarioId)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado"));
        List<AvaliacaoRepository.NotaResumo> grupos = avaliacaoRepository.buscarResumoPorNota(funcionarioId);
        Map<Integer, Long> porNota = new LinkedHashMap<>();
        for (int i = 1; i <= 5; i++) porNota.put(i, 0L);
        double soma = 0;
        for (AvaliacaoRepository.NotaResumo grupo : grupos) {
            porNota.put(grupo.getNota(), grupo.getQuantidade());
            soma += grupo.getNota() * grupo.getQuantidade();
        }
        long total = porNota.values().stream().mapToLong(Long::longValue).sum();
        ResumoAvaliacoesResponse resumo = new ResumoAvaliacoesResponse();
        resumo.setMedia(total == 0 ? null : java.math.BigDecimal.valueOf(soma / total)
                .setScale(1, RoundingMode.HALF_UP).doubleValue());
        resumo.setTotal(total);
        resumo.setPorNota(porNota);
        resumo.setComComentarios(avaliacaoRepository.countComComentarios(funcionarioId));
        AvaliacoesDetalheResponse response = new AvaliacoesDetalheResponse();
        response.setResumo(resumo);
        response.setAvaliacoes(avaliacaoRepository.buscarFiltradas(funcionarioId, nota, comComentarios,
                PageRequest.of(0, 100)).stream().map(AvaliacaoMapper::toDetalheResponse).toList());
        return response;
    }
}

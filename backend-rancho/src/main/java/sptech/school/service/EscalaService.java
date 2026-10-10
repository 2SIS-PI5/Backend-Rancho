package sptech.school.service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sptech.school.dto.request.EscalaRequest;
import sptech.school.dto.response.EscalaFuncionarioResponse;
import sptech.school.dto.response.EscalaResponse;
import sptech.school.entity.Escala;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.mapper.EscalaMapper;
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.repository.EscalaRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.PagamentoEscalaRepository;
import java.util.List;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class EscalaService {

    private final EscalaRepository escalaRepository;
    private final EscalaFuncionarioRepository escalaFuncionarioRepository;
        private final PagamentoEscalaRepository pagamentoEscalaRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final EscalaMapper escalaMapper;

    @Transactional
    public EscalaResponse criar(EscalaRequest request) {
        log.info("Iniciando criação da escala. data={}, turno={}, funcionariosIds={}", request.getDataEscala(),
                request.getTurno(), request.getFuncionariosIds());

        validarFuncionarios(request);
        escalaRepository.findByDataEscalaAndTurno(request.getDataEscala(), request.getTurno())
                .ifPresent(escalaExistente -> {throw new RuntimeException(
                            "Já existe uma escala para essa data e turno.");});

        Escala escala = escalaMapper.toEntity(request);

        escala = escalaRepository.save(escala);

        for (Long funcionarioId : request.getFuncionariosIds()) {
            Funcionario funcionario = funcionarioRepository.findById(funcionarioId)
                    .orElseThrow(() -> new RuntimeException("Funcionário não encontrado: " + funcionarioId));
                        if (funcionario.getStatus() != sptech.school.entity.enums.StatusFuncionario.ATIVO) {
                                throw new RuntimeException("Não é permitido incluir funcionário inativo na escala.");
                        }

            EscalaFuncionario escalaFuncionario = new EscalaFuncionario();

            escalaFuncionario.setEscala(escala);
            escalaFuncionario.setFuncionario(funcionario);

            escalaFuncionarioRepository.save(escalaFuncionario);
        }

        List<EscalaFuncionario> funcionariosEscala = escalaFuncionarioRepository
                        .findByEscalaId(escala.getId());

        List<EscalaFuncionarioResponse> funcionariosResponse = funcionariosEscala.stream()
                        .map(escalaMapper::toFuncionarioResponse)
                        .toList();

        log.info("Criação da escala concluída. escalaId={}, totalFuncionarios={}", escala.getId(),
                funcionariosResponse.size());

        return escalaMapper.toResponse(escala, funcionariosResponse);
    }

    @Transactional
    public EscalaResponse editar(Long id, EscalaRequest request) {
        log.info("Iniciando edição da escala. escalaId={}, turno={}, funcionariosIds={}", id, request.getTurno(),
                request.getFuncionariosIds());

        Escala escala = escalaRepository.findById(id).orElseThrow(() ->
                        new RuntimeException("Escala não encontrada: " + id));

                if (escalaRepository.existsByDataEscalaAndTurnoAndIdNot(request.getDataEscala(), request.getTurno(), id)) {
                        throw new RuntimeException("Já existe uma escala para essa data e turno.");
                }

                Set<Long> solicitados = new HashSet<>(request.getFuncionariosIds());
                Map<Long, Funcionario> funcionariosSolicitados = new HashMap<>();
                for (Long funcionarioId : solicitados) {
                        Funcionario funcionario = funcionarioRepository.findById(funcionarioId)
                                        .orElseThrow(() -> new RuntimeException("Funcionário não encontrado: " + funcionarioId));
                        if (funcionario.getStatus() != sptech.school.entity.enums.StatusFuncionario.ATIVO) {
                                throw new RuntimeException("Não é permitido incluir funcionário inativo na escala.");
                        }
                        funcionariosSolicitados.put(funcionarioId, funcionario);
                }

                List<EscalaFuncionario> atuais = escalaFuncionarioRepository.findByEscalaId(id);
                Set<Long> atuaisIds = atuais.stream()
                                .map(funcionario -> funcionario.getFuncionario().getId())
                                .collect(java.util.stream.Collectors.toSet());

                for (EscalaFuncionario atual : atuais) {
                        Long funcionarioId = atual.getFuncionario().getId();
                        if (!solicitados.contains(funcionarioId)) {
                                if (pagamentoEscalaRepository.existsByEscalaFuncionarioId(atual.getId())) {
                                        throw new RuntimeException("Funcionário " + atual.getFuncionario().getNome()
                                                        + " já possui pagamento gerado nesta escala e não pode ser removido.");
                                }
                        }
                }

                atuais.stream()
                                .filter(atual -> !solicitados.contains(atual.getFuncionario().getId()))
                                .forEach(escalaFuncionarioRepository::delete);

                for (Long funcionarioId : solicitados) {
                        if (!atuaisIds.contains(funcionarioId)) {
                                EscalaFuncionario novo = new EscalaFuncionario();
                                novo.setEscala(escala);
                                novo.setFuncionario(funcionariosSolicitados.get(funcionarioId));
                                escalaFuncionarioRepository.save(novo);
                        }
                }

                escala.setDataEscala(request.getDataEscala());
        escala.setTurno(request.getTurno());

        List<EscalaFuncionario> funcionariosEscala = escalaFuncionarioRepository.findByEscalaId(id);

        log.info("Funcionários da escala após edição. escalaId={}, quantidade={}", id, funcionariosEscala.size());

        List<EscalaFuncionarioResponse> funcionariosResponse = funcionariosEscala.stream()
                .map(escalaMapper::toFuncionarioResponse)
                .toList();

        log.info("Edição da escala concluída. escalaId={}, totalFuncionarios={}", id, funcionariosResponse.size());

        return escalaMapper.toResponse(escala, funcionariosResponse);
    }

        @Transactional
        public void excluir(Long id) {
                Escala escala = escalaRepository.findById(id).orElseThrow(() ->
                                new RuntimeException("Escala não encontrada: " + id));
                if (pagamentoEscalaRepository.existsByEscalaFuncionarioEscalaId(id)) {
                        throw new RuntimeException("A escala não pode ser removida pois possui pagamentos vinculados.");
                }
                escalaFuncionarioRepository.deleteAll(escalaFuncionarioRepository.findByEscalaId(id));
                escalaRepository.delete(escala);
        }

        private void validarFuncionarios(EscalaRequest request) {
                if (new HashSet<>(request.getFuncionariosIds()).size() != request.getFuncionariosIds().size()) {
                        throw new RuntimeException("Não é permitido repetir funcionário na escala.");
                }
        }

        @Transactional(readOnly = true)
        public List<EscalaResponse> listarPorPeriodo(LocalDate inicio, LocalDate fim) {
                return escalaRepository.findByDataEscalaBetweenOrderByDataEscalaAsc(inicio, fim).stream()
                                .map(escala -> escalaMapper.toResponse(escala,
                                                escalaFuncionarioRepository.findByEscalaId(escala.getId()).stream()
                                                                .map(escalaMapper::toFuncionarioResponse)
                                                                .toList()))
                                .toList();
        }
}
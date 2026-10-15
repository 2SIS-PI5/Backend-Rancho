package sptech.school.service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sptech.school.dto.request.EscalaRequest;
import sptech.school.dto.response.EscalaFuncionarioResponse;
import sptech.school.dto.response.EscalaResponse;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Escala;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.mapper.EscalaMapper;
import sptech.school.repository.EscalaFuncionarioRepository;
import sptech.school.repository.EscalaRepository;
import sptech.school.repository.FuncionarioRepository;
import sptech.school.repository.PagamentoEscalaRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EscalaService {

    private final EscalaRepository escalaRepository;
    private final EscalaFuncionarioRepository escalaFuncionarioRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final PagamentoEscalaRepository pagamentoEscalaRepository;
    private final EscalaMapper escalaMapper;


    @Transactional
    public EscalaResponse criar(EscalaRequest request) {

        log.info(
                "Iniciando criação da escala. data={}, turno={}, funcionariosIds={}",
                request.getDataEscala(),
                request.getTurno(),
                request.getFuncionariosIds()
        );

        escalaRepository.findByDataEscalaAndTurno(
                request.getDataEscala(),
                request.getTurno()
        ).ifPresent(escalaExistente -> {
            throw new RuntimeException(
                    "Já existe uma escala para essa data e turno."
            );
        });

        Escala escala = escalaMapper.toEntity(request);

        escala = escalaRepository.save(escala);

        List<Long> funcionariosIds = request.getFuncionariosIds() == null
                ? List.of()
                : request.getFuncionariosIds();

        for (Long funcionarioId : funcionariosIds) {

            Funcionario funcionario = funcionarioRepository.findById(funcionarioId)
                    .orElseThrow(() -> new RuntimeException(
                            "Funcionário não encontrado: " + funcionarioId
                    ));

            EscalaFuncionario escalaFuncionario = new EscalaFuncionario();

            escalaFuncionario.setEscala(escala);
            escalaFuncionario.setFuncionario(funcionario);

            escalaFuncionarioRepository.save(escalaFuncionario);
        }

        List<EscalaFuncionario> funcionariosEscala =
                escalaFuncionarioRepository.findByEscalaId(escala.getId());

        List<EscalaFuncionarioResponse> funcionariosResponse =
                funcionariosEscala.stream()
                        .map(escalaMapper::toFuncionarioResponse)
                        .toList();

        log.info(
                "Criação da escala concluída. escalaId={}, totalFuncionarios={}",
                escala.getId(),
                funcionariosResponse.size()
        );

        return escalaMapper.toResponse(escala, funcionariosResponse);
    }

    @Transactional
    public EscalaResponse editar(Long id, EscalaRequest request) {
        log.info("Iniciando edição da escala. escalaId={}, turno={}, funcionariosIds={}", id, request.getTurno(),
                request.getFuncionariosIds());

        Escala escala = escalaRepository.findById(id).orElseThrow(() ->
                        new RuntimeException("Escala não encontrada: " + id));

        log.info("Escala encontrada. escalaId={}, data={}", escala.getId(), escala.getDataEscala());

        escala.setTurno(request.getTurno());

        List<EscalaFuncionario> funcionariosAntigos =
                escalaFuncionarioRepository.findByEscalaId(id);

        escalaFuncionarioRepository.deleteAll(funcionariosAntigos);
        escalaFuncionarioRepository.flush();

        for (Long funcionarioId : request.getFuncionariosIds()) {
            Funcionario funcionario = funcionarioRepository.findById(funcionarioId)
                    .orElseThrow(() -> new RuntimeException("Funcionário não encontrado: " + funcionarioId));

            EscalaFuncionario escalaFuncionario = new EscalaFuncionario();

            escalaFuncionario.setEscala(escala);
            escalaFuncionario.setFuncionario(funcionario);

            escalaFuncionarioRepository.save(escalaFuncionario);
        }

        List<EscalaFuncionario> funcionariosEscala = escalaFuncionarioRepository.findByEscalaId(id);

        log.info("Funcionários da escala após edição. escalaId={}, quantidade={}", id, funcionariosEscala.size());

        List<EscalaFuncionarioResponse> funcionariosResponse = funcionariosEscala.stream()
                .map(escalaMapper::toFuncionarioResponse)
                .toList();

        log.info("Edição da escala concluída. escalaId={}, totalFuncionarios={}", id, funcionariosResponse.size());

        return escalaMapper.toResponse(escala, funcionariosResponse);
    }

    @Transactional
    public List<EscalaResponse> listar() {
        log.info("Listando todas as escalas");

        List<Escala> escalas = escalaRepository.findAll();

        log.info("Quantidade de escalas encontradas={}", escalas.size());

        return escalas.stream()
                .map(escala -> {
                    List<EscalaFuncionarioResponse> funcionarios = escala.getFuncionarios()
                            .stream()
                            .map(escalaMapper::toFuncionarioResponse)
                            .toList();

                    return escalaMapper.toResponse(escala, funcionarios);
                })
                .toList();
    }

    @Transactional
    public void deletar(Long id) {
        log.info("Iniciando exclusão da escala: {}", id);

        Escala escala = escalaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Escala não encontrada: " + id));

        if (pagamentoEscalaRepository.existsByEscalaFuncionarioEscalaId(id)) {
            throw new RuntimeException(
                    "Não é possível excluir a escala, pois existem pagamentos associados."
            );
        }

        escalaFuncionarioRepository.deleteByEscalaId(id);

        escalaRepository.delete(escala);

        log.info("Escala {} excluída!", id);
    }
}
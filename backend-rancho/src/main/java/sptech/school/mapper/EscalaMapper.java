package sptech.school.mapper;

import org.springframework.stereotype.Component;
import sptech.school.dto.request.EscalaRequest;
import sptech.school.dto.response.EscalaFuncionarioResponse;
import sptech.school.dto.response.EscalaResponse;
import sptech.school.entity.Escala;
import sptech.school.entity.EscalaFuncionario;
import sptech.school.entity.Funcionario;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class EscalaMapper {

    public Escala toEntity(EscalaRequest request) {

        Escala escala = new Escala();

        escala.setDataEscala(request.getDataEscala());
        escala.setTurno(request.getTurno());
        escala.setCriadoEm(LocalDateTime.now());

        return escala;
    }

    public EscalaFuncionarioResponse toFuncionarioResponse(EscalaFuncionario escalaFuncionario) {

        EscalaFuncionarioResponse response = new EscalaFuncionarioResponse();

        Funcionario funcionario = escalaFuncionario.getFuncionario();

        response.setFuncionarioId(funcionario.getId());
        response.setNome(funcionario.getNome());
        response.setSetor(funcionario.getSetor().getNome());

        return response;
    }

    public EscalaResponse toResponse(Escala escala, List<EscalaFuncionarioResponse> funcionarios) {

        EscalaResponse response = new EscalaResponse();

        response.setId(escala.getId());
        response.setDataEscala(escala.getDataEscala());
        response.setTurno(escala.getTurno());
        response.setFuncionarios(funcionarios);

        return response;
    }
}
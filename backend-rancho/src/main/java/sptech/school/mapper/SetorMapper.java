package sptech.school.mapper;

import org.springframework.stereotype.Component;
import sptech.school.dto.response.SetorResponse;
import sptech.school.entity.Setor;


@Component
public class SetorMapper {

    public static SetorResponse toResponse(Setor setor) {

        SetorResponse response = new SetorResponse();
        response.setId(setor.getId());
        response.setNome(setor.getNome());

        return response;
    }
}


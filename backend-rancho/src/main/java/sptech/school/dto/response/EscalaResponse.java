package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;
import sptech.school.entity.enums.Turno;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class EscalaResponse {

    private Long id;
    private LocalDate dataEscala;
    private Turno turno;
    private List<EscalaFuncionarioResponse> funcionarios;
}
package sptech.school.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import sptech.school.entity.enums.Turno;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class EscalaRequest {

    @NotNull
    private LocalDate dataEscala;

    @NotNull
    private Turno turno;

    @NotEmpty
    private List<Long> funcionariosIds;
}
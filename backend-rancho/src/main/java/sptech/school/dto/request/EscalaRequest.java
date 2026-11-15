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

    private List<Long> funcionariosIds;
    private boolean funcionariosIdsInformado;

    public void setFuncionariosIds(List<Long> funcionariosIds) {
        this.funcionariosIdsInformado = true;
        this.funcionariosIds = funcionariosIds;
    }

    public boolean isFuncionariosIdsInformado() {
        return funcionariosIdsInformado;
    }
}
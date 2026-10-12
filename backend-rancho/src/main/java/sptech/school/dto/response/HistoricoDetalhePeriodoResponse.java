package sptech.school.dto.response;

import java.time.LocalDate;
import java.util.List;

public record HistoricoDetalhePeriodoResponse(
        LocalDate dia,
        String diaSemana,
        Long qtdFuncionarios,
        List<HistoricoDetalheFuncionarioResponse> funcionarios
) {
}
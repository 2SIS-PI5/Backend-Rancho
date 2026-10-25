package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class HistoricoDataResponse {
    private LocalDate data;
    private String turno;
}

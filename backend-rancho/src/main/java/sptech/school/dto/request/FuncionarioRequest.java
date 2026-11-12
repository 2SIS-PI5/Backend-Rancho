package sptech.school.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class FuncionarioRequest {

    @NotBlank(message = "Nome é obrigatório")
        @Size(min = 2, max = 100, message = "Nome deve ter entre 2 e 100 caracteres")
    private String nome;

    @NotBlank(message = "Telefone é obrigatório")
    @Pattern(
            regexp = "\\(?\\d{2}\\)?\\s?\\d{4,5}-?\\d{4}",
            message = "Telefone deve estar no formato (11) 99999-9999"
    )
    private String telefone;

    @NotBlank(message = "E-mail é obrigatório")
    @Size(max = 254, message = "E-mail deve ter no máximo 254 caracteres")
    @Pattern(
            regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$",
            message = "E-mail inválido"
    )
    private String email;

    @NotBlank(message = "CEP é obrigatório")
    @Pattern(
            regexp = "\\d{5}-?\\d{3}",
            message = "CEP deve estar no formato 00000-000 ou 00000000"
    )
    private String cep;

    @NotBlank(message = "Chave PIX é obrigatória")
        @Size(max = 100, message = "Chave PIX deve ter no máximo 100 caracteres")
    private String chavePix;

    @NotNull(message = "Setor é obrigatório")
    private Long setorId;

    @NotNull(message = "Valor da diária é obrigatório")
    @DecimalMin(value = "0.01", message = "Valor da diária deve ser maior que zero")
        @DecimalMax(value = "99999.99", message = "Valor da diária deve ser no máximo 99999.99")
    private BigDecimal valorDiaria;

    @NotNull(message = "Informe se possui ajuda de transporte")
    private Boolean ajudaTransporte;
}
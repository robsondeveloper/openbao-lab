package br.gov.mt.pjc.openbaolab.features.politicas.dtos;

import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TokenRequestDto {
    @NotEmpty(message = "Escolha ao menos uma política")
    @Size(max = 10, message = "Escolha no máximo 10 políticas")
    private List<@NotNull @Pattern(regexp = "^(default|[a-z0-9-]{3,40})$", message = "Nome de política inválido") String> politicas;

    @NotBlank(message = "Informe o TTL")
    @Pattern(regexp = Padroes.DURACAO, message = "TTL inválido: use por exemplo 30s, 15m ou 1h")
    @Schema(examples = "15m")
    private String ttl;

    @NotBlank(message = "Informe um nome de exibição")
    @Pattern(regexp = "^[A-Za-z0-9_-]{1,40}$", message = "Nome de exibição inválido: letras, números, _ e - (até 40)")
    @Schema(examples = "leitor")
    private String nomeExibicao;

    @NotNull(message = "Informe o número de usos (0 = ilimitado)")
    @Min(value = 0, message = "O número de usos não pode ser negativo")
    @Max(value = 100, message = "O número de usos deve ser no máximo 100")
    @Schema(examples = "0")
    private Integer usos;
}

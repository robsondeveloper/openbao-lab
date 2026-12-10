package br.gov.mt.pjc.openbaolab.features.kv.dtos;

import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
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
public class VersoesRequestDto {
    @NotBlank(message = "Informe o caminho do segredo")
    @Size(max = 200, message = "O caminho deve ter no máximo 200 caracteres")
    @Pattern(regexp = Padroes.CAMINHO_SEGREDO, message = "Caminho inválido: use letras, números, . _ - separados por /")
    @Schema(examples = "lab/app/config")
    private String caminho;

    @NotEmpty(message = "Informe ao menos uma versão")
    @Size(max = 50, message = "Informe no máximo 50 versões")
    private List<@NotNull @Min(value = 1, message = "As versões começam em 1") Integer> versoes;
}

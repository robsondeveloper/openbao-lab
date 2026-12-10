package br.gov.mt.pjc.openbaolab.features.database.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RenovacaoRequestDto {
    @NotBlank(message = "Informe o lease_id")
    @Size(max = 200, message = "O lease_id deve ter no máximo 200 caracteres")
    @Pattern(regexp = "^database/creds/[a-z0-9-]+/[A-Za-z0-9]+$", message = "Lease inválido: esperado database/creds/<papel>/<id>")
    @Schema(examples = "database/creds/leitura/W3WC8uJtzPdTUi0FohvFNIuE")
    private String leaseId;

    @NotNull(message = "Informe o incremento")
    @Min(value = 60, message = "O incremento mínimo é 60 segundos")
    @Max(value = 600, message = "O incremento máximo é 600 segundos")
    @Schema(examples = "300")
    private Integer incrementoSegundos;
}

package br.gov.mt.pjc.openbaolab.features.approle.dtos;

import jakarta.validation.constraints.NotBlank;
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
public class LoginRequestDto {
    @NotBlank(message = "Informe o role_id")
    @Size(max = 100, message = "O role_id deve ter no máximo 100 caracteres")
    @Schema(examples = "19d65fdd-6c4c-2c07-2e6c-7a4b1b6e0f8a")
    private String roleId;

    @NotBlank(message = "Informe o secret_id")
    @Size(max = 100, message = "O secret_id deve ter no máximo 100 caracteres")
    @Schema(examples = "45c8b4f1-4f5e-3e4c-9a73-1d8f2c6b7e90")
    private String secretId;
}

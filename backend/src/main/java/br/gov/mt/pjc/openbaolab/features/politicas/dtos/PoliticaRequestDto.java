package br.gov.mt.pjc.openbaolab.features.politicas.dtos;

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
public class PoliticaRequestDto {
    @NotBlank(message = "Informe o HCL da política")
    @Size(max = 8000, message = "A política deve ter no máximo 8000 caracteres")
    @Schema(examples = "path \"secret/data/lab/app/*\" {\n  capabilities = [\"read\"]\n}")
    private String hcl;
}

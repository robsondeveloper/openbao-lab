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
public class TokenEmbrulhoRequestDto {
    @NotBlank(message = "Informe o wrapping token")
    @Size(max = 200, message = "O token deve ter no máximo 200 caracteres")
    @Schema(examples = "s.Ilwb7VBGFZtl05QR2tNJlwbD")
    private String token;
}

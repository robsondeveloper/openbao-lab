package br.gov.mt.pjc.openbaolab.features.selo.dtos;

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
public class DeslacreRequestDto {
    @NotBlank(message = "Informe uma parte da chave")
    @Size(max = 200, message = "A parte da chave deve ter no máximo 200 caracteres")
    @Schema(examples = "9Tq7bGkq1E1x0m3Yk3xq0VbX0bm2Qy5o4Gk0Lr9m8bA=")
    private String chave;
}

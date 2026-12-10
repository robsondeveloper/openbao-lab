package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import jakarta.validation.constraints.NotNull;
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
public class TextoPlanoRequestDto {
    @NotNull(message = "Informe o texto a cifrar")
    @Size(min = 1, max = 4000, message = "O texto deve ter de 1 a 4000 caracteres")
    @Schema(examples = "4111 1111 1111 1111")
    private String textoPlano;
}

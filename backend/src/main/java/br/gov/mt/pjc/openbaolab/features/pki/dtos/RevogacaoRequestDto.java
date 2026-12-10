package br.gov.mt.pjc.openbaolab.features.pki.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RevogacaoRequestDto {
    @NotBlank(message = "Informe o número de série")
    @Pattern(regexp = "^[0-9a-fA-F]{2}([:-][0-9a-fA-F]{2}){1,40}$", message = "Número de série inválido")
    @Schema(examples = "24:7a:53:97:44:5a:e8:8b:9c:90:a4:1d:de:92:bf:d0:29:2f:33:04")
    private String serial;
}

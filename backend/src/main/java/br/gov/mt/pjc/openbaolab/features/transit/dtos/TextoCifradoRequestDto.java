package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import jakarta.validation.constraints.NotBlank;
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
public class TextoCifradoRequestDto {
    @NotBlank(message = "Informe o texto cifrado")
    @Size(max = 12000, message = "O texto cifrado deve ter no máximo 12000 caracteres")
    @Pattern(regexp = "^vault:v[0-9]+:.+$", message = "O texto cifrado do Transit começa com vault:v<versão>:")
    @Schema(examples = "vault:v1:8SDd3WHDOjf7mq69CyCqYjBXAiQQAVZRkFM13ok481zo")
    private String textoCifrado;
}

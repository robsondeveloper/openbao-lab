package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import jakarta.validation.constraints.NotBlank;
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
public class VerificacaoRequestDto {
    @NotNull(message = "Informe a mensagem")
    @Size(min = 1, max = 4000, message = "A mensagem deve ter de 1 a 4000 caracteres")
    @Schema(examples = "Pedido 1234: R$ 349,90")
    private String mensagem;

    @NotBlank(message = "Informe a assinatura")
    @Size(max = 2000, message = "A assinatura deve ter no máximo 2000 caracteres")
    @Schema(examples = "vault:v1:MEUCIQDx...")
    private String assinatura;
}

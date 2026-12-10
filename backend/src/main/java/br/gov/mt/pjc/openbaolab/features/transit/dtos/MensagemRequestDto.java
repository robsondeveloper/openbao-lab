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
public class MensagemRequestDto {
    @NotNull(message = "Informe a mensagem")
    @Size(min = 1, max = 4000, message = "A mensagem deve ter de 1 a 4000 caracteres")
    @Schema(examples = "Pedido 1234: R$ 349,90")
    private String mensagem;
}

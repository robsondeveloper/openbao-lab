package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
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
public class ChaveTransitRequestDto {
    @NotBlank(message = "Informe o nome da chave")
    @Pattern(regexp = Padroes.NOME, message = "Nome inválido: de 3 a 40 letras minúsculas, números ou hífen")
    @Schema(examples = "lab-clientes")
    private String nome;

    @NotBlank(message = "Informe o tipo da chave")
    @Pattern(regexp = "^(aes256-gcm96|chacha20-poly1305|ed25519|ecdsa-p256|rsa-2048)$",
            message = "Tipo inválido: use aes256-gcm96, chacha20-poly1305, ed25519, ecdsa-p256 ou rsa-2048")
    @Schema(examples = "aes256-gcm96")
    private String tipo;
}

package br.gov.mt.pjc.openbaolab.features.pki.dtos;

import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmissaoRequestDto {
    @NotBlank(message = "Informe o papel")
    @Pattern(regexp = Padroes.NOME, message = "Papel inválido: de 3 a 40 letras minúsculas, números ou hífen")
    @Schema(examples = "lab-local")
    private String papel;

    @NotBlank(message = "Informe o nome comum (CN)")
    @Size(max = 120, message = "O nome comum deve ter no máximo 120 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9*.-]+$", message = "Nome comum inválido: use um nome de host, ex.: api.lab.local")
    @Schema(examples = "api.lab.local")
    private String nomeComum;

    @Size(max = 10, message = "Informe no máximo 10 nomes alternativos")
    private List<@NotNull @Pattern(regexp = "^[A-Za-z0-9*.-]{1,120}$", message = "Nome alternativo inválido") String> nomesAlternativos;

    @NotBlank(message = "Informe a validade")
    @Pattern(regexp = Padroes.DURACAO, message = "Validade inválida: use por exemplo 30m, 1h ou 72h")
    @Schema(examples = "1h")
    private String ttl;
}

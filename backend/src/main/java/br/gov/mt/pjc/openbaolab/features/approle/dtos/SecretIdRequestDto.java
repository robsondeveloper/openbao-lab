package br.gov.mt.pjc.openbaolab.features.approle.dtos;

import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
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
public class SecretIdRequestDto {
    /** Pede ao OpenBao para devolver a resposta embrulhada (response wrapping). */
    private boolean embrulhar;

    @Pattern(regexp = Padroes.DURACAO, message = "TTL do embrulho inválido: use por exemplo 60s ou 5m")
    @Schema(examples = "60s")
    private String ttlEmbrulho;
}

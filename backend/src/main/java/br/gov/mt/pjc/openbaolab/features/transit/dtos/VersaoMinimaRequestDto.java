package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VersaoMinimaRequestDto {
    @NotNull(message = "Informe a versão mínima")
    @Min(value = 1, message = "A versão mínima é 1")
    @Max(value = 1000, message = "Versão fora do intervalo")
    @Schema(examples = "2")
    private Integer versaoMinimaDecriptacao;
}

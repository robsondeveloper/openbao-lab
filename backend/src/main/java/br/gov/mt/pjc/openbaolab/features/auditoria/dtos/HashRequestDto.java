package br.gov.mt.pjc.openbaolab.features.auditoria.dtos;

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
public class HashRequestDto {
    @NotNull(message = "Informe o valor")
    @Size(min = 1, max = 2000, message = "O valor deve ter de 1 a 2000 caracteres")
    @Schema(examples = "sk_test_lab_51Hq2")
    private String valor;
}

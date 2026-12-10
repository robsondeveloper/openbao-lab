package br.gov.mt.pjc.openbaolab.features.kv.dtos;

import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SegredoRequestDto {
    @NotBlank(message = "Informe o caminho do segredo")
    @Size(max = 200, message = "O caminho deve ter no máximo 200 caracteres")
    @Pattern(regexp = Padroes.CAMINHO_SEGREDO, message = "Caminho inválido: use letras, números, . _ - separados por /")
    @Schema(examples = "lab/app/config")
    private String caminho;

    @NotEmpty(message = "Informe ao menos um par chave/valor")
    @Size(max = 20, message = "Um segredo pode ter no máximo 20 pares chave/valor")
    private Map<@NotNull @Pattern(regexp = Padroes.CAMPO_SEGREDO, message = "Nome de campo inválido: use letras, números, . _ - (até 60)") String,
            @NotNull(message = "O valor não pode ser nulo") @Size(max = 2000, message = "Cada valor deve ter no máximo 2000 caracteres") String> dados;

    /** Check-and-set: 0 = só cria se não existir; N = só grava se a versão atual for N. */
    @Min(value = 0, message = "O CAS não pode ser negativo")
    @Schema(examples = "1")
    private Integer cas;
}

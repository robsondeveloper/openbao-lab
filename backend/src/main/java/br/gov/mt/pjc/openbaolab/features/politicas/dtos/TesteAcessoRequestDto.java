package br.gov.mt.pjc.openbaolab.features.politicas.dtos;

import br.gov.mt.pjc.openbaolab.features.politicas.enums.OperacaoAcessoEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class TesteAcessoRequestDto {
    @NotBlank(message = "Informe o token a testar")
    @Size(max = 200, message = "O token deve ter no máximo 200 caracteres")
    @Schema(examples = "s.pmFLKMegHPErmVQAWbEopX2w")
    private String token;

    @NotNull(message = "Informe a operação")
    private OperacaoAcessoEnum operacao;

    @NotBlank(message = "Informe o caminho da API (sem /v1/)")
    @Size(max = 300, message = "O caminho deve ter no máximo 300 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9_.:+@-]+(/[A-Za-z0-9_.:+@-]*)*$", message = "Caminho inválido (não comece com / nem com v1/)")
    @Schema(examples = "secret/data/lab/app/config")
    private String caminho;

    /** Corpo JSON para ESCREVER (opcional). */
    @Size(max = 4000, message = "O corpo deve ter no máximo 4000 caracteres")
    @Schema(examples = "{\"plaintext\":\"b2k=\"}")
    private String corpo;
}

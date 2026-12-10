package br.gov.mt.pjc.openbaolab.features.console.dtos;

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
public class ConsoleRequestDto {
    @NotBlank(message = "Informe o método")
    @Pattern(regexp = "^(GET|POST|PUT|DELETE|LIST)$", message = "Método inválido: use GET, POST, PUT, DELETE ou LIST")
    @Schema(examples = "GET")
    private String metodo;

    @NotBlank(message = "Informe o caminho da API (sem /v1/)")
    @Size(max = 300, message = "O caminho deve ter no máximo 300 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9_.:+@=&?%-]+(/[A-Za-z0-9_.:+@=&?%-]*)*$",
            message = "Caminho inválido (não comece com / nem com v1/)")
    @Schema(examples = "sys/mounts")
    private String caminho;

    /** Corpo JSON (objeto) para POST/PUT. */
    @Size(max = 8000, message = "O corpo deve ter no máximo 8000 caracteres")
    @Schema(examples = "{\"type\": \"kv\", \"options\": {\"version\": \"2\"}}")
    private String corpo;

    /** Vazio = token raiz do lab. */
    @Size(max = 200, message = "O token deve ter no máximo 200 caracteres")
    @Schema(examples = "s.pmFLKMegHPErmVQAWbEopX2w")
    private String token;
}

package br.gov.mt.pjc.openbaolab.shared.openbao;

import lombok.AllArgsConstructor;
import lombok.Getter;
import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * Resposta do OpenBao. Toda resposta de sucesso segue o mesmo formato:
 * {@code {request_id, lease_id, renewable, lease_duration, data, wrap_info, warnings, auth}};
 * erros vêm como {@code {"errors": ["..."]}}.
 */
@Getter
@AllArgsConstructor
public class RespostaBao {
    private final int status;
    private final JsonNode corpo;
    private final List<String> erros;
    private final double duracaoMs;

    public boolean sucesso() {
        return status >= 200 && status < 300;
    }

    public JsonNode dados() {
        return corpo.path("data");
    }

    public JsonNode auth() {
        return corpo.path("auth");
    }

    public JsonNode embrulho() {
        return corpo.path("wrap_info");
    }

    public String mensagemErro() {
        return erros.isEmpty() ? "HTTP " + status : String.join("; ", erros);
    }
}

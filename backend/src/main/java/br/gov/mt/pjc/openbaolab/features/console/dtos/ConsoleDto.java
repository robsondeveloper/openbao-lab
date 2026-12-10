package br.gov.mt.pjc.openbaolab.features.console.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsoleDto {
    private int status;
    /** JSON devolvido pelo OpenBao (null em 204). */
    private JsonNode resposta;
    private String erro;
}

package br.gov.mt.pjc.openbaolab.features.politicas.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TesteAcessoDto {
    /** A política liberou (qualquer status diferente de 403). */
    private boolean permitido;
    private int status;
    /** Resultado de sys/capabilities-self para o caminho testado. */
    private List<String> capacidades;
    private String mensagem;
    /** JSON devolvido pelo OpenBao quando a chamada passou. */
    private JsonNode resposta;
}

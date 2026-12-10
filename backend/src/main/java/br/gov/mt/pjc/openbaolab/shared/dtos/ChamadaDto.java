package br.gov.mt.pjc.openbaolab.shared.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Uma chamada feita pelo backend durante a requisição: HTTP ao OpenBao, SQL ao Postgres ou leitura do
 * log de auditoria. É o que o terminal do frontend mostra.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChamadaDto {
    public static final String ALVO_OPENBAO = "OPENBAO";
    public static final String ALVO_POSTGRES = "POSTGRES";
    public static final String ALVO_ARQUIVO = "ARQUIVO";

    private String alvo;
    /** Equivalente na CLI ("bao kv get ..."), o SQL executado ou o comando shell. */
    private String cli;
    private String metodo;
    private String caminho;
    /** Status HTTP do OpenBao; null para SQL e arquivo. */
    private Integer status;
    private double duracaoMs;
    private String identidade;
    private List<String> cabecalhos;
    /** JSON enviado (mascarado e truncado). */
    private String corpo;
    /** JSON recebido (mascarado e truncado). */
    private String resposta;
    private String erro;
}

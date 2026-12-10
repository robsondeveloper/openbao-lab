package br.gov.mt.pjc.openbaolab.features.auditoria.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoAuditoriaDto {
    private Instant hora;
    /** request (antes de executar) ou response (depois). */
    private String tipo;
    private String operacao;
    private String caminho;
    /** display_name do token (ex.: root, approle, token-leitor). */
    private String identidade;
    private List<String> politicas;
    private String enderecoRemoto;
    private String erro;
    /** O token nunca vai em claro para o log: vai o HMAC-SHA256 dele. */
    private String tokenHmac;
    /** Entrada completa, formatada. */
    private String json;
}

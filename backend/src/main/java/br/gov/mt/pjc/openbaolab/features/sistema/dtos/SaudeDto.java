package br.gov.mt.pjc.openbaolab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Estado resumido do servidor para o badge do frontend. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaudeDto {
    /** ATIVO | SELADO | NAO_INICIALIZADO | INDISPONIVEL */
    private String estado;
    private String versao;
    private double latenciaMs;
}

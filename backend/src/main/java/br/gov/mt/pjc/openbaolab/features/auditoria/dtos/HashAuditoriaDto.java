package br.gov.mt.pjc.openbaolab.features.auditoria.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HashAuditoriaDto {
    private String valor;
    private String hmac;
    /** Quantas linhas do log contêm esse HMAC. */
    private long ocorrencias;
}

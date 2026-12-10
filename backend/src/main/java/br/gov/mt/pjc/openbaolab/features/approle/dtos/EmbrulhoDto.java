package br.gov.mt.pjc.openbaolab.features.approle.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmbrulhoDto {
    /** Wrapping token: só serve para abrir o embrulho, uma única vez. */
    private String token;
    private long ttlSegundos;
    private Instant criadoEm;
    private String caminhoCriacao;
}

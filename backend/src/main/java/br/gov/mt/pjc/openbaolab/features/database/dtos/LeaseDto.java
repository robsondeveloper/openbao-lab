package br.gov.mt.pjc.openbaolab.features.database.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LeaseDto {
    private String leaseId;
    private String papel;
    private Instant emitidoEm;
    private Instant expiraEm;
    private long ttlSegundos;
    private boolean renovavel;
    private Instant ultimaRenovacao;
}

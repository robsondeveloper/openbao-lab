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
public class CredencialBancoDto {
    private String papel;
    private String usuario;
    private String senha;
    private String leaseId;
    private long duracaoSegundos;
    private boolean renovavel;
    private Instant emitidaEm;
}

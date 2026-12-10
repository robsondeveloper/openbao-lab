package br.gov.mt.pjc.openbaolab.features.pki.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RevogacaoDto {
    private String serial;
    private Instant revogadoEm;
}

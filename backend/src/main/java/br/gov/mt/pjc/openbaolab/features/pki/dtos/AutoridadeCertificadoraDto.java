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
public class AutoridadeCertificadoraDto {
    private String nomeComum;
    private String serial;
    private Instant validoDe;
    private Instant validoAte;
    private String emissor;
    private String certificadoPem;
}

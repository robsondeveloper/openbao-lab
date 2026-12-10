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
public class CertificadoResumoDto {
    private String serial;
    private String nomeComum;
    private String emissor;
    private Instant validoDe;
    private Instant validoAte;
    private boolean revogado;
    /** É um certificado de CA (basicConstraints CA=true). */
    private boolean autoridade;
}

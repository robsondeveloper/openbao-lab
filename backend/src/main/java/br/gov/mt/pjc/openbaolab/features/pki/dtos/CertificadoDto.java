package br.gov.mt.pjc.openbaolab.features.pki.dtos;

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
public class CertificadoDto {
    private String serial;
    private String nomeComum;
    private List<String> nomesAlternativos;
    private String emissor;
    private Instant validoDe;
    private Instant validoAte;
    private String certificadoPem;
    /** Devolvida UMA vez, na emissão: o OpenBao não guarda a chave privada. */
    private String chavePrivadaPem;
    private String tipoChavePrivada;
}

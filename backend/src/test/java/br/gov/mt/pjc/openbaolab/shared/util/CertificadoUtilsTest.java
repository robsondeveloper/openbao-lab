package br.gov.mt.pjc.openbaolab.shared.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CertificadoUtilsTest {

    @Test
    void deveExtrairONomeComumDoNomeDistinto() {
        assertEquals("api.lab.local", CertificadoUtils.nomeComum("CN=api.lab.local"));
        assertEquals("OpenBao Lab Root CA", CertificadoUtils.nomeComum("O=Lab, CN=OpenBao Lab Root CA, C=BR"));
        assertEquals("O=Sem CN", CertificadoUtils.nomeComum("O=Sem CN"));
    }
}

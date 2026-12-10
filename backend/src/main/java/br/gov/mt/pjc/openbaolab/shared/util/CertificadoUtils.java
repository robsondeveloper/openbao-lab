package br.gov.mt.pjc.openbaolab.shared.util;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Leitura de certificados X.509 em PEM com a API padrão do Java (java.security.cert). */
public final class CertificadoUtils {

    private static final Pattern NOME_COMUM = Pattern.compile("(?:^|,)\\s*CN=([^,]+)");
    /** Tipo 2 = dNSName na extensão subjectAltName (RFC 5280). */
    private static final int TIPO_DNS = 2;

    private CertificadoUtils() {
    }

    public static X509Certificate ler(String pem) {
        try {
            CertificateFactory fabrica = CertificateFactory.getInstance("X.509");
            return (X509Certificate) fabrica.generateCertificate(new ByteArrayInputStream(pem.getBytes(StandardCharsets.US_ASCII)));
        } catch (CertificateException e) {
            throw new IllegalStateException("Certificado PEM inválido devolvido pelo OpenBao", e);
        }
    }

    /** "CN=api.lab.local,O=Lab" → "api.lab.local". */
    public static String nomeComum(String nomeDistinto) {
        Matcher encontrado = NOME_COMUM.matcher(nomeDistinto);
        return encontrado.find() ? encontrado.group(1) : nomeDistinto;
    }

    /** Serial no formato do OpenBao: "24:7a:53:...". */
    public static String serial(X509Certificate certificado) {
        String hex = HexFormat.of().formatHex(certificado.getSerialNumber().toByteArray());
        if (hex.length() > 2 && hex.startsWith("00")) {
            hex = hex.substring(2);
        }
        StringBuilder formatado = new StringBuilder();
        for (int i = 0; i < hex.length(); i += 2) {
            if (!formatado.isEmpty()) {
                formatado.append(':');
            }
            formatado.append(hex, i, Math.min(i + 2, hex.length()));
        }
        return formatado.toString();
    }

    public static List<String> nomesAlternativos(X509Certificate certificado) {
        List<String> nomes = new ArrayList<>();
        try {
            Collection<List<?>> alternativos = certificado.getSubjectAlternativeNames();
            if (alternativos != null) {
                for (List<?> alternativo : alternativos) {
                    if (alternativo.size() == 2 && Integer.valueOf(TIPO_DNS).equals(alternativo.get(0))) {
                        nomes.add(String.valueOf(alternativo.get(1)));
                    }
                }
            }
        } catch (CertificateParsingException e) {
            return nomes;
        }
        return nomes;
    }
}

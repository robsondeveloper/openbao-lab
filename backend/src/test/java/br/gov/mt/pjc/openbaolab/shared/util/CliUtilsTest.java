package br.gov.mt.pjc.openbaolab.shared.util;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CliUtilsTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void deveTraduzirMetodoHttpParaCli() {
        assertEquals("bao read sys/mounts", CliUtils.padrao("GET", "sys/mounts", null));
        assertEquals("bao read sys/health", CliUtils.padrao("GET", "sys/health?standbyok=true", null));
        assertEquals("bao list secret/metadata/lab", CliUtils.padrao("LIST", "secret/metadata/lab", null));
        assertEquals("bao delete sys/mounts/x", CliUtils.padrao("DELETE", "sys/mounts/x", null));
        assertEquals("bao write -f transit/keys/x/rotate", CliUtils.padrao("POST", "transit/keys/x/rotate", null));
        assertEquals("bao write sys/policies/acl/p policy='path \"a\" {}' ttl=1h",
                CliUtils.padrao("PUT", "sys/policies/acl/p", json.readTree("""
                        {"policy": "path \\"a\\" {}", "ttl": "1h"}
                        """)));
        assertEquals("bao write auth/approle/login role_id=r secret_id=abcd••••",
                CliUtils.padrao("POST", "auth/approle/login", json.readTree("""
                        {"role_id": "r", "secret_id": "abcdefgh"}
                        """)));
        assertEquals("bao write database/config/loja allowed_roles=leitura,escrita",
                CliUtils.padrao("POST", "database/config/loja", json.readTree("""
                        {"allowed_roles": ["leitura", "escrita"]}
                        """)));
    }

    @Test
    void deveDelimitarValoresComEspacoOuAspas() {
        assertEquals("''", CliUtils.delimitar(""));
        assertEquals("simples", CliUtils.delimitar("simples"));
        assertEquals("'com espaco'", CliUtils.delimitar("com espaco"));
        assertEquals("'it'\\''s'", CliUtils.delimitar("it's"));
        assertEquals("'a\\nb'", CliUtils.delimitar("a\nb"));
    }
}

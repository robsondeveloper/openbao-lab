package br.gov.mt.pjc.openbaolab.shared.util;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MascaraUtilsTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void deveMascararCamposSensiveisSemAlterarOOriginal() {
        JsonNode original = json.readTree("""
                {"auth": {"client_token": "s.abcdefghijklmnopqrstuvwx", "policies": ["default"]},
                 "data": {"keys_base64": ["AAAA1111", "BBBB2222"], "usuario": "app", "password": "segredo123"}}
                """);
        JsonNode mascarado = MascaraUtils.mascarar(original);

        assertEquals("s.ab••••", mascarado.path("auth").path("client_token").asString());
        assertEquals("default", mascarado.path("auth").path("policies").path(0).asString());
        assertEquals("AAAA••••", mascarado.path("data").path("keys_base64").path(0).asString());
        assertEquals("app", mascarado.path("data").path("usuario").asString());
        assertEquals("segr••••", mascarado.path("data").path("password").asString());
        assertEquals("s.abcdefghijklmnopqrstuvwx", original.path("auth").path("client_token").asString());
    }

    @Test
    void deveMascararTextoCurtoENulo() {
        assertEquals("••••", MascaraUtils.mascarar("abc"));
        assertNull(MascaraUtils.mascarar((String) null));
        assertEquals("s.ab••••", MascaraUtils.mascararSeSensivel("token", "s.abcdef"));
        assertEquals("valor", MascaraUtils.mascararSeSensivel("nome", "valor"));
    }
}

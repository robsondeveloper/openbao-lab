package br.gov.mt.pjc.openbaolab.features.console.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

@QuarkusTest
class ConsoleResourceTest {

    @Test
    void deveRepassarChamadasLivresEDevolverErrosNoCorpo() {
        executar("""
                {"metodo": "GET", "caminho": "sys/mounts"}
                """).statusCode(200)
                .body("dados.status", equalTo(200))
                .body("dados.resposta.'secret/'.type", equalTo("kv"))
                .body("dados.erro", nullValue())
                .body("chamadas[0].cli", equalTo("bao read sys/mounts"));

        executar("""
                {"metodo": "LIST", "caminho": "secret/metadata/lab"}
                """).statusCode(200)
                .body("dados.resposta.data.keys", hasItem("app/"))
                .body("chamadas[0].cli", equalTo("bao list secret/metadata/lab"));

        executar("""
                {"metodo": "POST", "caminho": "transit/encrypt/lab-pagamentos", "corpo": "{\\"plaintext\\": \\"b2k=\\"}"}
                """).statusCode(200)
                .body("dados.resposta.data.ciphertext", notNullValue());

        // Erro do OpenBao não vira erro HTTP do lab
        executar("""
                {"metodo": "GET", "caminho": "secret/data/teste/nao-existe"}
                """).statusCode(200)
                .body("dados.status", equalTo(404));
        executar("""
                {"metodo": "GET", "caminho": "auth/token/lookup-self", "token": "s.tokeninvalido0000000000"}
                """).statusCode(200)
                .body("dados.status", equalTo(403))
                .body("dados.erro", equalTo("permission denied"));
    }

    @Test
    void deveBloquearOperacoesPerigosasEValidarEntrada() {
        executar("""
                {"metodo": "PUT", "caminho": "sys/seal"}
                """).statusCode(400).body("mensagem", containsString("sys/seal"));
        executar("""
                {"metodo": "POST", "caminho": "sys/generate-root/attempt"}
                """).statusCode(400);
        executar("""
                {"metodo": "PUT", "caminho": "sys/rotate"}
                """).statusCode(400);
        executar("""
                {"metodo": "POST", "caminho": "transit/encrypt/lab-pagamentos", "corpo": "{nao e json"}
                """).statusCode(400);
        executar("""
                {"metodo": "PATCH", "caminho": "sys/mounts"}
                """).statusCode(400);
        executar("""
                {"metodo": "GET", "caminho": "/v1/sys/mounts"}
                """).statusCode(400);
    }

    private static ValidatableResponse executar(String corpo) {
        return given().contentType(ContentType.JSON).body(corpo).when().post("/api/console").then();
    }
}

package br.gov.mt.pjc.openbaolab.features.transit.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class TransitResourceTest {

    private static final String CHAVE = "teste-transit";

    @AfterEach
    void limpar() {
        given().when().delete("/api/transit/chaves/" + CHAVE);
    }

    @Test
    void deveCifrarRotacionarRecifrarEExigirVersaoMinima() {
        given().when().get("/api/transit/chaves").then()
                .statusCode(200)
                .body("dados.nome", hasItems("lab-pagamentos", "lab-assinatura"));

        given().contentType(ContentType.JSON).body("""
                {"nome": "teste-transit", "tipo": "aes256-gcm96"}
                """).when().post("/api/transit/chaves").then()
                .statusCode(200)
                .body("dados.versaoAtual", equalTo(1))
                .body("dados.suportaCriptografia", equalTo(true))
                .body("chamadas[0].cli", equalTo("bao write transit/keys/teste-transit type=aes256-gcm96"));

        String v1 = chamar("criptografar", "{\"textoPlano\": \"4111 1111 1111 1111\"}")
                .body("dados.textoCifrado", startsWith("vault:v1:"))
                .body("dados.textoPlanoBase64", equalTo("NDExMSAxMTExIDExMTEgMTExMQ=="))
                .extract().path("dados.textoCifrado");

        given().contentType(ContentType.JSON).when().post("/api/transit/chaves/" + CHAVE + "/rotacionar").then()
                .statusCode(200)
                .body("dados.versaoAtual", equalTo(2));

        String v2 = chamar("recriptografar", "{\"textoCifrado\": \"" + v1 + "\"}")
                .body("dados.textoCifrado", startsWith("vault:v2:"))
                .body("dados.textoPlanoBase64", nullValue())
                .extract().path("dados.textoCifrado");

        given().contentType(ContentType.JSON).body("""
                {"versaoMinimaDecriptacao": 2}
                """).when().put("/api/transit/chaves/" + CHAVE + "/versao-minima").then()
                .statusCode(200)
                .body("dados.versaoMinimaDecriptacao", equalTo(2));

        given().contentType(ContentType.JSON).body("{\"textoCifrado\": \"" + v1 + "\"}")
                .when().post("/api/transit/chaves/" + CHAVE + "/descriptografar").then()
                .statusCode(400)
                .body("mensagem", containsString("too old"));
        chamar("descriptografar", "{\"textoCifrado\": \"" + v2 + "\"}")
                .body("dados.textoPlano", equalTo("4111 1111 1111 1111"));

        given().when().delete("/api/transit/chaves/" + CHAVE).then()
                .statusCode(200)
                .body("dados.removido", equalTo(true))
                .body("chamadas[1].cli", equalTo("bao write transit/keys/teste-transit/config deletion_allowed=true"))
                .body("chamadas[2].cli", equalTo("bao delete transit/keys/teste-transit"));
        given().contentType(ContentType.JSON).when().post("/api/transit/chaves/" + CHAVE + "/rotacionar").then().statusCode(404);
    }

    @Test
    void deveAssinarEVerificarComChaveAssimetrica() {
        String assinatura = given().contentType(ContentType.JSON).body("""
                {"mensagem": "Pedido 1234: R$ 349,90"}
                """).when().post("/api/transit/chaves/lab-assinatura/assinar").then()
                .statusCode(200)
                .body("dados.assinatura", startsWith("vault:v1:"))
                .extract().path("dados.assinatura");

        verificar("Pedido 1234: R$ 349,90", assinatura).body("dados.valida", equalTo(true));
        verificar("Pedido 1234: R$ 999,90", assinatura).body("dados.valida", equalTo(false));

        given().contentType(ContentType.JSON).body("""
                {"mensagem": "x"}
                """).when().post("/api/transit/chaves/lab-pagamentos/assinar").then()
                .statusCode(400)
                .body("mensagem", containsString("does not support signing"));

        given().contentType(ContentType.JSON).body("""
                {"textoCifrado": "nao-e-transit"}
                """).when().post("/api/transit/chaves/lab-pagamentos/descriptografar").then().statusCode(400);
        given().contentType(ContentType.JSON).body("""
                {"nome": "X", "tipo": "aes256-gcm96"}
                """).when().post("/api/transit/chaves").then().statusCode(400);
    }

    private static ValidatableResponse chamar(String operacao, String corpo) {
        return given().contentType(ContentType.JSON).body(corpo)
                .when().post("/api/transit/chaves/" + CHAVE + "/" + operacao).then().statusCode(200);
    }

    private static ValidatableResponse verificar(String mensagem, String assinatura) {
        return given().contentType(ContentType.JSON)
                .body("{\"mensagem\": \"" + mensagem + "\", \"assinatura\": \"" + assinatura + "\"}")
                .when().post("/api/transit/chaves/lab-assinatura/verificar").then().statusCode(200);
    }
}

package br.gov.mt.pjc.openbaolab.features.auditoria.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class AuditoriaResourceTest {

    @Test
    void deveRegistrarOsAcessosSemExporOsValores() {
        String apiKey = given().queryParam("caminho", "lab/app/config").when().get("/api/kv/segredo").then()
                .statusCode(200)
                .extract().path("dados.dados.api_key");

        given().queryParam("limite", 5).queryParam("filtro", "secret/data/lab/app/config").when().get("/api/auditoria/eventos").then()
                .statusCode(200)
                .body("dados", hasSize(lessThanOrEqualTo(5)))
                .body("dados.tipo", everyItem(equalTo("response")))
                .body("dados[0].caminho", equalTo("secret/data/lab/app/config"))
                .body("dados[0].identidade", equalTo("root"))
                .body("dados[0].tokenHmac", startsWith("hmac-sha256:"))
                .body("dados[0].json", not(containsString(apiKey)))
                .body("chamadas[0].alvo", equalTo("ARQUIVO"));

        // O HMAC da api_key, calculado com a chave da auditoria, aparece no log
        given().contentType(ContentType.JSON).body("{\"valor\": \"" + apiKey + "\"}")
                .when().post("/api/auditoria/hash").then()
                .statusCode(200)
                .body("dados.hmac", startsWith("hmac-sha256:"))
                .body("dados.ocorrencias", greaterThan(0))
                .body("chamadas.alvo", hasItem("OPENBAO"))
                .body("chamadas.alvo", hasItem("ARQUIVO"));

        given().queryParam("limite", 500).when().get("/api/auditoria/eventos").then().statusCode(400);
        given().contentType(ContentType.JSON).body("""
                {"valor": ""}
                """).when().post("/api/auditoria/hash").then().statusCode(400);
    }
}

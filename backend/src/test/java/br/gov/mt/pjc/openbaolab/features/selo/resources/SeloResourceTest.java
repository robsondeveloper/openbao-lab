package br.gov.mt.pjc.openbaolab.features.selo.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class SeloResourceTest {

    @AfterEach
    void garantirDeslacrado() {
        List<String> chaves = given().when().get("/api/selo").then().statusCode(200).extract().path("dados.chaves.chave");
        for (String chave : chaves) {
            boolean selado = given().when().get("/api/selo").then().extract().path("dados.selado");
            if (!selado) {
                return;
            }
            deslacrar(chave);
        }
    }

    @Test
    void deveSelarEDeslacrarComTresDasCincoPartes() {
        List<String> chaves = given().when().get("/api/selo").then()
                .statusCode(200)
                .body("dados.selado", equalTo(false))
                .body("dados.chaves", hasSize(5))
                .extract().path("dados.chaves.chave");

        given().contentType(ContentType.JSON).when().post("/api/selo/selar").then()
                .statusCode(200)
                .body("dados.selado", equalTo(true))
                .body("chamadas[0].cli", equalTo("bao operator seal"));

        // Selado, nada funciona: o lab devolve 503 com orientação
        given().when().get("/api/kv/segredos").then()
                .statusCode(503)
                .body("mensagem", startsWith("O OpenBao está selado"));
        given().when().get("/api/sistema/saude").then().statusCode(200).body("dados.estado", equalTo("SELADO"));

        deslacrar(chaves.get(0)).body("dados.progresso", equalTo(1)).body("dados.selado", equalTo(true));
        given().contentType(ContentType.JSON).when().post("/api/selo/reiniciar").then().statusCode(200).body("dados.progresso", equalTo(0));

        given().contentType(ContentType.JSON).body("""
                {"chave": "aW52YWxpZGE="}
                """).when().post("/api/selo/deslacrar").then().statusCode(400);

        deslacrar(chaves.get(1)).body("dados.progresso", equalTo(1));
        deslacrar(chaves.get(3)).body("dados.progresso", equalTo(2));
        deslacrar(chaves.get(4))
                .body("dados.selado", equalTo(false))
                .body("chamadas[0].identidade", equalTo("sem token"))
                .body("chamadas[0].cli", startsWith("bao operator unseal"));

        given().when().get("/api/kv/segredos").then().statusCode(200);

        given().contentType(ContentType.JSON).body("""
                {"chave": ""}
                """).when().post("/api/selo/deslacrar").then().statusCode(400);
    }

    private static ValidatableResponse deslacrar(String chave) {
        return given().contentType(ContentType.JSON).body("{\"chave\": \"" + chave + "\"}")
                .when().post("/api/selo/deslacrar").then().statusCode(200);
    }
}

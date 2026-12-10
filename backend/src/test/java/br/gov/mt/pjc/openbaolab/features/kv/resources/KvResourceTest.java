package br.gov.mt.pjc.openbaolab.features.kv.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.nullValue;

@QuarkusTest
class KvResourceTest {

    private static final String CAMINHO = "teste/kv/config";

    @AfterEach
    void limpar() {
        given().queryParam("caminho", CAMINHO).when().delete("/api/kv/segredo");
    }

    @Test
    void deveVersionarSegredosComCasSoftDeleteEDestroy() {
        given().when().get("/api/kv/segredos").then()
                .statusCode(200)
                .body("dados.caminho", hasItems("lab/app/config", "lab/outro/segredo", "lab/producao/banco"));

        // cas = 0: só cria se não existir
        gravar("""
                {"caminho": "teste/kv/config", "dados": {"usuario": "app", "senha": "v1"}, "cas": 0}
                """).statusCode(200)
                .body("dados.versaoAtual", equalTo(1))
                .body("chamadas[0].cli", equalTo("bao kv put -mount=secret -cas=0 teste/kv/config usuario=app senha=v1"))
                .body("chamadas[0].caminho", equalTo("/v1/secret/data/teste/kv/config"))
                .body("chamadas[0].corpo", containsString("\"senha\":\"v1\""));
        gravar("""
                {"caminho": "teste/kv/config", "dados": {"senha": "outra"}, "cas": 0}
                """).statusCode(400).body("mensagem", containsString("check-and-set"));
        gravar("""
                {"caminho": "teste/kv/config", "dados": {"usuario": "app", "senha": "v2"}, "cas": 1}
                """).statusCode(200).body("dados.versaoAtual", equalTo(2));
        gravar("""
                {"caminho": "teste/kv/config", "dados": {"usuario": "app", "senha": "v3"}}
                """).statusCode(200)
                .body("dados.versoes.versao", contains(3, 2, 1))
                .body("dados.versoes.estado", contains("ATIVA", "ATIVA", "ATIVA"));

        given().queryParam("caminho", CAMINHO).queryParam("versao", 2).when().get("/api/kv/segredo").then()
                .statusCode(200)
                .body("dados.versao", equalTo(2))
                .body("dados.dados.senha", equalTo("v2"));

        versoes("excluir", "[3]").body("dados.versoes[0].estado", equalTo("EXCLUIDA"));
        given().queryParam("caminho", CAMINHO).when().get("/api/kv/segredo").then()
                .statusCode(200)
                .body("dados.versao", equalTo(3))
                .body("dados.dados", nullValue());
        versoes("restaurar", "[3]").body("dados.versoes[0].estado", equalTo("ATIVA"));
        versoes("destruir", "[1]").body("dados.versoes[2].estado", equalTo("DESTRUIDA"));
        given().queryParam("caminho", CAMINHO).queryParam("versao", 1).when().get("/api/kv/segredo").then()
                .statusCode(200)
                .body("dados.destruido", equalTo(true))
                .body("dados.dados", nullValue());

        given().when().get("/api/kv/segredos").then().statusCode(200).body("dados.caminho", hasItem(CAMINHO));

        given().queryParam("caminho", CAMINHO).when().delete("/api/kv/segredo").then()
                .statusCode(200)
                .body("dados.removido", equalTo(true));
        given().queryParam("caminho", CAMINHO).when().get("/api/kv/metadados").then().statusCode(404);
        given().queryParam("caminho", CAMINHO).when().get("/api/kv/segredo").then().statusCode(404);
    }

    @Test
    void deveValidarEntrada() {
        gravar("""
                {"caminho": "/absoluto", "dados": {}}
                """).statusCode(400);
        gravar("""
                {"caminho": "teste/x", "dados": {"campo com espaco": "1"}}
                """).statusCode(400);
        given().queryParam("caminho", "a//b").when().get("/api/kv/segredo").then().statusCode(400);
        given().queryParam("caminho", CAMINHO).queryParam("versao", 0).when().get("/api/kv/segredo").then().statusCode(400);
    }

    private static ValidatableResponse gravar(String corpo) {
        return given().contentType(ContentType.JSON).body(corpo).when().put("/api/kv/segredo").then();
    }

    private static ValidatableResponse versoes(String acao, String lista) {
        return given().contentType(ContentType.JSON)
                .body("{\"caminho\": \"" + CAMINHO + "\", \"versoes\": " + lista + "}")
                .when().post("/api/kv/versoes/" + acao).then().statusCode(200);
    }
}

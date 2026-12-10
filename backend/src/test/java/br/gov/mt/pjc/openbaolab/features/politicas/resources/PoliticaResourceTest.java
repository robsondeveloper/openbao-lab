package br.gov.mt.pjc.openbaolab.features.politicas.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class PoliticaResourceTest {

    @AfterEach
    void limpar() {
        given().when().delete("/api/politicas/teste-politica");
    }

    @Test
    void deveCriarLerAtualizarEApagarPolitica() {
        given().when().get("/api/politicas").then()
                .statusCode(200)
                .body("dados", hasItems("root", "default", "lab-leitor-app", "lab-app-pagamentos", "lab-admin-kv"));

        given().contentType(ContentType.JSON).body("""
                {"hcl": "path \\"secret/data/teste/*\\" {\\n  capabilities = [\\"read\\"]\\n}\\n"}
                """).when().put("/api/politicas/teste-politica").then()
                .statusCode(200)
                .body("dados.hcl", containsString("secret/data/teste/*"))
                .body("dados.embutida", equalTo(false))
                .body("chamadas[0].cli", equalTo("bao policy write teste-politica teste-politica.hcl"));

        given().when().get("/api/politicas/teste-politica").then().statusCode(200).body("dados.nome", equalTo("teste-politica"));

        given().contentType(ContentType.JSON).body("""
                {"hcl": "isto nao e hcl {"}
                """).when().put("/api/politicas/teste-politica").then()
                .statusCode(400)
                .body("mensagem", containsString("failed to parse policy"));

        given().when().delete("/api/politicas/teste-politica").then().statusCode(200).body("dados.removido", equalTo(true));
        given().when().get("/api/politicas").then().statusCode(200).body("dados", not(hasItem("teste-politica")));
        given().when().get("/api/politicas/teste-politica").then().statusCode(404);
    }

    @Test
    void deveProtegerPoliticasEmbutidas() {
        given().when().get("/api/politicas/root").then().statusCode(200).body("dados.embutida", equalTo(true));
        given().when().get("/api/politicas/default").then().statusCode(200).body("dados.embutida", equalTo(true));
        given().contentType(ContentType.JSON).body("""
                {"hcl": "path \\"*\\" { capabilities = [\\"sudo\\"] }"}
                """).when().put("/api/politicas/root").then().statusCode(400);
        given().when().delete("/api/politicas/default").then().statusCode(400);
        given().when().delete("/api/politicas/root").then().statusCode(400);
        given().when().get("/api/politicas/Nome_Invalido").then().statusCode(400);
    }
}

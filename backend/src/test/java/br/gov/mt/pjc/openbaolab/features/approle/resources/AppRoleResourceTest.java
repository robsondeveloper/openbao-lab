package br.gov.mt.pjc.openbaolab.features.approle.resources;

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
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class AppRoleResourceTest {

    @Test
    void deveFazerLoginComSecretIdDeUsoUnico() {
        String roleId = given().when().get("/api/approle/papeis").then()
                .statusCode(200)
                .body("dados[0].nome", equalTo("app-pagamentos"))
                .body("dados[0].politicas", hasItem("lab-app-pagamentos"))
                .body("dados[0].usosSecretId", equalTo(1))
                .extract().path("dados[0].roleId");

        String secretId = gerar("{\"embrulhar\": false}")
                .body("dados.secretId", notNullValue())
                .body("dados.embrulho", nullValue())
                .extract().path("dados.secretId");

        login(roleId, secretId)
                .statusCode(200)
                .body("dados.token", startsWith("s."))
                .body("dados.politicas", hasItem("lab-app-pagamentos"))
                .body("dados.metadados.role_name", equalTo("app-pagamentos"))
                .body("chamadas[0].identidade", equalTo("sem token"));

        // secret_id_num_uses = 1: a segunda tentativa falha
        login(roleId, secretId).statusCode(400).body("mensagem", containsString("invalid role or secret ID"));
    }

    @Test
    void deveEntregarSecretIdEmbrulhadoQueSoAbreUmaVez() {
        String wrappingToken = gerar("{\"embrulhar\": true, \"ttlEmbrulho\": \"60s\"}")
                .body("dados.secretId", nullValue())
                .body("dados.embrulho.ttlSegundos", equalTo(60))
                .body("chamadas[1].cabecalhos", hasItem("X-Vault-Wrap-TTL: 60s"))
                .body("chamadas[1].cli", equalTo("bao write -f -wrap-ttl=60s auth/approle/role/app-pagamentos/secret-id"))
                .extract().path("dados.embrulho.token");

        token("consultar", wrappingToken)
                .statusCode(200)
                .body("dados.caminhoCriacao", equalTo("auth/approle/role/app-pagamentos/secret-id"));
        token("abrir", wrappingToken)
                .statusCode(200)
                .body("dados.secretId", notNullValue())
                .body("chamadas[0].identidade", startsWith("wrapping token"));
        token("abrir", wrappingToken)
                .statusCode(400)
                .body("mensagem", containsString("wrapping token is not valid"));
    }

    private static ValidatableResponse gerar(String corpo) {
        return given().contentType(ContentType.JSON).body(corpo)
                .when().post("/api/approle/papeis/app-pagamentos/secret-id").then().statusCode(200);
    }

    private static ValidatableResponse login(String roleId, String secretId) {
        return given().contentType(ContentType.JSON)
                .body("{\"roleId\": \"" + roleId + "\", \"secretId\": \"" + secretId + "\"}")
                .when().post("/api/approle/login").then();
    }

    private static ValidatableResponse token(String acao, String token) {
        return given().contentType(ContentType.JSON).body("{\"token\": \"" + token + "\"}")
                .when().post("/api/approle/embrulho/" + acao).then();
    }
}

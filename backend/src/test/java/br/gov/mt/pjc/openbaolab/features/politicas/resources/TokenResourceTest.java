package br.gov.mt.pjc.openbaolab.features.politicas.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class TokenResourceTest {

    @Test
    void deveCriarTestarERevogarTokenComPolitica() {
        String token = given().contentType(ContentType.JSON).body("""
                {"politicas": ["lab-leitor-app"], "ttl": "5m", "nomeExibicao": "teste-leitor", "usos": 0}
                """).when().post("/api/tokens").then()
                .statusCode(200)
                .body("dados.token", startsWith("s."))
                .body("dados.politicas", hasItems("default", "lab-leitor-app"))
                .body("dados.ttlSegundos", equalTo(300))
                .body("chamadas[0].cli", equalTo("bao token create -policy=lab-leitor-app -ttl=5m -display-name=teste-leitor -use-limit=0"))
                .extract().path("dados.token");
        // No terminal o token aparece mascarado
        given().contentType(ContentType.JSON).body("""
                {"politicas": ["default"], "ttl": "1m", "nomeExibicao": "teste-mascara", "usos": 1}
                """).when().post("/api/tokens").then()
                .statusCode(200)
                .body("chamadas[0].resposta", containsString("••••"))
                .body("chamadas[0].resposta", not(containsString(token)));
        String accessor = given().when().get("/api/tokens").then()
                .statusCode(200)
                .body("dados.nomeExibicao", hasItem("token-teste-leitor"))
                .extract().path("dados.find { it.nomeExibicao == 'token-teste-leitor' }.accessor");

        testar(token, "LER", "secret/data/lab/app/config")
                .body("dados.permitido", equalTo(true))
                .body("dados.status", equalTo(200))
                .body("dados.capacidades", contains("read"))
                .body("dados.resposta.data.data.usuario_gateway", equalTo("app_pagamentos"))
                .body("chamadas[0].identidade", startsWith("token s."));
        testar(token, "LER", "secret/data/lab/outro/segredo")
                .body("dados.permitido", equalTo(false))
                .body("dados.status", equalTo(403))
                .body("dados.mensagem", equalTo("Negado (403): permission denied"));
        testar(token, "LISTAR", "secret/metadata/lab/app")
                .body("dados.permitido", equalTo(true))
                .body("dados.capacidades", hasItems("list", "read"));
        testar(token, "ESCREVER", "secret/data/lab/app/config")
                .body("dados.permitido", equalTo(false))
                .body("dados.capacidades", contains("read"));

        given().contentType(ContentType.JSON).body("""
                {"token": "s.qualquer", "operacao": "ESCREVER", "caminho": "transit/encrypt/x", "corpo": "[1, 2]"}
                """).when().post("/api/tokens/testar").then().statusCode(400);

        given().when().delete("/api/tokens/" + accessor).then().statusCode(200).body("dados.removido", equalTo(true));
        testar(token, "LER", "secret/data/lab/app/config").body("dados.permitido", equalTo(false));
    }

    @Test
    void deveProtegerOTokenRaizDoLab() {
        String raiz = given().when().get("/api/tokens").then()
                .statusCode(200)
                .extract().path("dados.find { it.nomeExibicao == 'root' }.accessor");
        given().when().delete("/api/tokens/" + raiz).then()
                .statusCode(400)
                .body("mensagem", containsString("token raiz"));
        given().contentType(ContentType.JSON).body("""
                {"politicas": [], "ttl": "5m", "nomeExibicao": "x", "usos": 0}
                """).when().post("/api/tokens").then().statusCode(400);
        given().contentType(ContentType.JSON).body("""
                {"politicas": ["default"], "ttl": "5 minutos", "nomeExibicao": "x", "usos": 0}
                """).when().post("/api/tokens").then().statusCode(400);
    }

    private static ValidatableResponse testar(String token, String operacao, String caminho) {
        return given().contentType(ContentType.JSON)
                .body("{\"token\": \"" + token + "\", \"operacao\": \"" + operacao + "\", \"caminho\": \"" + caminho + "\", \"corpo\": \"{}\"}")
                .when().post("/api/tokens/testar").then().statusCode(200);
    }
}

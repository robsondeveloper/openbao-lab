package br.gov.mt.pjc.openbaolab.features.database.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class DatabaseResourceTest {

    @Test
    void deveGerarTestarRenovarERevogarCredenciaisDinamicas() {
        given().when().get("/api/database/configuracao").then()
                .statusCode(200)
                .body("dados.conexao.plugin", equalTo("postgresql-database-plugin"))
                .body("dados.conexao.papeisPermitidos", hasItems("leitura", "escrita"))
                .body("dados.papeis.nome", hasItems("leitura", "escrita"));

        Map<String, Object> leitura = gerar("leitura");
        String usuario = (String) leitura.get("usuario");
        String leaseId = (String) leitura.get("leaseId");

        testar(usuario, (String) leitura.get("senha"))
                .body("dados.conectou", equalTo(true))
                .body("dados.usuarioAtual", equalTo(usuario))
                .body("dados.produtos", hasSize(5))
                .body("dados.escritaPermitida", equalTo(false))
                .body("chamadas.alvo", hasItem("POSTGRES"))
                .body("chamadas[0].cli", startsWith("\\c loja"));

        Map<String, Object> escrita = gerar("escrita");
        testar((String) escrita.get("usuario"), (String) escrita.get("senha"))
                .body("dados.conectou", equalTo(true))
                .body("dados.escritaPermitida", equalTo(true));

        given().when().get("/api/database/leases").then()
                .statusCode(200)
                .body("dados.leaseId", hasItem(leaseId));
        given().when().get("/api/database/usuarios").then()
                .statusCode(200)
                .body("dados.nome", hasItem(usuario));

        given().contentType(ContentType.JSON).body("{\"leaseId\": \"" + leaseId + "\", \"incrementoSegundos\": 300}")
                .when().post("/api/database/leases/renovar").then()
                .statusCode(200)
                .body("dados.ttlSegundos", greaterThan(120))
                .body("chamadas[0].cli", equalTo("bao lease renew -increment=300s " + leaseId));

        revogar(leaseId);
        revogar((String) escrita.get("leaseId"));

        // Revogado: o OpenBao apagou o usuário do Postgres
        testar(usuario, (String) leitura.get("senha"))
                .body("dados.conectou", equalTo(false))
                .body("dados.mensagem", containsString("Login recusado"));
        given().when().get("/api/database/usuarios").then()
                .statusCode(200)
                .body("dados.nome", not(hasItem(usuario)));
        given().when().get("/api/database/leases").then()
                .statusCode(200)
                .body("dados.leaseId", not(hasItem(leaseId)));
    }

    @Test
    void deveValidarPapelELease() {
        given().contentType(ContentType.JSON).when().post("/api/database/papeis/admin/credenciais").then().statusCode(400);
        given().contentType(ContentType.JSON).body("""
                {"leaseId": "sys/qualquer/coisa"}
                """).when().post("/api/database/leases/revogar").then().statusCode(400);
        given().contentType(ContentType.JSON).body("""
                {"leaseId": "database/creds/leitura/abc", "incrementoSegundos": 5}
                """).when().post("/api/database/leases/renovar").then().statusCode(400);
    }

    private static Map<String, Object> gerar(String papel) {
        return given().contentType(ContentType.JSON).when().post("/api/database/papeis/" + papel + "/credenciais").then()
                .statusCode(200)
                .body("dados.usuario", startsWith("v-root-" + papel + "-"))
                .body("dados.leaseId", startsWith("database/creds/" + papel + "/"))
                .body("dados.duracaoSegundos", equalTo(120))
                .extract().path("dados");
    }

    private static ValidatableResponse testar(String usuario, String senha) {
        return given().contentType(ContentType.JSON).body("{\"usuario\": \"" + usuario + "\", \"senha\": \"" + senha + "\"}")
                .when().post("/api/database/testar").then().statusCode(200);
    }

    private static void revogar(String leaseId) {
        given().contentType(ContentType.JSON).body("{\"leaseId\": \"" + leaseId + "\"}")
                .when().post("/api/database/leases/revogar").then()
                .statusCode(200)
                .body("dados.removido", equalTo(true));
    }
}

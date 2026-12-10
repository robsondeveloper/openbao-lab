package br.gov.mt.pjc.openbaolab.features.sistema.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class SistemaResourceTest {

    @Test
    void deveMostrarOServidorPreparadoEIdempotente() {
        given().when().get("/api/sistema/saude").then()
                .statusCode(200)
                .body("dados.estado", equalTo("ATIVO"))
                .body("dados.versao", notNullValue())
                .body("chamadas[0].caminho", startsWith("/v1/sys/"));

        given().when().get("/api/sistema/status").then()
                .statusCode(200)
                .body("dados.inicializado", equalTo(true))
                .body("dados.selado", equalTo(false))
                .body("dados.limite", equalTo(3))
                .body("dados.totalChaves", equalTo(5))
                .body("dados.armazenamento", equalTo("raft"))
                .body("dados.montagens.caminho", hasItems("secret/", "transit/", "database/", "pki/"))
                .body("dados.autenticacoes.caminho", hasItem("approle/"))
                .body("dados.auditorias.caminho", hasItem("arquivo/"));

        // A preparação já rodou no startup: rodar de novo não pode criar nada
        given().contentType(ContentType.JSON).when().post("/api/sistema/preparar").then()
                .statusCode(200)
                .body("dados.passos.situacao", everyItem(in(new String[]{"JA_EXISTIA", "ATUALIZADO"})))
                .body("dados.passos.situacao", not(hasItem("CRIADO")))
                .body("chamadas[0].cli", equalTo("bao secrets list"));

        given().when().get("/api/sistema/credenciais").then()
                .statusCode(200)
                .body("dados.tokenRaiz", startsWith("s."))
                .body("dados.comandos[0]", startsWith("docker exec -it -e BAO_TOKEN="));
    }
}

package br.gov.mt.pjc.openbaolab.features.pki.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class PkiResourceTest {

    @Test
    void deveEmitirListarERevogarCertificados() {
        given().when().get("/api/pki/ca").then()
                .statusCode(200)
                .body("dados.nomeComum", equalTo("OpenBao Lab Root CA"))
                .body("dados.certificadoPem", startsWith("-----BEGIN CERTIFICATE-----"));
        given().when().get("/api/pki/papeis").then()
                .statusCode(200)
                .body("dados[0].nome", equalTo("lab-local"))
                .body("dados[0].dominiosPermitidos", hasItem("lab.local"));

        String serial = given().contentType(ContentType.JSON).body("""
                {"papel": "lab-local", "nomeComum": "teste.lab.local", "nomesAlternativos": ["www.teste.lab.local"], "ttl": "10m"}
                """).when().post("/api/pki/certificados").then()
                .statusCode(200)
                .body("dados.nomeComum", equalTo("teste.lab.local"))
                .body("dados.nomesAlternativos", hasItems("teste.lab.local", "www.teste.lab.local"))
                .body("dados.emissor", containsString("OpenBao Lab Root CA"))
                .body("dados.chavePrivadaPem", startsWith("-----BEGIN RSA PRIVATE KEY-----"))
                .body("chamadas[0].resposta", not(containsString("PRIVATE KEY")))
                .extract().path("dados.serial");

        given().contentType(ContentType.JSON).body("""
                {"papel": "lab-local", "nomeComum": "google.com", "ttl": "10m"}
                """).when().post("/api/pki/certificados").then()
                .statusCode(400)
                .body("mensagem", containsString("not allowed by this role"));

        given().contentType(ContentType.JSON).body("{\"serial\": \"" + serial + "\"}")
                .when().post("/api/pki/certificados/revogar").then()
                .statusCode(200)
                .body("dados.revogadoEm", notNullValue());

        given().when().get("/api/pki/certificados").then()
                .statusCode(200)
                .body("dados.find { it.serial == '" + serial + "' }.revogado", equalTo(true))
                .body("dados.find { it.autoridade }.nomeComum", equalTo("OpenBao Lab Root CA"));

        given().contentType(ContentType.JSON).body("""
                {"papel": "lab-local", "nomeComum": "x.lab.local", "ttl": "1 dia"}
                """).when().post("/api/pki/certificados").then().statusCode(400);
    }
}

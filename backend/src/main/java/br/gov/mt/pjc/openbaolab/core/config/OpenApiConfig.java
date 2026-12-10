package br.gov.mt.pjc.openbaolab.core.config;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;

/**
 * Define o prefixo {@code /api} para todos os recursos REST e os metadados do Swagger.
 * O prefixo {@code /v1} fica reservado às chamadas ao próprio OpenBao, mostradas no terminal.
 */
@ApplicationPath("/api")
@OpenAPIDefinition(info = @Info(
        title = "OpenBao Lab API",
        version = "1.0",
        description = "API didática para aprender OpenBao: cada resposta mostra as chamadas feitas ao servidor."))
public class OpenApiConfig extends Application {
}

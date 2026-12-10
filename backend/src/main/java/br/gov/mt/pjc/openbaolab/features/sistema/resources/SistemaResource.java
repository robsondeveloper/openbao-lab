package br.gov.mt.pjc.openbaolab.features.sistema.resources;

import br.gov.mt.pjc.openbaolab.features.sistema.dtos.CredenciaisDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.SaudeDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.StatusDto;
import br.gov.mt.pjc.openbaolab.features.sistema.services.SistemaService;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/sistema")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Sistema", description = "Estado do servidor, configuração do laboratório e credenciais da CLI")
public class SistemaResource {

    @Inject
    SistemaService service;

    @GET
    @Path("/saude")
    @Operation(summary = "Estado resumido (sys/seal-status); nunca falha")
    public ResultadoDto<SaudeDto> saude() {
        return service.saude();
    }

    @GET
    @Path("/status")
    @Operation(summary = "Selo, versão, engines, métodos de autenticação e auditoria")
    public ResultadoDto<StatusDto> status() {
        return service.status();
    }

    @POST
    @Path("/preparar")
    @Operation(summary = "Aplicar (de forma idempotente) a configuração do laboratório")
    public ResultadoDto<PreparacaoDto> preparar() {
        return service.preparar();
    }

    @POST
    @Path("/recriar")
    @Operation(summary = "Apagar tudo o que o laboratório criou e preparar de novo")
    public ResultadoDto<PreparacaoDto> recriar() {
        return service.recriar();
    }

    @GET
    @Path("/credenciais")
    @Operation(summary = "Token raiz e comandos da CLI (APENAS PARA ESTUDO)")
    public ResultadoDto<CredenciaisDto> credenciais() {
        return service.credenciais();
    }
}

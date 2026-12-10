package br.gov.mt.pjc.openbaolab.features.auditoria.resources;

import br.gov.mt.pjc.openbaolab.features.auditoria.dtos.EventoAuditoriaDto;
import br.gov.mt.pjc.openbaolab.features.auditoria.dtos.HashAuditoriaDto;
import br.gov.mt.pjc.openbaolab.features.auditoria.dtos.HashRequestDto;
import br.gov.mt.pjc.openbaolab.features.auditoria.services.AuditoriaService;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/auditoria")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Auditoria", description = "Log de auditoria do OpenBao e HMAC de valores")
public class AuditoriaResource {

    @Inject
    AuditoriaService service;

    @GET
    @Path("/eventos")
    @Operation(summary = "Últimas respostas registradas no log de auditoria")
    public ResultadoDto<List<EventoAuditoriaDto>> eventos(
            @Parameter(description = "Quantidade (1 a 200)", example = "40")
            @QueryParam("limite") @DefaultValue("40") @Min(value = 1, message = "O limite mínimo é 1") @Max(value = 200, message = "O limite máximo é 200") int limite,
            @Parameter(description = "Trecho do caminho", example = "secret/")
            @QueryParam("filtro") @Size(max = 200, message = "O filtro deve ter no máximo 200 caracteres") String filtro) {
        return service.eventos(limite, filtro);
    }

    @POST
    @Path("/hash")
    @Operation(summary = "HMAC de um valor com a chave da auditoria (sys/audit-hash) e ocorrências no log")
    public ResultadoDto<HashAuditoriaDto> hash(@RequestBody @Valid @NotNull HashRequestDto request) {
        return service.hash(request.getValor());
    }
}

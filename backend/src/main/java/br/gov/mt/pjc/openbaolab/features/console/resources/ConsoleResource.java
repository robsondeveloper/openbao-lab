package br.gov.mt.pjc.openbaolab.features.console.resources;

import br.gov.mt.pjc.openbaolab.features.console.dtos.ConsoleDto;
import br.gov.mt.pjc.openbaolab.features.console.dtos.ConsoleRequestDto;
import br.gov.mt.pjc.openbaolab.features.console.services.ConsoleService;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/console")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Console", description = "Chamada livre à API HTTP do OpenBao")
public class ConsoleResource {

    @Inject
    ConsoleService service;

    @POST
    @Operation(summary = "Executar uma chamada qualquer em /v1/<caminho>; erros do OpenBao voltam no corpo")
    public ResultadoDto<ConsoleDto> executar(@RequestBody @Valid @NotNull ConsoleRequestDto request) {
        return service.executar(request);
    }
}

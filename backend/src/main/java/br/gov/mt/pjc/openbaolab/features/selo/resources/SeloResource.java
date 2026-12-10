package br.gov.mt.pjc.openbaolab.features.selo.resources;

import br.gov.mt.pjc.openbaolab.features.selo.dtos.DeslacreRequestDto;
import br.gov.mt.pjc.openbaolab.features.selo.dtos.SeloDto;
import br.gov.mt.pjc.openbaolab.features.selo.services.SeloService;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/selo")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Selo", description = "Selar e deslacrar com Shamir (3 de 5 partes)")
public class SeloResource {

    @Inject
    SeloService service;

    @GET
    @Operation(summary = "Estado do selo e as partes da chave (sys/seal-status)")
    public ResultadoDto<SeloDto> consultar() {
        return service.consultar();
    }

    @POST
    @Path("/selar")
    @Operation(summary = "Selar o servidor (sys/seal)")
    public ResultadoDto<SeloDto> selar() {
        return service.selar();
    }

    @POST
    @Path("/deslacrar")
    @Operation(summary = "Enviar uma parte da chave (sys/unseal)")
    public ResultadoDto<SeloDto> deslacrar(@RequestBody @Valid @NotNull DeslacreRequestDto request) {
        return service.deslacrar(request.getChave());
    }

    @POST
    @Path("/reiniciar")
    @Operation(summary = "Descartar as partes já enviadas (sys/unseal reset=true)")
    public ResultadoDto<SeloDto> reiniciar() {
        return service.reiniciar();
    }
}

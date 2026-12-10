package br.gov.mt.pjc.openbaolab.features.politicas.resources;

import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TesteAcessoDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TesteAcessoRequestDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TokenCriadoDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TokenRequestDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TokenResumoDto;
import br.gov.mt.pjc.openbaolab.features.politicas.services.TokenService;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/tokens")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Tokens", description = "Criar, listar, revogar e testar tokens (auth/token)")
public class TokenResource {

    @Inject
    TokenService service;

    @GET
    @Operation(summary = "Listar tokens pelos accessors")
    public ResultadoDto<List<TokenResumoDto>> listar() {
        return service.listar();
    }

    @POST
    @Operation(summary = "Criar token com políticas (auth/token/create)")
    public ResultadoDto<TokenCriadoDto> criar(@RequestBody @Valid @NotNull TokenRequestDto request) {
        return service.criar(request);
    }

    @DELETE
    @Path("/{accessor}")
    @Operation(summary = "Revogar token pelo accessor")
    public ResultadoDto<RemocaoDto> revogar(
            @Parameter(description = "Accessor do token", example = "MAralMUOEniAtofxgo0Myruc")
            @PathParam("accessor") @Pattern(regexp = "^[A-Za-z0-9.]{8,64}$", message = "Accessor inválido") String accessor) {
        return service.revogar(accessor);
    }

    @POST
    @Path("/testar")
    @Operation(summary = "Executar uma operação COM o token informado e mostrar se a política permite")
    public ResultadoDto<TesteAcessoDto> testar(@RequestBody @Valid @NotNull TesteAcessoRequestDto request) {
        return service.testar(request);
    }
}

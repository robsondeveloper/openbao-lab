package br.gov.mt.pjc.openbaolab.features.politicas.resources;

import br.gov.mt.pjc.openbaolab.features.politicas.dtos.PoliticaDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.PoliticaRequestDto;
import br.gov.mt.pjc.openbaolab.features.politicas.services.PoliticaService;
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
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/politicas")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Políticas", description = "Políticas ACL em HCL (sys/policies/acl)")
public class PoliticaResource {

    private static final String PADRAO_NOME = "^(root|default|[a-z0-9-]{3,40})$";
    private static final String NOME_INVALIDO = "Nome inválido: de 3 a 40 letras minúsculas, números ou hífen";

    @Inject
    PoliticaService service;

    @GET
    @Operation(summary = "Listar políticas")
    public ResultadoDto<List<String>> listar() {
        return service.listar();
    }

    @GET
    @Path("/{nome}")
    @Operation(summary = "Ler o HCL de uma política")
    public ResultadoDto<PoliticaDto> buscar(
            @Parameter(description = "Nome da política", example = "lab-leitor-app")
            @PathParam("nome") @Pattern(regexp = PADRAO_NOME, message = NOME_INVALIDO) String nome) {
        return service.buscar(nome);
    }

    @PUT
    @Path("/{nome}")
    @Operation(summary = "Criar ou substituir uma política")
    public ResultadoDto<PoliticaDto> salvar(
            @Parameter(description = "Nome da política", example = "lab-minha-politica")
            @PathParam("nome") @Pattern(regexp = PADRAO_NOME, message = NOME_INVALIDO) String nome,
            @RequestBody @Valid @NotNull PoliticaRequestDto request) {
        return service.salvar(nome, request.getHcl());
    }

    @DELETE
    @Path("/{nome}")
    @Operation(summary = "Apagar uma política")
    public ResultadoDto<RemocaoDto> excluir(
            @Parameter(description = "Nome da política", example = "lab-minha-politica")
            @PathParam("nome") @Pattern(regexp = PADRAO_NOME, message = NOME_INVALIDO) String nome) {
        return service.excluir(nome);
    }
}

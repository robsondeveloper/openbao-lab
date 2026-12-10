package br.gov.mt.pjc.openbaolab.features.kv.resources;

import br.gov.mt.pjc.openbaolab.features.kv.dtos.MetadadosDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.SegredoDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.SegredoRequestDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.SegredoResumoDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.VersoesRequestDto;
import br.gov.mt.pjc.openbaolab.features.kv.services.KvService;
import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/kv")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "KV v2", description = "Segredos estáticos versionados (engine secret/)")
public class KvResource {

    private static final String CAMINHO_INVALIDO = "Caminho inválido: use letras, números, . _ - separados por /";

    @Inject
    KvService service;

    @GET
    @Path("/segredos")
    @Operation(summary = "Listar segredos (LIST secret/metadata/ recursivo)")
    public ResultadoDto<List<SegredoResumoDto>> listar() {
        return service.listar();
    }

    @GET
    @Path("/segredo")
    @Operation(summary = "Ler um segredo (bao kv get)")
    public ResultadoDto<SegredoDto> buscar(
            @Parameter(description = "Caminho dentro do mount", example = "lab/app/config")
            @QueryParam("caminho") @NotBlank(message = "Informe o caminho") @Pattern(regexp = Padroes.CAMINHO_SEGREDO, message = CAMINHO_INVALIDO) String caminho,
            @Parameter(description = "Versão (vazio = a atual)", example = "1")
            @QueryParam("versao") @Min(value = 1, message = "As versões começam em 1") Integer versao) {
        return service.buscar(caminho, versao);
    }

    @PUT
    @Path("/segredo")
    @Operation(summary = "Gravar uma nova versão (bao kv put), com check-and-set opcional")
    public ResultadoDto<MetadadosDto> gravar(@RequestBody @Valid @NotNull SegredoRequestDto request) {
        return service.gravar(request);
    }

    @DELETE
    @Path("/segredo")
    @Operation(summary = "Apagar o segredo inteiro, com todas as versões (bao kv metadata delete)")
    public ResultadoDto<RemocaoDto> apagar(
            @Parameter(description = "Caminho dentro do mount", example = "lab/app/config")
            @QueryParam("caminho") @NotBlank(message = "Informe o caminho") @Pattern(regexp = Padroes.CAMINHO_SEGREDO, message = CAMINHO_INVALIDO) String caminho) {
        return service.apagar(caminho);
    }

    @GET
    @Path("/metadados")
    @Operation(summary = "Versões e configuração do segredo (bao kv metadata get)")
    public ResultadoDto<MetadadosDto> metadados(
            @Parameter(description = "Caminho dentro do mount", example = "lab/app/config")
            @QueryParam("caminho") @NotBlank(message = "Informe o caminho") @Pattern(regexp = Padroes.CAMINHO_SEGREDO, message = CAMINHO_INVALIDO) String caminho) {
        return service.metadados(caminho);
    }

    @POST
    @Path("/versoes/excluir")
    @Operation(summary = "Soft delete de versões (bao kv delete -versions)")
    public ResultadoDto<MetadadosDto> excluirVersoes(@RequestBody @Valid @NotNull VersoesRequestDto request) {
        return service.excluirVersoes(request);
    }

    @POST
    @Path("/versoes/restaurar")
    @Operation(summary = "Restaurar versões excluídas (bao kv undelete)")
    public ResultadoDto<MetadadosDto> restaurarVersoes(@RequestBody @Valid @NotNull VersoesRequestDto request) {
        return service.restaurarVersoes(request);
    }

    @POST
    @Path("/versoes/destruir")
    @Operation(summary = "Destruir versões para sempre (bao kv destroy)")
    public ResultadoDto<MetadadosDto> destruirVersoes(@RequestBody @Valid @NotNull VersoesRequestDto request) {
        return service.destruirVersoes(request);
    }
}

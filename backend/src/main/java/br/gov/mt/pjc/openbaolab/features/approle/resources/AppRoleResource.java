package br.gov.mt.pjc.openbaolab.features.approle.resources;

import br.gov.mt.pjc.openbaolab.features.approle.dtos.EmbrulhoDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.LoginDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.LoginRequestDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.PapelAppRoleDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.SecretIdGeradoDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.SecretIdRequestDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.TokenEmbrulhoRequestDto;
import br.gov.mt.pjc.openbaolab.features.approle.services.AppRoleService;
import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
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

@Path("/approle")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "AppRole", description = "Login de aplicações e response wrapping (auth/approle)")
public class AppRoleResource {

    @Inject
    AppRoleService service;

    @GET
    @Path("/papeis")
    @Operation(summary = "Papéis AppRole com role_id e limites")
    public ResultadoDto<List<PapelAppRoleDto>> listarPapeis() {
        return service.listarPapeis();
    }

    @POST
    @Path("/papeis/{nome}/secret-id")
    @Operation(summary = "Gerar secret_id, opcionalmente embrulhado (X-Vault-Wrap-TTL)")
    public ResultadoDto<SecretIdGeradoDto> gerarSecretId(
            @Parameter(description = "Nome do papel", example = "app-pagamentos")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = "Nome inválido: de 3 a 40 letras minúsculas, números ou hífen") String nome,
            @RequestBody @Valid @NotNull SecretIdRequestDto request) {
        return service.gerarSecretId(nome, request.isEmbrulhar(), request.getTtlEmbrulho());
    }

    @POST
    @Path("/embrulho/consultar")
    @Operation(summary = "Consultar um wrapping token sem abri-lo (sys/wrapping/lookup)")
    public ResultadoDto<EmbrulhoDto> consultarEmbrulho(@RequestBody @Valid @NotNull TokenEmbrulhoRequestDto request) {
        return service.consultarEmbrulho(request.getToken());
    }

    @POST
    @Path("/embrulho/abrir")
    @Operation(summary = "Abrir o embrulho — só funciona uma vez (sys/wrapping/unwrap)")
    public ResultadoDto<SecretIdGeradoDto> abrirEmbrulho(@RequestBody @Valid @NotNull TokenEmbrulhoRequestDto request) {
        return service.abrirEmbrulho(request.getToken());
    }

    @POST
    @Path("/login")
    @Operation(summary = "Login com role_id + secret_id (auth/approle/login)")
    public ResultadoDto<LoginDto> login(@RequestBody @Valid @NotNull LoginRequestDto request) {
        return service.login(request.getRoleId(), request.getSecretId());
    }
}

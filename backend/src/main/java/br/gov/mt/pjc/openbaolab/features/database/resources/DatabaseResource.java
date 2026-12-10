package br.gov.mt.pjc.openbaolab.features.database.resources;

import br.gov.mt.pjc.openbaolab.features.database.dtos.ConfiguracaoBancoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.CredencialBancoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.LeaseDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.LeaseRequestDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.RenovacaoRequestDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.TesteConexaoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.TesteConexaoRequestDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.UsuarioBancoDto;
import br.gov.mt.pjc.openbaolab.features.database.services.DatabaseService;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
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

@Path("/database")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Database", description = "Credenciais dinâmicas do PostgreSQL e leases (engine database/)")
public class DatabaseResource {

    @Inject
    DatabaseService service;

    @GET
    @Path("/configuracao")
    @Operation(summary = "Conexão e papéis configurados")
    public ResultadoDto<ConfiguracaoBancoDto> configuracao() {
        return service.configuracao();
    }

    @POST
    @Path("/papeis/{papel}/credenciais")
    @Operation(summary = "Gerar uma credencial nova (database/creds/<papel>)")
    public ResultadoDto<CredencialBancoDto> gerarCredencial(
            @Parameter(description = "Papel do banco", example = "leitura")
            @PathParam("papel") @Pattern(regexp = "^(leitura|escrita)$", message = "Papel inválido: use leitura ou escrita") String papel) {
        return service.gerarCredencial(papel);
    }

    @GET
    @Path("/leases")
    @Operation(summary = "Leases ativos das credenciais do banco")
    public ResultadoDto<List<LeaseDto>> listarLeases() {
        return service.listarLeases();
    }

    @POST
    @Path("/leases/renovar")
    @Operation(summary = "Renovar um lease (sys/leases/renew)")
    public ResultadoDto<LeaseDto> renovar(@RequestBody @Valid @NotNull RenovacaoRequestDto request) {
        return service.renovar(request.getLeaseId(), request.getIncrementoSegundos());
    }

    @POST
    @Path("/leases/revogar")
    @Operation(summary = "Revogar um lease: o usuário some do Postgres (sys/leases/revoke)")
    public ResultadoDto<RemocaoDto> revogar(@RequestBody @Valid @NotNull LeaseRequestDto request) {
        return service.revogar(request.getLeaseId());
    }

    @POST
    @Path("/testar")
    @Operation(summary = "Fazer login no Postgres com a credencial e tentar ler e escrever")
    public ResultadoDto<TesteConexaoDto> testar(@RequestBody @Valid @NotNull TesteConexaoRequestDto request) {
        return service.testar(request.getUsuario(), request.getSenha());
    }

    @GET
    @Path("/usuarios")
    @Operation(summary = "Visão do DBA: usuários temporários existentes no Postgres")
    public ResultadoDto<List<UsuarioBancoDto>> listarUsuarios() {
        return service.listarUsuarios();
    }
}

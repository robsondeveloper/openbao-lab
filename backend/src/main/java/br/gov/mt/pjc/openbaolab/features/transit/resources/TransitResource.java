package br.gov.mt.pjc.openbaolab.features.transit.resources;

import br.gov.mt.pjc.openbaolab.features.transit.dtos.AssinaturaDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.ChaveTransitDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.ChaveTransitRequestDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.CifradoDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.DecifradoDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.MensagemRequestDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.TextoCifradoRequestDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.TextoPlanoRequestDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.VerificacaoDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.VerificacaoRequestDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.VersaoMinimaRequestDto;
import br.gov.mt.pjc.openbaolab.features.transit.services.TransitService;
import br.gov.mt.pjc.openbaolab.shared.constants.Padroes;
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

@Path("/transit/chaves")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Transit", description = "Criptografia como serviço (engine transit/)")
public class TransitResource {

    private static final String NOME_INVALIDO = "Nome inválido: de 3 a 40 letras minúsculas, números ou hífen";

    @Inject
    TransitService service;

    @GET
    @Operation(summary = "Listar chaves e versões")
    public ResultadoDto<List<ChaveTransitDto>> listar() {
        return service.listar();
    }

    @POST
    @Operation(summary = "Criar chave")
    public ResultadoDto<ChaveTransitDto> criar(@RequestBody @Valid @NotNull ChaveTransitRequestDto request) {
        return service.criar(request);
    }

    @POST
    @Path("/{nome}/rotacionar")
    @Operation(summary = "Rotacionar (nova versão da chave)")
    public ResultadoDto<ChaveTransitDto> rotacionar(
            @Parameter(description = "Nome da chave", example = "lab-pagamentos")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome) {
        return service.rotacionar(nome);
    }

    @PUT
    @Path("/{nome}/versao-minima")
    @Operation(summary = "Definir a versão mínima aceita para decifrar")
    public ResultadoDto<ChaveTransitDto> definirVersaoMinima(
            @Parameter(description = "Nome da chave", example = "lab-pagamentos")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome,
            @RequestBody @Valid @NotNull VersaoMinimaRequestDto request) {
        return service.definirVersaoMinima(nome, request.getVersaoMinimaDecriptacao());
    }

    @DELETE
    @Path("/{nome}")
    @Operation(summary = "Liberar a exclusão e excluir a chave")
    public ResultadoDto<RemocaoDto> excluir(
            @Parameter(description = "Nome da chave", example = "lab-clientes")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome) {
        return service.excluir(nome);
    }

    @POST
    @Path("/{nome}/criptografar")
    @Operation(summary = "Cifrar (transit/encrypt)")
    public ResultadoDto<CifradoDto> criptografar(
            @Parameter(description = "Nome da chave", example = "lab-pagamentos")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome,
            @RequestBody @Valid @NotNull TextoPlanoRequestDto request) {
        return service.criptografar(nome, request.getTextoPlano());
    }

    @POST
    @Path("/{nome}/descriptografar")
    @Operation(summary = "Decifrar (transit/decrypt)")
    public ResultadoDto<DecifradoDto> descriptografar(
            @Parameter(description = "Nome da chave", example = "lab-pagamentos")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome,
            @RequestBody @Valid @NotNull TextoCifradoRequestDto request) {
        return service.descriptografar(nome, request.getTextoCifrado());
    }

    @POST
    @Path("/{nome}/recriptografar")
    @Operation(summary = "Recifrar com a versão mais nova, sem expor o texto (transit/rewrap)")
    public ResultadoDto<CifradoDto> recriptografar(
            @Parameter(description = "Nome da chave", example = "lab-pagamentos")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome,
            @RequestBody @Valid @NotNull TextoCifradoRequestDto request) {
        return service.recriptografar(nome, request.getTextoCifrado());
    }

    @POST
    @Path("/{nome}/assinar")
    @Operation(summary = "Assinar (transit/sign) — exige chave assimétrica")
    public ResultadoDto<AssinaturaDto> assinar(
            @Parameter(description = "Nome da chave", example = "lab-assinatura")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome,
            @RequestBody @Valid @NotNull MensagemRequestDto request) {
        return service.assinar(nome, request.getMensagem());
    }

    @POST
    @Path("/{nome}/verificar")
    @Operation(summary = "Verificar assinatura (transit/verify)")
    public ResultadoDto<VerificacaoDto> verificar(
            @Parameter(description = "Nome da chave", example = "lab-assinatura")
            @PathParam("nome") @Pattern(regexp = Padroes.NOME, message = NOME_INVALIDO) String nome,
            @RequestBody @Valid @NotNull VerificacaoRequestDto request) {
        return service.verificar(nome, request.getMensagem(), request.getAssinatura());
    }
}

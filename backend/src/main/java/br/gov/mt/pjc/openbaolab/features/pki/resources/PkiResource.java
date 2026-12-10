package br.gov.mt.pjc.openbaolab.features.pki.resources;

import br.gov.mt.pjc.openbaolab.features.pki.dtos.AutoridadeCertificadoraDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.CertificadoDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.CertificadoResumoDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.EmissaoRequestDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.PapelPkiDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.RevogacaoDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.RevogacaoRequestDto;
import br.gov.mt.pjc.openbaolab.features.pki.services.PkiService;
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

import java.util.List;

@Path("/pki")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "PKI", description = "Autoridade certificadora interna (engine pki/)")
public class PkiResource {

    @Inject
    PkiService service;

    @GET
    @Path("/ca")
    @Operation(summary = "Certificado da CA raiz do lab")
    public ResultadoDto<AutoridadeCertificadoraDto> autoridade() {
        return service.autoridade();
    }

    @GET
    @Path("/papeis")
    @Operation(summary = "Papéis (roles) que limitam o que pode ser emitido")
    public ResultadoDto<List<PapelPkiDto>> papeis() {
        return service.papeis();
    }

    @GET
    @Path("/certificados")
    @Operation(summary = "Certificados emitidos (mais recentes primeiro)")
    public ResultadoDto<List<CertificadoResumoDto>> listar() {
        return service.listar();
    }

    @POST
    @Path("/certificados")
    @Operation(summary = "Emitir certificado (pki/issue/<papel>)")
    public ResultadoDto<CertificadoDto> emitir(@RequestBody @Valid @NotNull EmissaoRequestDto request) {
        return service.emitir(request);
    }

    @POST
    @Path("/certificados/revogar")
    @Operation(summary = "Revogar certificado (pki/revoke)")
    public ResultadoDto<RevogacaoDto> revogar(@RequestBody @Valid @NotNull RevogacaoRequestDto request) {
        return service.revogar(request.getSerial());
    }
}

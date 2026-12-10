package br.gov.mt.pjc.openbaolab.features.pki.services;

import br.gov.mt.pjc.openbaolab.features.pki.dtos.AutoridadeCertificadoraDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.CertificadoDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.CertificadoResumoDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.EmissaoRequestDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.PapelPkiDto;
import br.gov.mt.pjc.openbaolab.features.pki.dtos.RevogacaoDto;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.CertificadoUtils;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Autoridade certificadora interna. Em vez de pedir certificados a um humano e renová-los uma vez
 * por ano, as aplicações pedem ao OpenBao certificados de vida curta, sempre que precisarem.
 */
@ApplicationScoped
public class PkiService {

    private static final String MOUNT = Lab.MOUNT_PKI;
    /** LIST pki/certs devolve todos os seriais: lemos no máximo estes (cada um é uma chamada). */
    private static final int LIMITE_LEITURAS = 40;
    private static final int LIMITE_LISTA = 30;

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    public ResultadoDto<AutoridadeCertificadoraDto> autoridade() {
        RespostaBao resposta = bao.exigir(RequisicaoBao.get(MOUNT + "/cert/ca").aceitar(400, 404).cli("bao read pki/cert/ca"));
        String pem = JsonUtils.texto(resposta.dados(), "certificate");
        if (!resposta.sucesso() || pem == null || pem.isBlank()) {
            throw new NotFoundException("A CA do lab ainda não existe. Use \"Reaplicar configuração do lab\" na página Início.");
        }
        X509Certificate certificado = CertificadoUtils.ler(pem);
        return registro.resultado(new AutoridadeCertificadoraDto(
                CertificadoUtils.nomeComum(certificado.getSubjectX500Principal().getName()),
                CertificadoUtils.serial(certificado),
                certificado.getNotBefore().toInstant(),
                certificado.getNotAfter().toInstant(),
                certificado.getIssuerX500Principal().getName(),
                pem));
    }

    public ResultadoDto<List<PapelPkiDto>> papeis() {
        RespostaBao lista = bao.exigir(RequisicaoBao.list(MOUNT + "/roles").aceitar(404).cli("bao list pki/roles"));
        List<PapelPkiDto> papeis = new ArrayList<>();
        for (String nome : JsonUtils.textos(lista.dados(), "keys")) {
            JsonNode dados = bao.exigir(RequisicaoBao.get(MOUNT + "/roles/" + nome).cli("bao read pki/roles/" + nome)).dados();
            papeis.add(new PapelPkiDto(
                    nome,
                    JsonUtils.textos(dados, "allowed_domains"),
                    JsonUtils.logico(dados, "allow_subdomains"),
                    JsonUtils.numero(dados, "max_ttl", 0),
                    JsonUtils.texto(dados, "key_type"),
                    (int) JsonUtils.numero(dados, "key_bits", 0)));
        }
        return registro.resultado(papeis);
    }

    public ResultadoDto<CertificadoDto> emitir(EmissaoRequestDto request) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("common_name", request.getNomeComum());
        List<String> alternativos = request.getNomesAlternativos() == null ? List.of() : request.getNomesAlternativos();
        if (!alternativos.isEmpty()) {
            corpo.put("alt_names", String.join(",", alternativos));
        }
        corpo.put("ttl", request.getTtl());
        JsonNode dados = bao.exigir(RequisicaoBao.post(MOUNT + "/issue/" + request.getPapel()).corpo(corpo)
                .cli("bao write pki/issue/" + request.getPapel() + " common_name=" + request.getNomeComum()
                        + (alternativos.isEmpty() ? "" : " alt_names=" + String.join(",", alternativos))
                        + " ttl=" + request.getTtl())).dados();
        String pem = JsonUtils.texto(dados, "certificate");
        X509Certificate certificado = CertificadoUtils.ler(pem);
        return registro.resultado(new CertificadoDto(
                JsonUtils.texto(dados, "serial_number"),
                CertificadoUtils.nomeComum(certificado.getSubjectX500Principal().getName()),
                CertificadoUtils.nomesAlternativos(certificado),
                certificado.getIssuerX500Principal().getName(),
                certificado.getNotBefore().toInstant(),
                certificado.getNotAfter().toInstant(),
                pem,
                JsonUtils.texto(dados, "private_key"),
                JsonUtils.texto(dados, "private_key_type")));
    }

    public ResultadoDto<List<CertificadoResumoDto>> listar() {
        RespostaBao lista = bao.exigir(RequisicaoBao.list(MOUNT + "/certs").aceitar(404).cli("bao list pki/certs"));
        List<String> seriais = JsonUtils.textos(lista.dados(), "keys");
        List<String> lidos = seriais.size() > LIMITE_LEITURAS ? seriais.subList(seriais.size() - LIMITE_LEITURAS, seriais.size()) : seriais;
        List<CertificadoResumoDto> certificados = new ArrayList<>();
        for (String serial : lidos) {
            RespostaBao resposta = bao.exigir(RequisicaoBao.get(MOUNT + "/cert/" + serial).aceitar(400, 404)
                    .cli("bao read pki/cert/" + serial));
            String pem = JsonUtils.texto(resposta.dados(), "certificate");
            if (!resposta.sucesso() || pem == null) {
                continue;
            }
            X509Certificate certificado = CertificadoUtils.ler(pem);
            certificados.add(new CertificadoResumoDto(
                    serial,
                    CertificadoUtils.nomeComum(certificado.getSubjectX500Principal().getName()),
                    certificado.getIssuerX500Principal().getName(),
                    certificado.getNotBefore().toInstant(),
                    certificado.getNotAfter().toInstant(),
                    JsonUtils.numero(resposta.dados(), "revocation_time", 0) > 0,
                    certificado.getBasicConstraints() >= 0));
        }
        certificados.sort(Comparator.comparing(CertificadoResumoDto::getValidoDe).reversed());
        return registro.resultado(certificados.size() > LIMITE_LISTA ? certificados.subList(0, LIMITE_LISTA) : certificados);
    }

    /** Revogar coloca o serial na CRL. Com certificados de vida curta, quase nunca é preciso. */
    public ResultadoDto<RevogacaoDto> revogar(String serial) {
        JsonNode dados = bao.exigir(RequisicaoBao.post(MOUNT + "/revoke").corpo(Map.of("serial_number", serial))
                .cli("bao write pki/revoke serial_number=" + serial)).dados();
        return registro.resultado(new RevogacaoDto(serial, JsonUtils.instante(dados, "revocation_time")));
    }
}

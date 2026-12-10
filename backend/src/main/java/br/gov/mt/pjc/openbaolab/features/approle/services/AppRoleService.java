package br.gov.mt.pjc.openbaolab.features.approle.services;

import br.gov.mt.pjc.openbaolab.features.approle.dtos.EmbrulhoDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.LoginDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.PapelAppRoleDto;
import br.gov.mt.pjc.openbaolab.features.approle.dtos.SecretIdGeradoDto;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import br.gov.mt.pjc.openbaolab.shared.util.MascaraUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AppRole: login de máquinas. role_id é público (vai na configuração da aplicação); secret_id é a
 * "senha", entregue por outro canal — de preferência embrulhada (response wrapping), para que nem
 * quem a entrega consiga lê-la e para que qualquer interceptação seja detectada.
 */
@ApplicationScoped
public class AppRoleService {

    private static final String BASE = "auth/" + Lab.AUTH_APPROLE + "/role/";
    private static final String TTL_EMBRULHO_PADRAO = "60s";

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    public ResultadoDto<List<PapelAppRoleDto>> listarPapeis() {
        RespostaBao lista = bao.exigir(RequisicaoBao.list(BASE.substring(0, BASE.length() - 1)).aceitar(404)
                .cli("bao list auth/approle/role"));
        List<PapelAppRoleDto> papeis = new ArrayList<>();
        for (String nome : JsonUtils.textos(lista.dados(), "keys")) {
            JsonNode dados = bao.exigir(RequisicaoBao.get(BASE + nome).cli("bao read auth/approle/role/" + nome)).dados();
            JsonNode roleId = bao.exigir(RequisicaoBao.get(BASE + nome + "/role-id")
                    .cli("bao read auth/approle/role/" + nome + "/role-id")).dados();
            papeis.add(new PapelAppRoleDto(
                    nome,
                    JsonUtils.texto(roleId, "role_id"),
                    JsonUtils.textos(dados, "token_policies"),
                    JsonUtils.numero(dados, "token_ttl", 0),
                    JsonUtils.numero(dados, "token_max_ttl", 0),
                    JsonUtils.numero(dados, "secret_id_ttl", 0),
                    JsonUtils.numero(dados, "secret_id_num_uses", 0)));
        }
        return registro.resultado(papeis);
    }

    /**
     * Gera um secret_id. Com embrulho, o OpenBao guarda a resposta num cubbyhole e devolve apenas um
     * wrapping token de uso único: o header X-Vault-Wrap-TTL é o que liga esse comportamento.
     */
    public ResultadoDto<SecretIdGeradoDto> gerarSecretId(String papel, boolean embrulhar, String ttlEmbrulho) {
        exigirPapel(papel);
        RequisicaoBao requisicao = RequisicaoBao.post(BASE + papel + "/secret-id");
        if (embrulhar) {
            String ttl = ttlEmbrulho == null || ttlEmbrulho.isBlank() ? TTL_EMBRULHO_PADRAO : ttlEmbrulho;
            requisicao.cabecalho("X-Vault-Wrap-TTL", ttl)
                    .cli("bao write -f -wrap-ttl=" + ttl + " auth/approle/role/" + papel + "/secret-id");
        } else {
            requisicao.cli("bao write -f auth/approle/role/" + papel + "/secret-id");
        }
        RespostaBao resposta = bao.exigir(requisicao);
        if (embrulhar) {
            return registro.resultado(new SecretIdGeradoDto(null, null, null, null, embrulho(resposta.embrulho())));
        }
        return registro.resultado(secretId(resposta.dados()));
    }

    /** Consulta o embrulho SEM abri-lo: dá para conferir de onde veio antes de usar. */
    public ResultadoDto<EmbrulhoDto> consultarEmbrulho(String token) {
        JsonNode dados = bao.exigir(RequisicaoBao.post("sys/wrapping/lookup").corpo(Map.of("token", token)).semToken()
                .cli("bao write sys/wrapping/lookup token=" + MascaraUtils.mascarar(token))).dados();
        return registro.resultado(new EmbrulhoDto(
                token,
                JsonUtils.numero(dados, "creation_ttl", 0),
                JsonUtils.instante(dados, "creation_time"),
                JsonUtils.texto(dados, "creation_path")));
    }

    /** Abre o embrulho. Funciona UMA vez: se outra pessoa abriu antes, o dono legítimo percebe. */
    public ResultadoDto<SecretIdGeradoDto> abrirEmbrulho(String token) {
        JsonNode dados = bao.exigir(RequisicaoBao.post("sys/wrapping/unwrap").tokenEmbrulho(token)
                .cli("bao unwrap " + MascaraUtils.mascarar(token))).dados();
        return registro.resultado(secretId(dados));
    }

    public ResultadoDto<LoginDto> login(String roleId, String secretId) {
        JsonNode auth = bao.exigir(RequisicaoBao.post("auth/" + Lab.AUTH_APPROLE + "/login")
                .corpo(Map.of("role_id", roleId, "secret_id", secretId))
                .semToken()
                .cli("bao write auth/approle/login role_id=" + roleId + " secret_id=" + MascaraUtils.mascarar(secretId))).auth();
        return registro.resultado(new LoginDto(
                JsonUtils.texto(auth, "client_token"),
                JsonUtils.texto(auth, "accessor"),
                JsonUtils.textos(auth, "policies"),
                JsonUtils.numero(auth, "lease_duration", 0),
                JsonUtils.logico(auth, "renewable"),
                JsonUtils.mapa(auth.path("metadata"))));
    }

    private void exigirPapel(String papel) {
        RespostaBao resposta = bao.exigir(RequisicaoBao.get(BASE + papel).aceitar(404).cli("bao read auth/approle/role/" + papel));
        if (!resposta.sucesso()) {
            throw new NotFoundException("Papel AppRole não encontrado: " + papel);
        }
    }

    private static SecretIdGeradoDto secretId(JsonNode dados) {
        return new SecretIdGeradoDto(
                JsonUtils.texto(dados, "secret_id"),
                JsonUtils.texto(dados, "secret_id_accessor"),
                JsonUtils.numero(dados, "secret_id_ttl", 0),
                JsonUtils.numero(dados, "secret_id_num_uses", 0),
                null);
    }

    private static EmbrulhoDto embrulho(JsonNode info) {
        return new EmbrulhoDto(
                JsonUtils.texto(info, "token"),
                JsonUtils.numero(info, "ttl", 0),
                JsonUtils.instante(info, "creation_time"),
                JsonUtils.texto(info, "creation_path"));
    }
}

package br.gov.mt.pjc.openbaolab.features.sistema.services;

import br.gov.mt.pjc.openbaolab.features.sistema.dtos.PassoPreparacaoDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.openbaolab.features.sistema.enums.SituacaoPassoEnum;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoException;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aplica toda a configuração do laboratório de forma idempotente: só cria o que ainda não existe.
 * Cada passo é uma chamada (ou duas) à API, exatamente como um script de "infra como código" faria
 * com a CLI ou com o provider do Terraform.
 */
@ApplicationScoped
public class PreparacaoService {

    private static final Logger LOG = Logger.getLogger(PreparacaoService.class);

    private static final String SQL_CRIAR_USUARIO =
            "CREATE ROLE \"{{name}}\" WITH LOGIN PASSWORD '{{password}}' VALID UNTIL '{{expiration}}';";

    @Inject
    OpenBaoClient bao;

    @ConfigProperty(name = "lab.postgres.url-openbao")
    String urlBancoOpenBao;

    @ConfigProperty(name = "lab.postgres.usuario")
    String usuarioBanco;

    @ConfigProperty(name = "lab.postgres.senha")
    String senhaBanco;

    public PreparacaoDto preparar() {
        List<PassoPreparacaoDto> passos = new ArrayList<>();

        JsonNode montagens = bao.exigir(RequisicaoBao.get("sys/mounts").cli("bao secrets list")).dados();
        boolean kvNovo = !montagens.has(Lab.MOUNT_KV + "/");
        passos.add(montarEngine(montagens, Lab.MOUNT_KV, "kv", Map.of("version", "2"), null,
                "Segredos estáticos versionados do lab", "bao secrets enable -path=secret -version=2 kv"));
        passos.add(montarEngine(montagens, Lab.MOUNT_TRANSIT, "transit", null, null,
                "Criptografia como serviço", "bao secrets enable transit"));
        passos.add(montarEngine(montagens, Lab.MOUNT_DATABASE, "database", null, null,
                "Credenciais dinâmicas do Postgres", "bao secrets enable database"));
        passos.add(montarEngine(montagens, Lab.MOUNT_PKI, "pki", null, Map.of("max_lease_ttl", "87600h"),
                "Autoridade certificadora do lab", "bao secrets enable -max-lease-ttl=87600h pki"));

        JsonNode autenticacoes = bao.exigir(RequisicaoBao.get("sys/auth").cli("bao auth list")).dados();
        passos.add(habilitarAppRole(autenticacoes));

        for (String politica : Lab.POLITICAS) {
            passos.add(escreverPolitica(politica));
        }

        if (kvNovo) {
            // Logo após montar um KV v2 há um instante de "upgrade" em que a escrita ainda falha
            aguardarKv();
        }
        passos.add(segredoExemplo(Lab.SEGREDO_APP, Map.of(
                "usuario_gateway", "app_pagamentos",
                "api_key", "pk_lab_51H8x0p3nBa0",
                "url_gateway", "https://pagamentos.exemplo.local/v2")));
        passos.add(segredoExemplo(Lab.SEGREDO_OUTRO, Map.of("senha_admin", "n40-d3v1a-s3r-l1d0")));
        passos.add(segredoExemplo("lab/producao/banco", Map.of("senha", "s0-pr0duc40-l3")));

        passos.add(chaveTransit(Lab.CHAVE_PAGAMENTOS, "aes256-gcm96"));
        passos.add(chaveTransit(Lab.CHAVE_ASSINATURA, "ed25519"));

        passos.add(conexaoBanco());
        passos.add(papelBanco(Lab.PAPEL_LEITURA, List.of(
                SQL_CRIAR_USUARIO,
                "GRANT SELECT ON ALL TABLES IN SCHEMA public TO \"{{name}}\";")));
        passos.add(papelBanco(Lab.PAPEL_ESCRITA, List.of(
                SQL_CRIAR_USUARIO,
                "GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO \"{{name}}\";",
                "GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO \"{{name}}\";")));

        passos.add(autoridadeCertificadora());
        passos.add(papelPki());
        passos.add(papelAppRole());

        long criados = passos.stream().filter(passo -> !SituacaoPassoEnum.JA_EXISTIA.name().equals(passo.getSituacao())).count();
        LOG.infof("Preparação do lab concluída: %d passos, %d alterados", passos.size(), criados);
        return new PreparacaoDto(passos);
    }

    /**
     * Apaga tudo o que o lab criou (desmontar uma engine apaga seus dados e revoga seus leases) e
     * prepara de novo. As partes da chave e o token raiz continuam os mesmos.
     */
    public PreparacaoDto recriar() {
        for (String montagem : Lab.MOUNTS) {
            bao.exigir(RequisicaoBao.delete("sys/mounts/" + montagem).aceitar(400, 404)
                    .cli("bao secrets disable " + montagem));
        }
        bao.exigir(RequisicaoBao.delete("sys/auth/" + Lab.AUTH_APPROLE).aceitar(400, 404)
                .cli("bao auth disable " + Lab.AUTH_APPROLE));
        for (String politica : Lab.POLITICAS) {
            bao.exigir(RequisicaoBao.delete("sys/policies/acl/" + politica).aceitar(400, 404)
                    .cli("bao policy delete " + politica));
        }
        // Tokens criados em /auth/token/create (página Políticas e tokens)
        bao.exigir(RequisicaoBao.put("sys/leases/revoke-prefix/auth/token/create").aceitar(400, 404)
                .cli("bao lease revoke -prefix auth/token/create"));
        return preparar();
    }

    private PassoPreparacaoDto montarEngine(JsonNode montagens, String caminho, String tipo, Map<String, String> opcoes,
                                            Map<String, String> configuracao, String descricao, String cli) {
        String rotulo = "Engine " + tipo + (opcoes != null ? " v" + opcoes.get("version") : "") + " em " + caminho + "/";
        if (montagens.has(caminho + "/")) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("type", tipo);
        corpo.put("description", descricao);
        if (opcoes != null) {
            corpo.put("options", opcoes);
        }
        if (configuracao != null) {
            corpo.put("config", configuracao);
        }
        bao.exigir(RequisicaoBao.post("sys/mounts/" + caminho).corpo(corpo).cli(cli));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto habilitarAppRole(JsonNode autenticacoes) {
        String rotulo = "Autenticação approle em auth/approle/";
        if (autenticacoes.has(Lab.AUTH_APPROLE + "/")) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        bao.exigir(RequisicaoBao.post("sys/auth/" + Lab.AUTH_APPROLE)
                .corpo(Map.of("type", "approle", "description", "Login de aplicações (máquinas)"))
                .cli("bao auth enable approle"));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    /** Grava a política se ela não existir ou se estiver diferente do arquivo em resources/politicas. */
    private PassoPreparacaoDto escreverPolitica(String nome) {
        String hcl = lerRecurso("politicas/" + nome + ".hcl");
        String rotulo = "Política " + nome;
        RespostaBao atual = bao.exigir(RequisicaoBao.get("sys/policies/acl/" + nome).aceitar(404)
                .cli("bao policy read " + nome));
        if (atual.sucesso() && hcl.equals(JsonUtils.texto(atual.dados(), "policy"))) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        bao.exigir(RequisicaoBao.put("sys/policies/acl/" + nome).corpo(Map.of("policy", hcl))
                .cli("bao policy write " + nome + " politicas/" + nome + ".hcl"));
        return passo(rotulo, atual.sucesso() ? SituacaoPassoEnum.ATUALIZADO : SituacaoPassoEnum.CRIADO);
    }

    private void aguardarKv() {
        for (int tentativa = 0; tentativa < 20; tentativa++) {
            RespostaBao resposta = bao.executar(RequisicaoBao.get(Lab.MOUNT_KV + "/config").silenciosa());
            if (resposta.sucesso()) {
                return;
            }
            dormir(250);
        }
    }

    private PassoPreparacaoDto segredoExemplo(String caminho, Map<String, String> dados) {
        String rotulo = "Segredo de exemplo secret/" + caminho;
        RespostaBao metadados = bao.exigir(RequisicaoBao.get(Lab.MOUNT_KV + "/metadata/" + caminho).aceitar(404)
                .cli("bao kv metadata get -mount=secret " + caminho));
        if (metadados.sucesso()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        StringBuilder cli = new StringBuilder("bao kv put -mount=secret ").append(caminho);
        dados.forEach((chave, valor) -> cli.append(' ').append(chave).append('=').append(valor));
        bao.exigir(RequisicaoBao.post(Lab.MOUNT_KV + "/data/" + caminho).corpo(Map.of("data", dados)).cli(cli.toString()));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto chaveTransit(String nome, String tipo) {
        String rotulo = "Chave Transit " + nome + " (" + tipo + ")";
        RespostaBao chave = bao.exigir(RequisicaoBao.get(Lab.MOUNT_TRANSIT + "/keys/" + nome).aceitar(404)
                .cli("bao read transit/keys/" + nome));
        if (chave.sucesso()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        bao.exigir(RequisicaoBao.post(Lab.MOUNT_TRANSIT + "/keys/" + nome).corpo(Map.of("type", tipo))
                .cli("bao write transit/keys/" + nome + " type=" + tipo));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto conexaoBanco() {
        String rotulo = "Conexão database/config/" + Lab.CONEXAO_BANCO + " (PostgreSQL)";
        RespostaBao conexao = bao.exigir(RequisicaoBao.get(Lab.MOUNT_DATABASE + "/config/" + Lab.CONEXAO_BANCO).aceitar(404)
                .cli("bao read database/config/" + Lab.CONEXAO_BANCO));
        if (conexao.sucesso()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("plugin_name", "postgresql-database-plugin");
        corpo.put("allowed_roles", String.join(",", Lab.PAPEIS_BANCO));
        corpo.put("connection_url", urlBancoOpenBao);
        corpo.put("username", usuarioBanco);
        corpo.put("password", senhaBanco);
        // O OpenBao gera o hash SCRAM e o Postgres nunca recebe a senha em texto puro
        corpo.put("password_authentication", "scram-sha-256");
        bao.exigir(RequisicaoBao.post(Lab.MOUNT_DATABASE + "/config/" + Lab.CONEXAO_BANCO).corpo(corpo)
                .cli("bao write database/config/" + Lab.CONEXAO_BANCO + " plugin_name=postgresql-database-plugin"
                        + " allowed_roles=" + String.join(",", Lab.PAPEIS_BANCO)
                        + " connection_url='" + urlBancoOpenBao + "' username=" + usuarioBanco
                        + " password=•••• password_authentication=scram-sha-256"));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto papelBanco(String papel, List<String> sqlCriacao) {
        String rotulo = "Papel database/roles/" + papel + " (TTL 2 min, máximo 10 min)";
        RespostaBao existente = bao.exigir(RequisicaoBao.get(Lab.MOUNT_DATABASE + "/roles/" + papel).aceitar(404)
                .cli("bao read database/roles/" + papel));
        if (existente.sucesso()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("db_name", Lab.CONEXAO_BANCO);
        corpo.put("creation_statements", sqlCriacao);
        corpo.put("default_ttl", "2m");
        corpo.put("max_ttl", "10m");
        bao.exigir(RequisicaoBao.post(Lab.MOUNT_DATABASE + "/roles/" + papel).corpo(corpo)
                .cli("bao write database/roles/" + papel + " db_name=" + Lab.CONEXAO_BANCO
                        + " creation_statements=@" + papel + ".sql default_ttl=2m max_ttl=10m"));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto autoridadeCertificadora() {
        String rotulo = "CA raiz \"" + Lab.CA_NOME_COMUM + "\" em pki/";
        RespostaBao emissores = bao.exigir(RequisicaoBao.list(Lab.MOUNT_PKI + "/issuers").aceitar(404)
                .cli("bao list pki/issuers"));
        if (emissores.sucesso() && !JsonUtils.textos(emissores.dados(), "keys").isEmpty()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        bao.exigir(RequisicaoBao.post(Lab.MOUNT_PKI + "/root/generate/internal")
                .corpo(Map.of("common_name", Lab.CA_NOME_COMUM, "ttl", "87600h", "issuer_name", "raiz-lab"))
                .cli("bao write pki/root/generate/internal common_name='" + Lab.CA_NOME_COMUM
                        + "' ttl=87600h issuer_name=raiz-lab"));
        String base = bao.url().replace("http://openbao:", "http://127.0.0.1:") + "/v1/" + Lab.MOUNT_PKI;
        bao.exigir(RequisicaoBao.post(Lab.MOUNT_PKI + "/config/urls")
                .corpo(Map.of("issuing_certificates", base + "/ca", "crl_distribution_points", base + "/crl"))
                .cli("bao write pki/config/urls issuing_certificates=" + base + "/ca crl_distribution_points=" + base + "/crl"));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto papelPki() {
        String rotulo = "Papel pki/roles/" + Lab.PAPEL_PKI + " (*." + Lab.DOMINIO_PKI + ", até 72 h)";
        RespostaBao existente = bao.exigir(RequisicaoBao.get(Lab.MOUNT_PKI + "/roles/" + Lab.PAPEL_PKI).aceitar(404)
                .cli("bao read pki/roles/" + Lab.PAPEL_PKI));
        if (existente.sucesso()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("allowed_domains", Lab.DOMINIO_PKI);
        corpo.put("allow_subdomains", true);
        corpo.put("max_ttl", "72h");
        corpo.put("key_type", "rsa");
        corpo.put("key_bits", 2048);
        bao.exigir(RequisicaoBao.post(Lab.MOUNT_PKI + "/roles/" + Lab.PAPEL_PKI).corpo(corpo)
                .cli("bao write pki/roles/" + Lab.PAPEL_PKI + " allowed_domains=" + Lab.DOMINIO_PKI
                        + " allow_subdomains=true max_ttl=72h key_type=rsa key_bits=2048"));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto papelAppRole() {
        String caminho = "auth/" + Lab.AUTH_APPROLE + "/role/" + Lab.PAPEL_APPROLE;
        String rotulo = "AppRole " + Lab.PAPEL_APPROLE + " (política " + Lab.POLITICA_APP_PAGAMENTOS + ")";
        RespostaBao existente = bao.exigir(RequisicaoBao.get(caminho).aceitar(404).cli("bao read " + caminho));
        if (existente.sucesso()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("token_policies", List.of(Lab.POLITICA_APP_PAGAMENTOS));
        corpo.put("token_ttl", "5m");
        corpo.put("token_max_ttl", "15m");
        corpo.put("secret_id_ttl", "10m");
        corpo.put("secret_id_num_uses", 1);
        bao.exigir(RequisicaoBao.post(caminho).corpo(corpo)
                .cli("bao write " + caminho + " token_policies=" + Lab.POLITICA_APP_PAGAMENTOS
                        + " token_ttl=5m token_max_ttl=15m secret_id_ttl=10m secret_id_num_uses=1"));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private static PassoPreparacaoDto passo(String descricao, SituacaoPassoEnum situacao) {
        return new PassoPreparacaoDto(descricao, situacao.name());
    }

    private static String lerRecurso(String caminho) {
        try (InputStream entrada = Thread.currentThread().getContextClassLoader().getResourceAsStream(caminho)) {
            if (entrada == null) {
                throw new IllegalStateException("Recurso não encontrado: " + caminho);
            }
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void dormir(long milissegundos) {
        try {
            Thread.sleep(milissegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OpenBaoException(503, List.of("Interrompido aguardando o OpenBao"), "");
        }
    }
}

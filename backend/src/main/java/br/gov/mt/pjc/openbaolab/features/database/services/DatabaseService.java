package br.gov.mt.pjc.openbaolab.features.database.services;

import br.gov.mt.pjc.openbaolab.features.database.dtos.ConexaoBancoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.ConfiguracaoBancoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.CredencialBancoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.LeaseDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.PapelBancoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.ProdutoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.TesteConexaoDto;
import br.gov.mt.pjc.openbaolab.features.database.dtos.UsuarioBancoDto;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.postgres.BancoIndisponivelException;
import br.gov.mt.pjc.openbaolab.shared.postgres.BancoLab;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Segredos dinâmicos: em vez de uma senha fixa compartilhada, cada pedido cria um usuário NOVO no
 * Postgres, com prazo de validade (lease). Quando o lease vence ou é revogado, o OpenBao apaga o usuário.
 */
@ApplicationScoped
public class DatabaseService {

    private static final String MOUNT = Lab.MOUNT_DATABASE;
    private static final String PREFIXO_LEASE = MOUNT + "/creds/";

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    @Inject
    BancoLab banco;

    public ResultadoDto<ConfiguracaoBancoDto> configuracao() {
        RespostaBao conexao = bao.exigir(RequisicaoBao.get(MOUNT + "/config/" + Lab.CONEXAO_BANCO).aceitar(404)
                .cli("bao read database/config/" + Lab.CONEXAO_BANCO));
        if (!conexao.sucesso()) {
            throw new NotFoundException("A conexão database/config/" + Lab.CONEXAO_BANCO
                    + " não existe. Use \"Reaplicar configuração do lab\" na página Início.");
        }
        JsonNode dados = conexao.dados();
        JsonNode detalhes = dados.path("connection_details");
        ConexaoBancoDto conexaoDto = new ConexaoBancoDto(
                Lab.CONEXAO_BANCO,
                JsonUtils.texto(dados, "plugin_name"),
                JsonUtils.texto(detalhes, "connection_url"),
                JsonUtils.texto(detalhes, "username"),
                JsonUtils.textos(dados, "allowed_roles"));

        RespostaBao lista = bao.exigir(RequisicaoBao.list(MOUNT + "/roles").aceitar(404).cli("bao list database/roles"));
        List<PapelBancoDto> papeis = new ArrayList<>();
        for (String papel : JsonUtils.textos(lista.dados(), "keys")) {
            JsonNode role = bao.exigir(RequisicaoBao.get(MOUNT + "/roles/" + papel).cli("bao read database/roles/" + papel)).dados();
            papeis.add(new PapelBancoDto(
                    papel,
                    JsonUtils.numero(role, "default_ttl", 0),
                    JsonUtils.numero(role, "max_ttl", 0),
                    JsonUtils.textos(role, "creation_statements")));
        }
        return registro.resultado(new ConfiguracaoBancoDto(conexaoDto, papeis));
    }

    /** Cada leitura de database/creds/<papel> cria um usuário diferente no Postgres. */
    public ResultadoDto<CredencialBancoDto> gerarCredencial(String papel) {
        RespostaBao resposta = bao.exigir(RequisicaoBao.get(MOUNT + "/creds/" + papel).cli("bao read database/creds/" + papel));
        JsonNode corpo = resposta.getCorpo();
        return registro.resultado(new CredencialBancoDto(
                papel,
                JsonUtils.texto(resposta.dados(), "username"),
                JsonUtils.texto(resposta.dados(), "password"),
                JsonUtils.texto(corpo, "lease_id"),
                JsonUtils.numero(corpo, "lease_duration", 0),
                JsonUtils.logico(corpo, "renewable"),
                Instant.now()));
    }

    public ResultadoDto<List<LeaseDto>> listarLeases() {
        List<LeaseDto> leases = new ArrayList<>();
        for (String papel : Lab.PAPEIS_BANCO) {
            RespostaBao lista = bao.exigir(RequisicaoBao.list("sys/leases/lookup/" + PREFIXO_LEASE + papel).aceitar(404)
                    .cli("bao list sys/leases/lookup/" + PREFIXO_LEASE + papel));
            for (String id : JsonUtils.textos(lista.dados(), "keys")) {
                RespostaBao lease = bao.exigir(consultaLease(PREFIXO_LEASE + papel + "/" + id).aceitar(400, 404));
                if (lease.sucesso()) {
                    leases.add(paraLease(lease.dados()));
                }
            }
        }
        leases.sort(Comparator.comparing(LeaseDto::getEmitidoEm, Comparator.nullsLast(Comparator.reverseOrder())));
        return registro.resultado(leases);
    }

    /** Estende o prazo — limitado ao max_ttl do papel, contado a partir da emissão. */
    public ResultadoDto<LeaseDto> renovar(String leaseId, int incrementoSegundos) {
        bao.exigir(RequisicaoBao.put("sys/leases/renew")
                .corpo(Map.of("lease_id", leaseId, "increment", incrementoSegundos))
                .cli("bao lease renew -increment=" + incrementoSegundos + "s " + leaseId));
        return registro.resultado(paraLease(bao.exigir(consultaLease(leaseId)).dados()));
    }

    /** Revogar = o OpenBao executa as revocation_statements (DROP ROLE) na hora. */
    public ResultadoDto<RemocaoDto> revogar(String leaseId) {
        bao.exigir(RequisicaoBao.put("sys/leases/revoke").corpo(Map.of("lease_id", leaseId))
                .cli("bao lease revoke " + leaseId));
        return registro.resultado(new RemocaoDto(leaseId, true));
    }

    /**
     * Faz login no Postgres com a credencial informada e tenta ler e escrever. Prova que o usuário
     * existe de verdade, que as permissões do papel valem e que, depois de revogado, ele some.
     */
    public ResultadoDto<TesteConexaoDto> testar(String usuario, String senha) {
        long inicio = System.nanoTime();
        try (Connection conexao = banco.conectar(usuario, senha)) {
            banco.registrar("\\c loja \"" + usuario + "\"", usuario, RegistroChamadas.duracaoMs(inicio), null);
            String atual = usuarioAtual(conexao, usuario);
            List<ProdutoDto> produtos = produtos(conexao, usuario);
            String erroEscrita = tentarEscrever(conexao, usuario);
            String mensagem = erroEscrita == null
                    ? "Conectado. INSERT permitido (desfeito com ROLLBACK)."
                    : "Conectado. INSERT negado: " + erroEscrita;
            return registro.resultado(new TesteConexaoDto(true, atual, produtos, erroEscrita == null, mensagem));
        } catch (SQLException e) {
            banco.registrar("\\c loja \"" + usuario + "\"", usuario, RegistroChamadas.duracaoMs(inicio), e.getMessage());
            return registro.resultado(new TesteConexaoDto(false, null, List.of(), null,
                    "Login recusado pelo Postgres: " + e.getMessage()));
        }
    }

    /** Visão do DBA: os usuários temporários que existem agora no Postgres. */
    public ResultadoDto<List<UsuarioBancoDto>> listarUsuarios() {
        String sql = "SELECT rolname, rolvaliduntil FROM pg_roles WHERE rolname LIKE 'v-%' ORDER BY rolname";
        long inicio = System.nanoTime();
        try (Connection conexao = banco.conectarComoAdmin();
             Statement comando = conexao.createStatement();
             ResultSet linhas = comando.executeQuery(sql)) {
            List<UsuarioBancoDto> usuarios = new ArrayList<>();
            while (linhas.next()) {
                Timestamp validoAte = linhas.getTimestamp("rolvaliduntil");
                usuarios.add(new UsuarioBancoDto(linhas.getString("rolname"), validoAte == null ? null : validoAte.toInstant()));
            }
            banco.registrar(sql, banco.usuarioAdmin(), RegistroChamadas.duracaoMs(inicio), null);
            return registro.resultado(usuarios);
        } catch (SQLException e) {
            banco.registrar(sql, banco.usuarioAdmin(), RegistroChamadas.duracaoMs(inicio), e.getMessage());
            throw new BancoIndisponivelException("Não foi possível consultar o PostgreSQL como "
                    + banco.usuarioAdmin() + ": " + e.getMessage(), e);
        }
    }

    private String usuarioAtual(Connection conexao, String usuario) throws SQLException {
        String sql = "SELECT current_user";
        long inicio = System.nanoTime();
        try (Statement comando = conexao.createStatement(); ResultSet linha = comando.executeQuery(sql)) {
            linha.next();
            banco.registrar(sql, usuario, RegistroChamadas.duracaoMs(inicio), null);
            return linha.getString(1);
        }
    }

    private List<ProdutoDto> produtos(Connection conexao, String usuario) throws SQLException {
        String sql = "SELECT id, nome, preco FROM produtos ORDER BY id";
        long inicio = System.nanoTime();
        List<ProdutoDto> produtos = new ArrayList<>();
        try (Statement comando = conexao.createStatement(); ResultSet linhas = comando.executeQuery(sql)) {
            while (linhas.next()) {
                produtos.add(new ProdutoDto(linhas.getLong("id"), linhas.getString("nome"), linhas.getBigDecimal("preco")));
            }
            banco.registrar(sql, usuario, RegistroChamadas.duracaoMs(inicio), null);
        } catch (SQLException e) {
            banco.registrar(sql, usuario, RegistroChamadas.duracaoMs(inicio), e.getMessage());
        }
        return produtos;
    }

    /** INSERT dentro de uma transação desfeita: testa a permissão sem sujar a tabela. */
    private String tentarEscrever(Connection conexao, String usuario) throws SQLException {
        String sql = "INSERT INTO produtos (nome, preco) VALUES (?, ?)  -- BEGIN ... ROLLBACK";
        long inicio = System.nanoTime();
        conexao.setAutoCommit(false);
        try (PreparedStatement comando = conexao.prepareStatement("INSERT INTO produtos (nome, preco) VALUES (?, ?)")) {
            comando.setString(1, "Teste do OpenBao Lab");
            comando.setBigDecimal(2, BigDecimal.ONE);
            comando.executeUpdate();
            banco.registrar(sql, usuario, RegistroChamadas.duracaoMs(inicio), null);
            return null;
        } catch (SQLException e) {
            banco.registrar(sql, usuario, RegistroChamadas.duracaoMs(inicio), e.getMessage());
            return e.getMessage();
        } finally {
            conexao.rollback();
        }
    }

    private static RequisicaoBao consultaLease(String leaseId) {
        return RequisicaoBao.put("sys/leases/lookup").corpo(Map.of("lease_id", leaseId)).cli("bao lease lookup " + leaseId);
    }

    private static LeaseDto paraLease(JsonNode dados) {
        String id = JsonUtils.texto(dados, "id");
        String papel = null;
        if (id != null && id.startsWith(PREFIXO_LEASE)) {
            String resto = id.substring(PREFIXO_LEASE.length());
            papel = resto.contains("/") ? resto.substring(0, resto.indexOf('/')) : resto;
        }
        return new LeaseDto(
                id,
                papel,
                JsonUtils.instante(dados, "issue_time"),
                JsonUtils.instante(dados, "expire_time"),
                JsonUtils.numero(dados, "ttl", 0),
                JsonUtils.logico(dados, "renewable"),
                JsonUtils.instante(dados, "last_renewal"));
    }
}

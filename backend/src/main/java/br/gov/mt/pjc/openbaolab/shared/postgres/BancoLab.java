package br.gov.mt.pjc.openbaolab.shared.postgres;

import br.gov.mt.pjc.openbaolab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import io.quarkus.arc.Arc;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

/**
 * Conexões JDBC com o banco "loja". Abre uma conexão nova a cada uso (sem pool) de propósito:
 * o objetivo é provar que um usuário/senha gerado pelo OpenBao consegue (ou não) fazer login.
 */
@ApplicationScoped
public class BancoLab {

    @ConfigProperty(name = "lab.postgres.jdbc-url")
    String jdbcUrl;

    @ConfigProperty(name = "lab.postgres.usuario")
    String usuarioAdmin;

    @ConfigProperty(name = "lab.postgres.senha")
    String senhaAdmin;

    @Inject
    RegistroChamadas registro;

    private final org.postgresql.Driver driver = new org.postgresql.Driver();

    public Connection conectar(String usuario, String senha) throws SQLException {
        Properties propriedades = new Properties();
        propriedades.setProperty("user", usuario);
        propriedades.setProperty("password", senha);
        propriedades.setProperty("connectTimeout", "3");
        propriedades.setProperty("ApplicationName", "openbao-lab");
        Connection conexao = driver.connect(jdbcUrl, propriedades);
        if (conexao == null) {
            throw new SQLException("URL JDBC não reconhecida: " + jdbcUrl);
        }
        return conexao;
    }

    /** Conexão do "DBA" do lab (o mesmo usuário que o OpenBao usa para criar os usuários temporários). */
    public Connection conectarComoAdmin() throws SQLException {
        return conectar(usuarioAdmin, senhaAdmin);
    }

    public String usuarioAdmin() {
        return usuarioAdmin;
    }

    /** Banco e porta, sem credenciais, para exibição: "postgres:5432/loja". */
    public String destino() {
        return jdbcUrl.replaceFirst("^jdbc:postgresql://", "");
    }

    /** Registra um comando SQL no terminal do frontend. */
    public void registrar(String sql, String usuario, double duracaoMs, String erro) {
        if (!Arc.container().requestContext().isActive()) {
            return;
        }
        registro.registrar(new ChamadaDto(ChamadaDto.ALVO_POSTGRES, sql, "SQL", destino(), null, duracaoMs,
                usuario, List.of(), null, null, erro));
    }
}

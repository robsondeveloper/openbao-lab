package br.gov.mt.pjc.openbaolab.shared.openbao;

import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Optional;

/**
 * Guarda o resultado do {@code bao operator init}: as partes da chave de deslacre e o token raiz.
 *
 * <p><strong>APENAS PARA ESTUDO.</strong> Num ambiente real, cada parte fica com uma pessoa
 * diferente (ou é cifrada com PGP no próprio init), o selo é automático (KMS/HSM/Transit) e o token
 * raiz é revogado logo depois da configuração inicial. Aqui tudo fica num arquivo para que o
 * laboratório consiga se deslacrar sozinho e mostrar as partes na página Selo.
 */
@ApplicationScoped
public class ChaveiroLab {

    private static final Logger LOG = Logger.getLogger(ChaveiroLab.class);

    @ConfigProperty(name = "lab.arquivo-init")
    String arquivo;

    /** Permite usar um token já existente (ex.: desenvolvimento local) em vez do arquivo. */
    @ConfigProperty(name = "openbao.token")
    Optional<String> tokenConfigurado;

    @Inject
    JsonMapper json;

    private volatile String tokenRaiz;
    private volatile List<String> chaves = List.of();

    @PostConstruct
    void carregar() {
        Path caminho = Path.of(arquivo);
        if (!Files.isReadable(caminho)) {
            LOG.infof("Arquivo de init %s ainda não existe (o OpenBao será inicializado se necessário)", caminho);
            return;
        }
        try {
            aplicar(json.readTree(Files.readString(caminho)));
            LOG.infof("Chaves de deslacre e token raiz carregados de %s", caminho);
        } catch (IOException e) {
            LOG.errorf(e, "Não foi possível ler %s", caminho);
        }
    }

    /** Grava a resposta do POST /v1/sys/init (permissão 600 quando o sistema de arquivos permite). */
    public synchronized void salvar(JsonNode respostaInit) {
        Path caminho = Path.of(arquivo).toAbsolutePath();
        try {
            if (caminho.getParent() != null) {
                Files.createDirectories(caminho.getParent());
            }
            Files.writeString(caminho, json.writerWithDefaultPrettyPrinter().writeValueAsString(respostaInit));
            try {
                Files.setPosixFilePermissions(caminho, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException e) {
                LOG.debug("Sistema de arquivos sem permissões POSIX");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gravar " + caminho, e);
        }
        aplicar(respostaInit);
        LOG.warnf("Resultado do init gravado em %s — APENAS PARA ESTUDO", caminho);
    }

    private void aplicar(JsonNode init) {
        this.tokenRaiz = JsonUtils.texto(init, "root_token");
        this.chaves = List.copyOf(JsonUtils.textos(init, "keys_base64"));
    }

    public String tokenRaiz() {
        return tokenConfigurado.filter(token -> !token.isBlank()).orElse(tokenRaiz);
    }

    /** Partes da chave em base64, na ordem do init. */
    public List<String> chaves() {
        return chaves;
    }

    public boolean possuiChaves() {
        return !chaves.isEmpty();
    }

    public String arquivo() {
        return arquivo;
    }
}

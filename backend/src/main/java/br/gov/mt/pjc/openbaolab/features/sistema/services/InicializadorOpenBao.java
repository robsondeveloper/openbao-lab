package br.gov.mt.pjc.openbaolab.features.sistema.services;

import br.gov.mt.pjc.openbaolab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.openbao.ChaveiroLab;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoIndisponivelException;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import br.gov.mt.pjc.openbaolab.shared.util.MascaraUtils;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Faz, na subida do backend, o que um operador faria à mão num servidor novo:
 *
 * <ol>
 *   <li>{@code bao operator init} — gera a chave raiz, divide em 5 partes (Shamir) e cria o token raiz;</li>
 *   <li>{@code bao operator unseal} três vezes — reconstrói a chave e deslacra o servidor;</li>
 *   <li>aplica a configuração do lab (engines, políticas, AppRole...).</li>
 * </ol>
 *
 * Depois de um restart do container do OpenBao ele volta SELADO: este passo 2 se repete aqui, ou o
 * aluno deslacra pela página Selo.
 */
@ApplicationScoped
public class InicializadorOpenBao {

    private static final Logger LOG = Logger.getLogger(InicializadorOpenBao.class);

    @ConfigProperty(name = "lab.inicializar")
    boolean inicializar;

    @Inject
    OpenBaoClient bao;

    @Inject
    ChaveiroLab chaveiro;

    @Inject
    PreparacaoService preparacao;

    void aoIniciar(@Observes StartupEvent evento) {
        if (!inicializar) {
            LOG.info("lab.inicializar=false: o OpenBao não será inicializado nem configurado automaticamente");
            return;
        }
        try {
            executar();
        } catch (RuntimeException e) {
            LOG.errorf(e, "Não foi possível preparar o OpenBao em %s. O backend continua no ar; "
                    + "use a página Início para tentar de novo.", bao.url());
        }
    }

    private void executar() {
        JsonNode selo = aguardarOpenBao();
        if (!JsonUtils.logico(selo, "initialized")) {
            LOG.infof("OpenBao não inicializado: executando init com %d partes e limite %d", Lab.PARTES_CHAVE, Lab.LIMITE_PARTES);
            RespostaBao init = bao.exigir(RequisicaoBao.post("sys/init").semToken()
                    .corpo(Map.of("secret_shares", Lab.PARTES_CHAVE, "secret_threshold", Lab.LIMITE_PARTES)));
            chaveiro.salvar(init.getCorpo());
            selo = bao.exigir(RequisicaoBao.get("sys/seal-status").semToken()).getCorpo();
        }
        if (JsonUtils.logico(selo, "sealed")) {
            if (!chaveiro.possuiChaves()) {
                LOG.warnf("O OpenBao está selado e não há chaves em %s. Deslacre pela CLI ou apague os volumes "
                        + "(docker compose down -v) para recomeçar.", chaveiro.arquivo());
                return;
            }
            deslacrar();
        }
        if (chaveiro.tokenRaiz() == null) {
            LOG.warn("Sem token raiz: a configuração do lab não será aplicada");
            return;
        }
        PreparacaoDto resultado = preparacao.preparar();
        LOG.infof("OpenBao pronto: %d passos de configuração verificados", resultado.getPassos().size());
    }

    private JsonNode aguardarOpenBao() {
        OpenBaoIndisponivelException ultimoErro = null;
        for (int tentativa = 1; tentativa <= 30; tentativa++) {
            try {
                return bao.exigir(RequisicaoBao.get("sys/seal-status").semToken()).getCorpo();
            } catch (OpenBaoIndisponivelException e) {
                ultimoErro = e;
                LOG.infof("Aguardando o OpenBao em %s (tentativa %d)", bao.url(), tentativa);
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupcao) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
        throw ultimoErro;
    }

    private void deslacrar() {
        List<String> chaves = chaveiro.chaves();
        for (int indice = 0; indice < Math.min(Lab.LIMITE_PARTES, chaves.size()); indice++) {
            JsonNode progresso = bao.exigir(RequisicaoBao.post("sys/unseal").semToken()
                    .corpo(Map.of("key", chaves.get(indice)))).getCorpo();
            LOG.infof("Parte %d (%s) enviada: progresso %d/%d", indice + 1, MascaraUtils.mascarar(chaves.get(indice)),
                    JsonUtils.numero(progresso, "progress", 0), JsonUtils.numero(progresso, "t", 0));
            if (!JsonUtils.logico(progresso, "sealed")) {
                break;
            }
        }
        if (!bao.aguardarAtivo(Duration.ofSeconds(20))) {
            LOG.warn("O OpenBao foi deslacrado, mas ainda não se tornou o nó ativo");
        } else {
            LOG.info("OpenBao deslacrado e ativo");
        }
    }
}

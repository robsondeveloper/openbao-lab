package br.gov.mt.pjc.openbaolab.shared.openbao;

import br.gov.mt.pjc.openbaolab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.openbaolab.shared.util.CliUtils;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import br.gov.mt.pjc.openbaolab.shared.util.MascaraUtils;
import io.quarkus.arc.Arc;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.MissingNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cliente HTTP do OpenBao. Não há SDK: a API do OpenBao é HTTP + JSON sob {@code /v1}, autenticada
 * pelo cabeçalho {@code X-Vault-Token} (o nome herdado do Vault foi mantido por compatibilidade).
 *
 * <p>Cada chamada é registrada em {@link RegistroChamadas} com o equivalente na CLI, para que o
 * frontend mostre exatamente o que foi enviado.
 */
@ApplicationScoped
public class OpenBaoClient {

    private static final Logger LOG = Logger.getLogger(OpenBaoClient.class);
    private static final int LIMITE_TEXTO = 2500;

    @ConfigProperty(name = "openbao.url")
    String url;

    @ConfigProperty(name = "openbao.timeout")
    Duration timeout;

    @Inject
    JsonMapper json;

    @Inject
    ChaveiroLab chaveiro;

    @Inject
    RegistroChamadas registro;

    private HttpClient http;

    @PostConstruct
    void inicializar() {
        http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public String url() {
        return url;
    }

    /**
     * Executa a chamada e devolve a resposta qualquer que seja o status HTTP.
     *
     * @throws OpenBaoIndisponivelException se o OpenBao não responder
     */
    public RespostaBao executar(RequisicaoBao requisicao) {
        String corpoJson = requisicao.getCorpo() == null ? null : json.writeValueAsString(requisicao.getCorpo());
        HttpRequest.Builder construtor = HttpRequest.newBuilder(URI.create(url + "/v1/" + requisicao.getCaminho()))
                .timeout(timeout)
                .header("Accept", "application/json");
        String token = requisicao.isUsarTokenRaiz() ? chaveiro.tokenRaiz() : requisicao.getToken();
        if (token != null && !token.isBlank()) {
            construtor.header("X-Vault-Token", token);
        }
        requisicao.getCabecalhos().forEach(construtor::header);
        if (corpoJson != null) {
            construtor.header("Content-Type", "application/json");
        }
        construtor.method(requisicao.getMetodo(), corpoJson == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(corpoJson));

        long inicio = System.nanoTime();
        try {
            HttpResponse<String> respostaHttp = http.send(construtor.build(), HttpResponse.BodyHandlers.ofString());
            double duracao = RegistroChamadas.duracaoMs(inicio);
            JsonNode corpo = lerJson(respostaHttp.body());
            RespostaBao resposta = new RespostaBao(respostaHttp.statusCode(), corpo, erros(corpo), duracao);
            // Status declarados como esperados (ex.: 404 = "ainda não existe") não aparecem como erro no terminal
            boolean esperado = resposta.sucesso() || requisicao.getStatusAceitos().contains(resposta.getStatus());
            registrar(requisicao, corpoJson, resposta.getStatus(), duracao, corpo,
                    esperado ? null : resposta.mensagemErro());
            LOG.debugf("%s /v1/%s -> %d (%.1f ms)", requisicao.getMetodo(), requisicao.getCaminho(), resposta.getStatus(), duracao);
            return resposta;
        } catch (IOException e) {
            registrar(requisicao, corpoJson, null, RegistroChamadas.duracaoMs(inicio), null,
                    "Sem resposta do OpenBao: " + e.getClass().getSimpleName());
            throw new OpenBaoIndisponivelException(url, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OpenBaoIndisponivelException(url, e);
        }
    }

    /**
     * Executa e exige sucesso (2xx ou um dos status aceitos na requisição).
     *
     * @throws OpenBaoException com o status e as mensagens do OpenBao
     */
    public RespostaBao exigir(RequisicaoBao requisicao) {
        RespostaBao resposta = executar(requisicao);
        if (!resposta.sucesso() && !requisicao.getStatusAceitos().contains(resposta.getStatus())) {
            throw new OpenBaoException(resposta.getStatus(), resposta.getErros(), requisicao.getCaminho());
        }
        return resposta;
    }

    /**
     * Depois do deslacre, o nó ainda precisa assumir como ativo (eleição do Raft) antes de atender.
     * Consulta {@code /v1/sys/health} até receber 200 ou estourar o prazo.
     */
    public boolean aguardarAtivo(Duration prazo) {
        long limite = System.nanoTime() + prazo.toNanos();
        while (System.nanoTime() < limite) {
            try {
                if (executar(RequisicaoBao.get("sys/health").semToken().silenciosa()).getStatus() == 200) {
                    return true;
                }
            } catch (OpenBaoIndisponivelException e) {
                LOG.debug("OpenBao ainda indisponível", e);
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    private JsonNode lerJson(String corpo) {
        if (corpo == null || corpo.isBlank()) {
            return MissingNode.getInstance();
        }
        try {
            return json.readTree(corpo);
        } catch (JacksonException e) {
            return MissingNode.getInstance();
        }
    }

    private static List<String> erros(JsonNode corpo) {
        return JsonUtils.textos(corpo, "errors").stream()
                .map(OpenBaoClient::limparErro)
                .filter(erro -> !erro.isEmpty())
                .toList();
    }

    /** "1 error occurred:\n\t* permission denied\n\n" → "permission denied". */
    private static String limparErro(String erro) {
        return erro.replaceFirst("^\\d+ errors? occurred:\\s*\\*\\s*", "")
                .replaceAll("\\s*\\n\\t\\*\\s*", "; ")
                .trim();
    }

    private void registrar(RequisicaoBao requisicao, String corpoJson, Integer status, double duracao,
                           JsonNode resposta, String erro) {
        if (!requisicao.isRegistrada() || !Arc.container().requestContext().isActive()) {
            return;
        }
        JsonNode corpo = corpoJson == null ? null : lerJson(corpoJson);
        String cli = requisicao.getCli() != null
                ? requisicao.getCli()
                : CliUtils.padrao(requisicao.getMetodo(), requisicao.getCaminho(), corpo);
        List<String> cabecalhos = new ArrayList<>();
        for (Map.Entry<String, String> cabecalho : requisicao.getCabecalhos().entrySet()) {
            cabecalhos.add(cabecalho.getKey() + ": " + cabecalho.getValue());
        }
        registro.registrar(new ChamadaDto(
                ChamadaDto.ALVO_OPENBAO,
                cli,
                requisicao.getMetodo(),
                "/v1/" + requisicao.getCaminho(),
                status,
                duracao,
                requisicao.getIdentidade(),
                cabecalhos,
                paraTexto(corpo),
                paraTexto(resposta),
                erro));
    }

    private String paraTexto(JsonNode no) {
        if (no == null || no.isMissingNode()) {
            return null;
        }
        String texto = json.writeValueAsString(MascaraUtils.mascarar(no));
        return texto.length() <= LIMITE_TEXTO ? texto : texto.substring(0, LIMITE_TEXTO) + "… (truncado)";
    }
}

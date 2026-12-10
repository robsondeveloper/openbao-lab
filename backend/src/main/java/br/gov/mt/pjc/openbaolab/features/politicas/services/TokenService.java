package br.gov.mt.pjc.openbaolab.features.politicas.services;

import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TesteAcessoDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TesteAcessoRequestDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TokenCriadoDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TokenRequestDto;
import br.gov.mt.pjc.openbaolab.features.politicas.dtos.TokenResumoDto;
import br.gov.mt.pjc.openbaolab.features.politicas.enums.OperacaoAcessoEnum;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tokens: a identidade de quem chama a API. Cada token carrega políticas, um TTL e um accessor
 * (um "apelido" que permite consultar e revogar o token sem conhecer o token em si).
 */
@ApplicationScoped
public class TokenService {

    /** Cada token listado custa uma chamada de lookup-accessor. */
    private static final int LIMITE_TOKENS = 30;

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<List<TokenResumoDto>> listar() {
        RespostaBao lista = bao.exigir(RequisicaoBao.list("auth/token/accessors").aceitar(404).cli("bao list auth/token/accessors"));
        List<String> accessors = JsonUtils.textos(lista.dados(), "keys");
        List<TokenResumoDto> tokens = new ArrayList<>();
        for (String accessor : accessors.subList(0, Math.min(LIMITE_TOKENS, accessors.size()))) {
            RespostaBao consulta = bao.exigir(RequisicaoBao.post("auth/token/lookup-accessor").corpo(Map.of("accessor", accessor))
                    .aceitar(400, 403, 404).cli("bao token lookup -accessor " + accessor));
            if (!consulta.sucesso()) {
                continue;
            }
            JsonNode dados = consulta.dados();
            tokens.add(new TokenResumoDto(
                    accessor,
                    JsonUtils.texto(dados, "display_name"),
                    JsonUtils.textos(dados, "policies"),
                    JsonUtils.numero(dados, "ttl", 0),
                    JsonUtils.instante(dados, "expire_time"),
                    JsonUtils.texto(dados, "path"),
                    JsonUtils.logico(dados, "orphan"),
                    JsonUtils.numero(dados, "num_uses", 0)));
        }
        tokens.sort(Comparator.comparing(TokenResumoDto::getExpiraEm, Comparator.nullsFirst(Comparator.reverseOrder())));
        return registro.resultado(tokens);
    }

    public ResultadoDto<TokenCriadoDto> criar(TokenRequestDto request) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("policies", request.getPoliticas());
        corpo.put("ttl", request.getTtl());
        corpo.put("display_name", request.getNomeExibicao());
        corpo.put("num_uses", request.getUsos());
        StringBuilder cli = new StringBuilder("bao token create");
        request.getPoliticas().forEach(politica -> cli.append(" -policy=").append(politica));
        cli.append(" -ttl=").append(request.getTtl())
                .append(" -display-name=").append(request.getNomeExibicao())
                .append(" -use-limit=").append(request.getUsos());
        JsonNode auth = bao.exigir(RequisicaoBao.post("auth/token/create").corpo(corpo).cli(cli.toString())).auth();
        return registro.resultado(new TokenCriadoDto(
                JsonUtils.texto(auth, "client_token"),
                JsonUtils.texto(auth, "accessor"),
                JsonUtils.textos(auth, "policies"),
                JsonUtils.numero(auth, "lease_duration", 0),
                JsonUtils.logico(auth, "renewable")));
    }

    /** Revoga pelo accessor. O token raiz do lab é protegido: sem ele o laboratório para. */
    public ResultadoDto<RemocaoDto> revogar(String accessor) {
        JsonNode raiz = bao.exigir(RequisicaoBao.get("auth/token/lookup-self").cli("bao token lookup")).dados();
        if (accessor.equals(JsonUtils.texto(raiz, "accessor"))) {
            throw new BadRequestException("Esse é o accessor do token raiz usado pelo laboratório: revogá-lo "
                    + "deixaria o backend sem acesso. Em produção, porém, é exatamente o que se faz após a configuração inicial.");
        }
        RespostaBao resposta = bao.exigir(RequisicaoBao.post("auth/token/revoke-accessor").corpo(Map.of("accessor", accessor))
                .aceitar(400).cli("bao token revoke -accessor " + accessor));
        if (!resposta.sucesso()) {
            throw new NotFoundException("Token não encontrado (accessor inválido ou já expirado): " + accessor);
        }
        return registro.resultado(new RemocaoDto(accessor, true));
    }

    /**
     * Faz a chamada COM o token informado (não com o root) e pergunta ao OpenBao quais capabilities
     * esse token tem no caminho. Um 403 aqui não é erro do lab: é a resposta que queremos ver.
     */
    public ResultadoDto<TesteAcessoDto> testar(TesteAcessoRequestDto request) {
        OperacaoAcessoEnum operacao = request.getOperacao();
        RequisicaoBao chamada = RequisicaoBao.de(operacao.getMetodo(), request.getCaminho()).token(request.getToken());
        if (operacao == OperacaoAcessoEnum.ESCREVER) {
            chamada.corpo(corpoJson(request.getCorpo()));
        }
        RespostaBao resposta = bao.executar(chamada);

        // LIST é avaliado no caminho com "/" no final: secret/metadata/lab/app/ casa com ".../app/*"
        String caminhoPolitica = operacao == OperacaoAcessoEnum.LISTAR && !request.getCaminho().endsWith("/")
                ? request.getCaminho() + "/"
                : request.getCaminho();
        RespostaBao capacidades = bao.executar(RequisicaoBao.post("sys/capabilities-self")
                .token(request.getToken())
                .corpo(Map.of("paths", List.of(caminhoPolitica)))
                .cli("bao token capabilities " + caminhoPolitica));
        List<String> lista = capacidades.sucesso()
                ? JsonUtils.textos(capacidades.dados(), caminhoPolitica)
                : List.of();

        boolean permitido = resposta.getStatus() != 403;
        String mensagem;
        if (!permitido) {
            mensagem = "Negado (403): " + resposta.mensagemErro();
        } else if (resposta.sucesso()) {
            mensagem = "Permitido (" + resposta.getStatus() + ")";
        } else {
            mensagem = "A política permitiu, mas o OpenBao respondeu " + resposta.getStatus() + ": " + resposta.mensagemErro();
        }
        JsonNode corpo = resposta.getCorpo();
        return registro.resultado(new TesteAcessoDto(permitido, resposta.getStatus(), lista, mensagem,
                corpo.isMissingNode() ? null : corpo));
    }

    private JsonNode corpoJson(String corpo) {
        if (corpo == null || corpo.isBlank()) {
            return json.createObjectNode();
        }
        try {
            JsonNode no = json.readTree(corpo);
            if (!no.isObject()) {
                throw new BadRequestException("O corpo precisa ser um objeto JSON, ex.: {\"chave\": \"valor\"}");
            }
            return no;
        } catch (JacksonException e) {
            throw new BadRequestException("O corpo não é um JSON válido: " + e.getOriginalMessage());
        }
    }
}

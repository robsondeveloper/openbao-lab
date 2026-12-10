package br.gov.mt.pjc.openbaolab.features.console.services;

import br.gov.mt.pjc.openbaolab.features.console.dtos.ConsoleDto;
import br.gov.mt.pjc.openbaolab.features.console.dtos.ConsoleRequestDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.regex.Pattern;

/** Acesso livre à API HTTP: o mesmo que curl -H "X-Vault-Token: ..." http://.../v1/<caminho>. */
@ApplicationScoped
public class ConsoleService {

    /** Operações que derrubariam ou destruiriam o laboratório: ficam para a página Selo ou para a CLI. */
    private static final Pattern BLOQUEADOS =
            Pattern.compile("^sys/(seal|unseal|init|generate-root|rekey|rotate|raw|step-down|storage)(/|\\?|$|-).*");

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<ConsoleDto> executar(ConsoleRequestDto request) {
        String caminho = request.getCaminho().trim();
        if (BLOQUEADOS.matcher(caminho).matches()) {
            throw new BadRequestException("O console do lab não executa " + caminho
                    + ": use a página Selo ou a CLI (docker exec) para operações de selo, init, rekey e afins.");
        }
        RequisicaoBao requisicao = RequisicaoBao.de(request.getMetodo(), caminho);
        if (request.getCorpo() != null && !request.getCorpo().isBlank()) {
            requisicao.corpo(corpoJson(request.getCorpo()));
        }
        if (request.getToken() != null && !request.getToken().isBlank()) {
            requisicao.token(request.getToken().trim());
        }
        RespostaBao resposta = bao.executar(requisicao);
        JsonNode corpo = resposta.getCorpo();
        return registro.resultado(new ConsoleDto(
                resposta.getStatus(),
                corpo.isMissingNode() ? null : corpo,
                resposta.sucesso() ? null : resposta.mensagemErro()));
    }

    private JsonNode corpoJson(String corpo) {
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

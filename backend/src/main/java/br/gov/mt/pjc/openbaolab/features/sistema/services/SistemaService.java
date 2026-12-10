package br.gov.mt.pjc.openbaolab.features.sistema.services;

import br.gov.mt.pjc.openbaolab.features.sistema.dtos.CredenciaisDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.DispositivoAuditoriaDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.MontagemDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.SaudeDto;
import br.gov.mt.pjc.openbaolab.features.sistema.dtos.StatusDto;
import br.gov.mt.pjc.openbaolab.features.sistema.enums.EstadoServidorEnum;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.ChaveiroLab;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoIndisponivelException;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class SistemaService {

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    @Inject
    ChaveiroLab chaveiro;

    @Inject
    PreparacaoService preparacao;

    /** Nunca falha: se o OpenBao não responder, o estado é INDISPONIVEL. */
    public ResultadoDto<SaudeDto> saude() {
        try {
            RespostaBao selo = bao.executar(RequisicaoBao.get("sys/seal-status").semToken().cli("bao status"));
            JsonNode corpo = selo.getCorpo();
            EstadoServidorEnum estado;
            if (!JsonUtils.logico(corpo, "initialized")) {
                estado = EstadoServidorEnum.NAO_INICIALIZADO;
            } else if (JsonUtils.logico(corpo, "sealed")) {
                estado = EstadoServidorEnum.SELADO;
            } else {
                estado = EstadoServidorEnum.ATIVO;
            }
            return registro.resultado(new SaudeDto(estado.name(), JsonUtils.texto(corpo, "version"), selo.getDuracaoMs()));
        } catch (OpenBaoIndisponivelException e) {
            return registro.resultado(new SaudeDto(EstadoServidorEnum.INDISPONIVEL.name(), null, 0));
        }
    }

    public ResultadoDto<StatusDto> status() {
        JsonNode selo = bao.exigir(RequisicaoBao.get("sys/seal-status").semToken().cli("bao status")).getCorpo();
        boolean inicializado = JsonUtils.logico(selo, "initialized");
        boolean selado = JsonUtils.logico(selo, "sealed");
        List<MontagemDto> montagens = new ArrayList<>();
        List<MontagemDto> autenticacoes = new ArrayList<>();
        List<DispositivoAuditoriaDto> auditorias = new ArrayList<>();
        if (inicializado && !selado) {
            montagens = montagens(bao.exigir(RequisicaoBao.get("sys/mounts").cli("bao secrets list -detailed")).dados());
            autenticacoes = montagens(bao.exigir(RequisicaoBao.get("sys/auth").cli("bao auth list -detailed")).dados());
            auditorias = auditorias(bao.exigir(RequisicaoBao.get("sys/audit").cli("bao audit list -detailed")).dados());
        }
        return registro.resultado(new StatusDto(
                inicializado,
                selado,
                JsonUtils.texto(selo, "type"),
                (int) JsonUtils.numero(selo, "t", 0),
                (int) JsonUtils.numero(selo, "n", 0),
                (int) JsonUtils.numero(selo, "progress", 0),
                JsonUtils.texto(selo, "version"),
                JsonUtils.texto(selo, "storage_type"),
                JsonUtils.texto(selo, "cluster_name"),
                montagens,
                autenticacoes,
                auditorias));
    }

    public ResultadoDto<PreparacaoDto> preparar() {
        return registro.resultado(preparacao.preparar());
    }

    public ResultadoDto<PreparacaoDto> recriar() {
        return registro.resultado(preparacao.recriar());
    }

    /** APENAS PARA ESTUDO: entrega o token raiz para o aluno usar a CLI dentro do container. */
    public ResultadoDto<CredenciaisDto> credenciais() {
        String token = chaveiro.tokenRaiz();
        if (token == null) {
            throw new NotFoundException("O token raiz ainda não existe: o OpenBao não foi inicializado por este backend.");
        }
        List<String> comandos = List.of(
                "docker exec -it -e BAO_TOKEN=" + token + " openbao-lab-openbao sh",
                "bao status",
                "bao secrets list",
                "bao kv get -mount=secret lab/app/config",
                "bao read -format=json transit/keys/lab-pagamentos",
                "bao token lookup",
                "bao policy read lab-leitor-app");
        return registro.resultado(new CredenciaisDto(token, "http://localhost:28200", comandos));
    }

    private static List<MontagemDto> montagens(JsonNode dados) {
        List<MontagemDto> lista = new ArrayList<>();
        for (Map.Entry<String, JsonNode> campo : dados.properties()) {
            JsonNode montagem = campo.getValue();
            if (!montagem.isObject()) {
                continue;
            }
            lista.add(new MontagemDto(
                    campo.getKey(),
                    JsonUtils.texto(montagem, "type"),
                    JsonUtils.texto(montagem, "description"),
                    JsonUtils.texto(montagem.path("options"), "version"),
                    JsonUtils.texto(montagem, "accessor")));
        }
        lista.sort(Comparator.comparing(MontagemDto::getCaminho));
        return lista;
    }

    private static List<DispositivoAuditoriaDto> auditorias(JsonNode dados) {
        List<DispositivoAuditoriaDto> lista = new ArrayList<>();
        for (Map.Entry<String, JsonNode> campo : dados.properties()) {
            JsonNode dispositivo = campo.getValue();
            if (!dispositivo.isObject()) {
                continue;
            }
            lista.add(new DispositivoAuditoriaDto(
                    campo.getKey(),
                    JsonUtils.texto(dispositivo, "type"),
                    JsonUtils.texto(dispositivo, "description"),
                    JsonUtils.texto(dispositivo.path("options"), "file_path")));
        }
        return lista;
    }
}

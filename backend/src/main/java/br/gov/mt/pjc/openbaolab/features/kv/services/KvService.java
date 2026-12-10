package br.gov.mt.pjc.openbaolab.features.kv.services;

import br.gov.mt.pjc.openbaolab.features.kv.dtos.MetadadosDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.SegredoDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.SegredoRequestDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.SegredoResumoDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.VersaoKvDto;
import br.gov.mt.pjc.openbaolab.features.kv.dtos.VersoesRequestDto;
import br.gov.mt.pjc.openbaolab.features.kv.enums.EstadoVersaoEnum;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.CliUtils;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * KV versão 2: segredos estáticos com histórico de versões.
 *
 * <p>Na API, cada segredo tem vários caminhos: {@code secret/data/<caminho>} (os dados),
 * {@code secret/metadata/<caminho>} (versões e configuração), {@code secret/delete|undelete|destroy/<caminho>}.
 * A CLI {@code bao kv} esconde isso: {@code bao kv get secret/x} vira GET /v1/secret/data/x.
 */
@ApplicationScoped
public class KvService {

    private static final String MOUNT = Lab.MOUNT_KV;
    private static final int PROFUNDIDADE_MAXIMA = 4;

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    public ResultadoDto<List<SegredoResumoDto>> listar() {
        List<SegredoResumoDto> segredos = new ArrayList<>();
        percorrer("", 0, segredos);
        segredos.sort(Comparator.comparing(SegredoResumoDto::getCaminho));
        return registro.resultado(segredos);
    }

    public ResultadoDto<SegredoDto> buscar(String caminho, Integer versao) {
        String consulta = versao == null ? "" : "?version=" + versao;
        RespostaBao resposta = bao.exigir(RequisicaoBao.get(MOUNT + "/data/" + caminho + consulta).aceitar(404)
                .cli("bao kv get -mount=" + MOUNT + (versao == null ? "" : " -version=" + versao) + " " + caminho));
        JsonNode metadados = resposta.dados().path("metadata");
        if (!resposta.sucesso() && !metadados.isObject()) {
            throw new NotFoundException("Segredo não encontrado: " + MOUNT + "/" + caminho
                    + (versao == null ? "" : " (versão " + versao + ")"));
        }
        // 404 COM metadados = a versão existe, mas foi excluída ou destruída
        JsonNode dados = resposta.dados().path("data");
        return registro.resultado(new SegredoDto(
                caminho,
                (int) JsonUtils.numero(metadados, "version", 0),
                dados.isObject() ? JsonUtils.mapa(dados) : null,
                JsonUtils.instante(metadados, "created_time"),
                JsonUtils.instante(metadados, "deletion_time"),
                JsonUtils.logico(metadados, "destroyed")));
    }

    public ResultadoDto<MetadadosDto> gravar(SegredoRequestDto request) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        if (request.getCas() != null) {
            corpo.put("options", Map.of("cas", request.getCas()));
        }
        corpo.put("data", request.getDados());
        String argumentos = request.getDados().entrySet().stream()
                .map(campo -> CliUtils.argumento(campo.getKey(), campo.getValue()))
                .collect(Collectors.joining(" "));
        bao.exigir(RequisicaoBao.post(MOUNT + "/data/" + request.getCaminho()).corpo(corpo)
                .cli("bao kv put -mount=" + MOUNT + (request.getCas() == null ? "" : " -cas=" + request.getCas())
                        + " " + request.getCaminho() + " " + argumentos));
        return registro.resultado(lerMetadados(request.getCaminho()));
    }

    public ResultadoDto<MetadadosDto> metadados(String caminho) {
        return registro.resultado(lerMetadados(caminho));
    }

    /** Soft delete: a versão some das leituras, mas os dados continuam guardados. */
    public ResultadoDto<MetadadosDto> excluirVersoes(VersoesRequestDto request) {
        bao.exigir(RequisicaoBao.post(MOUNT + "/delete/" + request.getCaminho())
                .corpo(Map.of("versions", request.getVersoes()))
                .cli("bao kv delete -mount=" + MOUNT + " -versions=" + juntar(request.getVersoes()) + " " + request.getCaminho()));
        return registro.resultado(lerMetadados(request.getCaminho()));
    }

    public ResultadoDto<MetadadosDto> restaurarVersoes(VersoesRequestDto request) {
        bao.exigir(RequisicaoBao.post(MOUNT + "/undelete/" + request.getCaminho())
                .corpo(Map.of("versions", request.getVersoes()))
                .cli("bao kv undelete -mount=" + MOUNT + " -versions=" + juntar(request.getVersoes()) + " " + request.getCaminho()));
        return registro.resultado(lerMetadados(request.getCaminho()));
    }

    /** Apaga os dados das versões para sempre (os metadados ficam). */
    public ResultadoDto<MetadadosDto> destruirVersoes(VersoesRequestDto request) {
        bao.exigir(RequisicaoBao.put(MOUNT + "/destroy/" + request.getCaminho())
                .corpo(Map.of("versions", request.getVersoes()))
                .cli("bao kv destroy -mount=" + MOUNT + " -versions=" + juntar(request.getVersoes()) + " " + request.getCaminho()));
        return registro.resultado(lerMetadados(request.getCaminho()));
    }

    /** Apaga metadados e todas as versões: o segredo deixa de existir. */
    public ResultadoDto<RemocaoDto> apagar(String caminho) {
        lerMetadados(caminho);
        bao.exigir(RequisicaoBao.delete(MOUNT + "/metadata/" + caminho)
                .cli("bao kv metadata delete -mount=" + MOUNT + " " + caminho));
        return registro.resultado(new RemocaoDto(caminho, true));
    }

    private void percorrer(String prefixo, int nivel, List<SegredoResumoDto> segredos) {
        RespostaBao resposta = bao.exigir(RequisicaoBao.list(MOUNT + "/metadata/" + prefixo).aceitar(404)
                .cli("bao kv list " + MOUNT + "/" + prefixo));
        for (String chave : JsonUtils.textos(resposta.dados(), "keys")) {
            if (chave.endsWith("/")) {
                if (nivel < PROFUNDIDADE_MAXIMA) {
                    percorrer(prefixo + chave, nivel + 1, segredos);
                }
            } else {
                segredos.add(resumir(lerMetadados(prefixo + chave)));
            }
        }
    }

    private MetadadosDto lerMetadados(String caminho) {
        RespostaBao resposta = bao.exigir(RequisicaoBao.get(MOUNT + "/metadata/" + caminho).aceitar(404)
                .cli("bao kv metadata get -mount=" + MOUNT + " " + caminho));
        if (!resposta.sucesso()) {
            throw new NotFoundException("Segredo não encontrado: " + MOUNT + "/" + caminho);
        }
        JsonNode dados = resposta.dados();
        List<VersaoKvDto> versoes = new ArrayList<>();
        for (Map.Entry<String, JsonNode> versao : dados.path("versions").properties()) {
            JsonNode info = versao.getValue();
            Instant excluidoEm = JsonUtils.instante(info, "deletion_time");
            boolean destruido = JsonUtils.logico(info, "destroyed");
            EstadoVersaoEnum estado = destruido ? EstadoVersaoEnum.DESTRUIDA
                    : excluidoEm != null ? EstadoVersaoEnum.EXCLUIDA : EstadoVersaoEnum.ATIVA;
            versoes.add(new VersaoKvDto(Integer.parseInt(versao.getKey()), JsonUtils.instante(info, "created_time"),
                    excluidoEm, destruido, estado.name()));
        }
        versoes.sort(Comparator.comparingInt(VersaoKvDto::getVersao).reversed());
        return new MetadadosDto(
                caminho,
                (int) JsonUtils.numero(dados, "current_version", 0),
                (int) JsonUtils.numero(dados, "oldest_version", 0),
                (int) JsonUtils.numero(dados, "max_versions", 0),
                JsonUtils.logico(dados, "cas_required"),
                JsonUtils.instante(dados, "created_time"),
                JsonUtils.instante(dados, "updated_time"),
                versoes);
    }

    private static SegredoResumoDto resumir(MetadadosDto metadados) {
        VersaoKvDto atual = metadados.getVersoes().stream()
                .filter(versao -> versao.getVersao() == metadados.getVersaoAtual())
                .findFirst()
                .orElse(null);
        return new SegredoResumoDto(
                metadados.getCaminho(),
                metadados.getVersaoAtual(),
                metadados.getVersoes().size(),
                metadados.getAtualizadoEm(),
                atual != null && EstadoVersaoEnum.EXCLUIDA.name().equals(atual.getEstado()),
                atual != null && atual.isDestruido());
    }

    private static String juntar(List<Integer> versoes) {
        return versoes.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}

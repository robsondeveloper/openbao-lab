package br.gov.mt.pjc.openbaolab.features.selo.services;

import br.gov.mt.pjc.openbaolab.features.selo.dtos.ChaveSeloDto;
import br.gov.mt.pjc.openbaolab.features.selo.dtos.SeloDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.ChaveiroLab;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import br.gov.mt.pjc.openbaolab.shared.util.MascaraUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Selo e deslacre. Selado, o OpenBao conhece apenas o armazenamento CIFRADO: a chave que decifra
 * (barrier key) está protegida pela chave raiz, que só existe em memória depois que o limite de
 * partes (3 de 5) é reunido.
 */
@ApplicationScoped
public class SeloService {

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    @Inject
    ChaveiroLab chaveiro;

    public ResultadoDto<SeloDto> consultar() {
        JsonNode selo = bao.exigir(RequisicaoBao.get("sys/seal-status").semToken().cli("bao status")).getCorpo();
        return registro.resultado(montar(selo));
    }

    /** Joga a chave raiz fora da memória. Tudo passa a responder 503 até o próximo deslacre. */
    public ResultadoDto<SeloDto> selar() {
        bao.exigir(RequisicaoBao.put("sys/seal").cli("bao operator seal"));
        return consultar();
    }

    public ResultadoDto<SeloDto> deslacrar(String chave) {
        JsonNode selo = bao.exigir(RequisicaoBao.post("sys/unseal").semToken()
                .corpo(Map.of("key", chave.trim()))
                .cli("bao operator unseal " + MascaraUtils.mascarar(chave.trim()))).getCorpo();
        if (!JsonUtils.logico(selo, "sealed")) {
            // Com Raft, o nó ainda precisa se eleger ativo; espera para a próxima tela já funcionar
            bao.aguardarAtivo(Duration.ofSeconds(15));
        }
        return registro.resultado(montar(selo));
    }

    /** Descarta as partes enviadas até agora (ex.: alguém mandou uma parte errada). */
    public ResultadoDto<SeloDto> reiniciar() {
        JsonNode selo = bao.exigir(RequisicaoBao.post("sys/unseal").semToken()
                .corpo(Map.of("reset", true))
                .cli("bao operator unseal -reset")).getCorpo();
        return registro.resultado(montar(selo));
    }

    private SeloDto montar(JsonNode selo) {
        List<ChaveSeloDto> chaves = new ArrayList<>();
        List<String> partes = chaveiro.chaves();
        for (int indice = 0; indice < partes.size(); indice++) {
            chaves.add(new ChaveSeloDto(indice + 1, partes.get(indice)));
        }
        return new SeloDto(
                JsonUtils.logico(selo, "initialized"),
                JsonUtils.logico(selo, "sealed"),
                (int) JsonUtils.numero(selo, "t", 0),
                (int) JsonUtils.numero(selo, "n", 0),
                (int) JsonUtils.numero(selo, "progress", 0),
                JsonUtils.texto(selo, "nonce"),
                chaves);
    }
}

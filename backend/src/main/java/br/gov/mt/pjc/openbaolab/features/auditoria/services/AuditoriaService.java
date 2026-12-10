package br.gov.mt.pjc.openbaolab.features.auditoria.services;

import br.gov.mt.pjc.openbaolab.features.auditoria.dtos.EventoAuditoriaDto;
import br.gov.mt.pjc.openbaolab.features.auditoria.dtos.HashAuditoriaDto;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ServiceUnavailableException;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Auditoria: o OpenBao grava cada requisição e resposta num arquivo JSON (uma linha por evento).
 * Valores sensíveis (tokens, segredos) aparecem como HMAC: dá para provar QUE um valor passou por ali
 * sem que o log revele o valor.
 */
@ApplicationScoped
public class AuditoriaService {

    /** Lemos só o fim do arquivo: o log cresce a cada chamada. */
    private static final long BYTES_FINAIS = 4L * 1024 * 1024;

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    @ConfigProperty(name = "lab.arquivo-auditoria")
    String arquivo;

    public ResultadoDto<List<EventoAuditoriaDto>> eventos(int limite, String filtro) {
        long inicio = System.nanoTime();
        Path caminho = exigirArquivo(inicio, "tail");
        List<String> linhas;
        try {
            linhas = ultimasLinhas(caminho);
        } catch (IOException e) {
            registrarLeitura("tail -c 4M " + Lab.ARQUIVO_AUDITORIA_NO_OPENBAO, inicio, e.getMessage());
            throw new ServiceUnavailableException("Não foi possível ler o log de auditoria: " + e.getMessage());
        }
        String trecho = filtro == null ? "" : filtro.trim();
        List<EventoAuditoriaDto> eventos = new ArrayList<>();
        for (int i = linhas.size() - 1; i >= 0 && eventos.size() < limite; i--) {
            EventoAuditoriaDto evento = converter(linhas.get(i));
            if (evento != null && "response".equals(evento.getTipo())
                    && (trecho.isEmpty() || (evento.getCaminho() != null && evento.getCaminho().contains(trecho)))) {
                eventos.add(evento);
            }
        }
        registrarLeitura("tail -n " + linhas.size() + " " + Lab.ARQUIVO_AUDITORIA_NO_OPENBAO
                + " | jq 'select(.type==\"response\")'" + (trecho.isEmpty() ? "" : " | grep '" + trecho + "'"), inicio, null);
        return registro.resultado(eventos);
    }

    /** Calcula o HMAC com a MESMA chave do dispositivo de auditoria e procura no log. */
    public ResultadoDto<HashAuditoriaDto> hash(String valor) {
        JsonNode dados = bao.exigir(RequisicaoBao.post("sys/audit-hash/" + Lab.AUDITORIA).corpo(Map.of("input", valor))
                .cli("bao write sys/audit-hash/" + Lab.AUDITORIA + " input=" + valor)).dados();
        String hmac = JsonUtils.texto(dados, "hash");
        long inicio = System.nanoTime();
        Path caminho = exigirArquivo(inicio, "grep");
        String comando = "grep -c '" + hmac + "' " + Lab.ARQUIVO_AUDITORIA_NO_OPENBAO;
        try (BufferedReader leitor = Files.newBufferedReader(caminho, StandardCharsets.UTF_8)) {
            long ocorrencias = leitor.lines().filter(linha -> linha.contains(hmac)).count();
            registrarLeitura(comando, inicio, null);
            return registro.resultado(new HashAuditoriaDto(valor, hmac, ocorrencias));
        } catch (IOException e) {
            registrarLeitura(comando, inicio, e.getMessage());
            throw new ServiceUnavailableException("Não foi possível ler o log de auditoria: " + e.getMessage());
        }
    }

    private Path exigirArquivo(long inicio, String comando) {
        Path caminho = Path.of(arquivo);
        if (!Files.isReadable(caminho)) {
            registrarLeitura(comando + " " + Lab.ARQUIVO_AUDITORIA_NO_OPENBAO, inicio, "Arquivo não encontrado: " + arquivo);
            throw new NotFoundException("O log de auditoria não está acessível em " + arquivo
                    + ". O backend precisa do volume openbao-auditoria montado (veja o docker-compose.yml).");
        }
        return caminho;
    }

    private List<String> ultimasLinhas(Path caminho) throws IOException {
        try (RandomAccessFile leitor = new RandomAccessFile(caminho.toFile(), "r")) {
            long tamanho = leitor.length();
            long inicio = Math.max(0, tamanho - BYTES_FINAIS);
            byte[] bytes = new byte[(int) (tamanho - inicio)];
            leitor.seek(inicio);
            leitor.readFully(bytes);
            List<String> linhas = new ArrayList<>(List.of(new String(bytes, StandardCharsets.UTF_8).split("\n")));
            if (inicio > 0 && !linhas.isEmpty()) {
                linhas.removeFirst(); // linha cortada ao meio
            }
            linhas.removeIf(String::isBlank);
            return linhas;
        }
    }

    private EventoAuditoriaDto converter(String linha) {
        JsonNode entrada;
        try {
            entrada = json.readTree(linha);
        } catch (JacksonException e) {
            return null;
        }
        JsonNode auth = entrada.path("auth");
        JsonNode requisicao = entrada.path("request");
        String tokenHmac = JsonUtils.texto(auth, "client_token");
        return new EventoAuditoriaDto(
                JsonUtils.instante(entrada, "time"),
                JsonUtils.texto(entrada, "type"),
                JsonUtils.texto(requisicao, "operation"),
                JsonUtils.texto(requisicao, "path"),
                JsonUtils.texto(auth, "display_name"),
                JsonUtils.textos(auth, "policies"),
                JsonUtils.texto(requisicao, "remote_address"),
                JsonUtils.texto(entrada, "error"),
                tokenHmac != null ? tokenHmac : JsonUtils.texto(requisicao, "client_token"),
                json.writerWithDefaultPrettyPrinter().writeValueAsString(entrada));
    }

    private void registrarLeitura(String comando, long inicio, String erro) {
        registro.registrar(new ChamadaDto(ChamadaDto.ALVO_ARQUIVO, comando, "LEITURA", arquivo, null,
                RegistroChamadas.duracaoMs(inicio), "backend (volume somente leitura)", List.of(), null, null, erro));
    }
}

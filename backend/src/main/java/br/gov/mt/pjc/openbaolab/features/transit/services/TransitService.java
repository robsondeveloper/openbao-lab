package br.gov.mt.pjc.openbaolab.features.transit.services;

import br.gov.mt.pjc.openbaolab.features.transit.dtos.AssinaturaDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.ChaveTransitDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.ChaveTransitRequestDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.CifradoDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.DecifradoDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.VerificacaoDto;
import br.gov.mt.pjc.openbaolab.features.transit.dtos.VersaoChaveDto;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Criptografia como serviço. A aplicação manda o texto, recebe o cifrado e guarda onde quiser:
 * o OpenBao não armazena nada além das chaves — que nunca saem dele.
 */
@ApplicationScoped
public class TransitService {

    private static final String MOUNT = Lab.MOUNT_TRANSIT;

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    public ResultadoDto<List<ChaveTransitDto>> listar() {
        RespostaBao lista = bao.exigir(RequisicaoBao.list(MOUNT + "/keys").aceitar(404).cli("bao list transit/keys"));
        List<ChaveTransitDto> chaves = new ArrayList<>();
        for (String nome : JsonUtils.textos(lista.dados(), "keys")) {
            chaves.add(ler(nome));
        }
        chaves.sort(Comparator.comparing(ChaveTransitDto::getNome));
        return registro.resultado(chaves);
    }

    public ResultadoDto<ChaveTransitDto> criar(ChaveTransitRequestDto request) {
        bao.exigir(RequisicaoBao.post(MOUNT + "/keys/" + request.getNome()).corpo(Map.of("type", request.getTipo()))
                .cli("bao write transit/keys/" + request.getNome() + " type=" + request.getTipo()));
        return registro.resultado(ler(request.getNome()));
    }

    /** Nova versão da chave: os próximos textos usam vN+1; os antigos continuam decifráveis. */
    public ResultadoDto<ChaveTransitDto> rotacionar(String nome) {
        exigirChave(nome);
        bao.exigir(RequisicaoBao.post(MOUNT + "/keys/" + nome + "/rotate").cli("bao write -f transit/keys/" + nome + "/rotate"));
        return registro.resultado(ler(nome));
    }

    /** Impede decifrar textos de versões antigas (ex.: após um vazamento). */
    public ResultadoDto<ChaveTransitDto> definirVersaoMinima(String nome, int versaoMinima) {
        exigirChave(nome);
        bao.exigir(RequisicaoBao.post(MOUNT + "/keys/" + nome + "/config")
                .corpo(Map.of("min_decryption_version", versaoMinima))
                .cli("bao write transit/keys/" + nome + "/config min_decryption_version=" + versaoMinima));
        return registro.resultado(ler(nome));
    }

    /** Excluir exige liberar antes (deletion_allowed): tudo o que foi cifrado com ela vira lixo. */
    public ResultadoDto<RemocaoDto> excluir(String nome) {
        exigirChave(nome);
        bao.exigir(RequisicaoBao.post(MOUNT + "/keys/" + nome + "/config")
                .corpo(Map.of("deletion_allowed", true))
                .cli("bao write transit/keys/" + nome + "/config deletion_allowed=true"));
        bao.exigir(RequisicaoBao.delete(MOUNT + "/keys/" + nome).cli("bao delete transit/keys/" + nome));
        return registro.resultado(new RemocaoDto(nome, true));
    }

    public ResultadoDto<CifradoDto> criptografar(String nome, String textoPlano) {
        String base64 = base64(textoPlano);
        JsonNode dados = bao.exigir(RequisicaoBao.post(MOUNT + "/encrypt/" + nome).corpo(Map.of("plaintext", base64))
                .cli("bao write transit/encrypt/" + nome + " plaintext=" + base64)).dados();
        return registro.resultado(new CifradoDto(JsonUtils.texto(dados, "ciphertext"),
                (int) JsonUtils.numero(dados, "key_version", 0), base64));
    }

    public ResultadoDto<DecifradoDto> descriptografar(String nome, String textoCifrado) {
        JsonNode dados = bao.exigir(RequisicaoBao.post(MOUNT + "/decrypt/" + nome).corpo(Map.of("ciphertext", textoCifrado))
                .cli("bao write transit/decrypt/" + nome + " ciphertext=" + textoCifrado)).dados();
        String base64 = JsonUtils.texto(dados, "plaintext");
        String texto = base64 == null ? "" : new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
        return registro.resultado(new DecifradoDto(texto, base64));
    }

    /** Recifra com a versão mais nova da chave sem nunca expor o texto plano. */
    public ResultadoDto<CifradoDto> recriptografar(String nome, String textoCifrado) {
        JsonNode dados = bao.exigir(RequisicaoBao.post(MOUNT + "/rewrap/" + nome).corpo(Map.of("ciphertext", textoCifrado))
                .cli("bao write transit/rewrap/" + nome + " ciphertext=" + textoCifrado)).dados();
        return registro.resultado(new CifradoDto(JsonUtils.texto(dados, "ciphertext"),
                (int) JsonUtils.numero(dados, "key_version", 0), null));
    }

    public ResultadoDto<AssinaturaDto> assinar(String nome, String mensagem) {
        String base64 = base64(mensagem);
        JsonNode dados = bao.exigir(RequisicaoBao.post(MOUNT + "/sign/" + nome).corpo(Map.of("input", base64))
                .cli("bao write transit/sign/" + nome + " input=" + base64)).dados();
        return registro.resultado(new AssinaturaDto(JsonUtils.texto(dados, "signature"),
                (int) JsonUtils.numero(dados, "key_version", 0)));
    }

    public ResultadoDto<VerificacaoDto> verificar(String nome, String mensagem, String assinatura) {
        String base64 = base64(mensagem);
        JsonNode dados = bao.exigir(RequisicaoBao.post(MOUNT + "/verify/" + nome)
                .corpo(Map.of("input", base64, "signature", assinatura))
                .cli("bao write transit/verify/" + nome + " input=" + base64 + " signature=" + assinatura)).dados();
        return registro.resultado(new VerificacaoDto(JsonUtils.logico(dados, "valid")));
    }

    private void exigirChave(String nome) {
        RespostaBao resposta = bao.exigir(RequisicaoBao.get(MOUNT + "/keys/" + nome).aceitar(404)
                .cli("bao read transit/keys/" + nome));
        if (!resposta.sucesso()) {
            throw new NotFoundException("Chave Transit não encontrada: " + nome);
        }
    }

    private ChaveTransitDto ler(String nome) {
        RespostaBao resposta = bao.exigir(RequisicaoBao.get(MOUNT + "/keys/" + nome).aceitar(404)
                .cli("bao read transit/keys/" + nome));
        if (!resposta.sucesso()) {
            throw new NotFoundException("Chave Transit não encontrada: " + nome);
        }
        JsonNode dados = resposta.dados();
        List<VersaoChaveDto> versoes = new ArrayList<>();
        for (Map.Entry<String, JsonNode> versao : dados.path("keys").properties()) {
            JsonNode valor = versao.getValue();
            // Chaves simétricas: segundos Unix. Assimétricas: objeto com creation_time e public_key.
            Instant criadaEm = valor.isObject()
                    ? JsonUtils.instante(valor, "creation_time")
                    : JsonUtils.instante(dados.path("keys"), versao.getKey());
            versoes.add(new VersaoChaveDto(Integer.parseInt(versao.getKey()), criadaEm));
        }
        versoes.sort(Comparator.comparingInt(VersaoChaveDto::getVersao));
        return new ChaveTransitDto(
                JsonUtils.texto(dados, "name"),
                JsonUtils.texto(dados, "type"),
                (int) JsonUtils.numero(dados, "latest_version", 0),
                (int) JsonUtils.numero(dados, "min_decryption_version", 0),
                (int) JsonUtils.numero(dados, "min_encryption_version", 0),
                versoes,
                JsonUtils.logico(dados, "supports_encryption"),
                JsonUtils.logico(dados, "supports_signing"),
                JsonUtils.logico(dados, "deletion_allowed"));
    }

    private static String base64(String texto) {
        return Base64.getEncoder().encodeToString(texto.getBytes(StandardCharsets.UTF_8));
    }
}

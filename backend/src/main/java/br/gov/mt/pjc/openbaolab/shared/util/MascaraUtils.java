package br.gov.mt.pjc.openbaolab.shared.util;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Esconde segredos antes de mostrá-los no terminal: tokens, senhas, secret_ids, chaves privadas e
 * partes da chave de deslacre. Boa prática que vale para qualquer log de aplicação.
 */
public final class MascaraUtils {

    private static final Set<String> CAMPOS_SENSIVEIS = Set.of(
            "client_token", "token", "root_token", "secret_id", "password", "private_key",
            "key", "keys", "keys_base64");

    /** Tokens do OpenBao: s. (service), b. (batch), r. (recovery). */
    private static final Pattern FORMATO_TOKEN = Pattern.compile("^[sbr]\\.[A-Za-z0-9]{16,}$");

    private static final int VISIVEIS = 4;

    private MascaraUtils() {
    }

    /** "s.hDmkpPSJwWpMwDDzqmjicsXd" → "s.hD••••"; valores curtos (menos de 8 caracteres) → "••••". */
    public static String mascarar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return valor;
        }
        if (valor.length() < VISIVEIS * 2) {
            return "••••";
        }
        return valor.substring(0, VISIVEIS) + "••••";
    }

    /** Cópia do JSON com os campos sensíveis mascarados (o original não é alterado). */
    public static JsonNode mascarar(JsonNode no) {
        JsonNode copia = no.deepCopy();
        mascararNo(copia);
        return copia;
    }

    private static void mascararNo(JsonNode no) {
        if (no instanceof ObjectNode objeto) {
            List<String> nomes = new ArrayList<>(objeto.propertyNames());
            for (String nome : nomes) {
                JsonNode valor = objeto.get(nome);
                if (CAMPOS_SENSIVEIS.contains(nome)) {
                    mascararCampo(objeto, nome, valor);
                } else if (valor.isString() && FORMATO_TOKEN.matcher(valor.asString()).matches()) {
                    objeto.put(nome, mascarar(valor.asString()));
                } else {
                    mascararNo(valor);
                }
            }
        } else if (no instanceof ArrayNode lista) {
            for (JsonNode item : lista.values()) {
                mascararNo(item);
            }
        }
    }

    private static void mascararCampo(ObjectNode objeto, String nome, JsonNode valor) {
        if (valor.isString()) {
            objeto.put(nome, mascarar(valor.asString()));
        } else if (valor instanceof ArrayNode lista) {
            ArrayNode mascarada = objeto.arrayNode();
            for (JsonNode item : lista.values()) {
                mascarada.add(item.isString() ? mascarar(item.asString()) : item.toString());
            }
            objeto.set(nome, mascarada);
        }
    }

    /** Valor mascarado quando a chave é sensível (para montar linhas de CLI). */
    public static String mascararSeSensivel(String chave, String valor) {
        if (CAMPOS_SENSIVEIS.contains(chave) || (valor != null && FORMATO_TOKEN.matcher(valor).matches())) {
            return mascarar(valor);
        }
        return valor;
    }
}

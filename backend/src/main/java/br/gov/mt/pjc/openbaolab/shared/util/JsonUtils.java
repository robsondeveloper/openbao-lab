package br.gov.mt.pjc.openbaolab.shared.util;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Leitura tolerante das respostas do OpenBao: campos ausentes ou nulos viram {@code null}/padrão,
 * sem exceções. O OpenBao às vezes devolve o mesmo campo como lista ou como texto separado por vírgula.
 */
public final class JsonUtils {

    private JsonUtils() {
    }

    public static String texto(JsonNode no, String campo) {
        JsonNode valor = no.path(campo);
        if (valor.isMissingNode() || valor.isNull() || valor.isContainer()) {
            return null;
        }
        return valor.asString();
    }

    public static long numero(JsonNode no, String campo, long padrao) {
        JsonNode valor = no.path(campo);
        if (valor.isNumber()) {
            return valor.asLong();
        }
        if (valor.isString()) {
            try {
                return Long.parseLong(valor.asString().trim());
            } catch (NumberFormatException e) {
                return padrao;
            }
        }
        return padrao;
    }

    public static boolean logico(JsonNode no, String campo) {
        JsonNode valor = no.path(campo);
        return valor.isBoolean() && valor.asBoolean();
    }

    /** Lista de textos a partir de um array JSON ou de um texto separado por vírgulas. */
    public static List<String> textos(JsonNode no, String campo) {
        JsonNode valor = no.path(campo);
        List<String> lista = new ArrayList<>();
        if (valor.isArray()) {
            for (JsonNode item : valor.values()) {
                if (!item.isNull() && !item.isContainer()) {
                    lista.add(item.asString());
                }
            }
        } else if (valor.isString() && !valor.asString().isBlank()) {
            Arrays.stream(valor.asString().split(","))
                    .map(String::trim)
                    .filter(parte -> !parte.isEmpty())
                    .forEach(lista::add);
        }
        return lista;
    }

    /** Objeto JSON plano → mapa de textos (valores não textuais viram JSON). */
    public static Map<String, String> mapa(JsonNode no) {
        Map<String, String> mapa = new LinkedHashMap<>();
        if (no.isObject()) {
            for (Map.Entry<String, JsonNode> campo : no.properties()) {
                JsonNode valor = campo.getValue();
                mapa.put(campo.getKey(), valor.isValueNode() ? valor.asString() : valor.toString());
            }
        }
        return mapa;
    }

    /**
     * Data do OpenBao: texto ISO-8601 ("2026-12-10T19:39:13.95Z") ou segundos Unix (número).
     * Valores vazios, zero ou o "zero time" do Go ("0001-01-01T00:00:00Z") viram null.
     */
    public static Instant instante(JsonNode no, String campo) {
        JsonNode valor = no.path(campo);
        if (valor.isNumber()) {
            long segundos = valor.asLong();
            return segundos > 0 ? Instant.ofEpochSecond(segundos) : null;
        }
        if (valor.isString()) {
            String texto = valor.asString().trim();
            if (texto.isEmpty() || texto.startsWith("0001-01-01")) {
                return null;
            }
            try {
                return Instant.parse(texto);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
        return null;
    }
}

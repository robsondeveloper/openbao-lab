package br.gov.mt.pjc.openbaolab.shared.util;

import tools.jackson.databind.JsonNode;

import java.util.Map;

/**
 * Monta a linha de comando {@code bao} equivalente a uma chamada HTTP. A CLI é apenas um cliente da
 * API: {@code bao read} faz GET, {@code bao write} faz POST/PUT, {@code bao list} faz LIST e
 * {@code bao delete} faz DELETE.
 */
public final class CliUtils {

    private CliUtils() {
    }

    /** Comando genérico para quando a chamada não tem um atalho mais amigável na CLI. */
    public static String padrao(String metodo, String caminho, JsonNode corpo) {
        String semConsulta = caminho.contains("?") ? caminho.substring(0, caminho.indexOf('?')) : caminho;
        return switch (metodo) {
            case "GET" -> "bao read " + semConsulta;
            case "LIST" -> "bao list " + semConsulta;
            case "DELETE" -> "bao delete " + semConsulta;
            default -> corpo == null || corpo.isMissingNode() || corpo.isEmpty()
                    ? "bao write -f " + semConsulta
                    : "bao write " + semConsulta + argumentos(corpo);
        };
    }

    /** " chave=valor chave2='valor com espaço'" a partir dos campos de primeiro nível do corpo. */
    public static String argumentos(JsonNode corpo) {
        StringBuilder linha = new StringBuilder();
        if (corpo == null || !corpo.isObject()) {
            return "";
        }
        for (Map.Entry<String, JsonNode> campo : corpo.properties()) {
            JsonNode valor = campo.getValue();
            String texto;
            if (valor.isArray()) {
                texto = String.join(",", JsonUtils.textos(corpo, campo.getKey()));
            } else if (valor.isValueNode()) {
                texto = valor.asString();
            } else {
                texto = valor.toString();
            }
            linha.append(' ').append(argumento(campo.getKey(), MascaraUtils.mascararSeSensivel(campo.getKey(), texto)));
        }
        return linha.toString();
    }

    /** "chave=valor", com aspas simples quando o valor tem espaços, aspas ou quebras de linha. */
    public static String argumento(String chave, String valor) {
        return chave + "=" + delimitar(valor);
    }

    public static String delimitar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "''";
        }
        String unicaLinha = valor.replace("\n", "\\n");
        boolean precisa = unicaLinha.chars().anyMatch(c -> Character.isWhitespace(c) || c == '"' || c == '\''
                || c == '$' || c == '{' || c == '}' || c == ';' || c == '\\');
        if (!precisa) {
            return unicaLinha;
        }
        return "'" + unicaLinha.replace("'", "'\\''") + "'";
    }
}

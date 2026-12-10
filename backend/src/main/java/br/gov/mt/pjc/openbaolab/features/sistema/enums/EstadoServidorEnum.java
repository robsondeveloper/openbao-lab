package br.gov.mt.pjc.openbaolab.features.sistema.enums;

import lombok.Getter;

@Getter
public enum EstadoServidorEnum {
    ATIVO("Inicializado e deslacrado: atende requisições"),
    SELADO("Inicializado, mas selado: não consegue ler o armazenamento"),
    NAO_INICIALIZADO("Ainda não passou pelo operator init"),
    INDISPONIVEL("Não respondeu");

    private final String descricao;

    EstadoServidorEnum(String descricao) {
        this.descricao = descricao;
    }
}

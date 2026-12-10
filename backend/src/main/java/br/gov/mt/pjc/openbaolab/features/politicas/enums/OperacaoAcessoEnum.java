package br.gov.mt.pjc.openbaolab.features.politicas.enums;

import lombok.Getter;

/** Operações HTTP e a capability de política que cada uma exige. */
@Getter
public enum OperacaoAcessoEnum {
    LER("GET", "read"),
    ESCREVER("POST", "create/update"),
    LISTAR("LIST", "list"),
    EXCLUIR("DELETE", "delete");

    private final String metodo;
    private final String capacidade;

    OperacaoAcessoEnum(String metodo, String capacidade) {
        this.metodo = metodo;
        this.capacidade = capacidade;
    }
}

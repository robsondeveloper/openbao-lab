package br.gov.mt.pjc.openbaolab.features.kv.enums;

import lombok.Getter;

@Getter
public enum EstadoVersaoEnum {
    ATIVA("Legível"),
    EXCLUIDA("Soft delete: oculta, mas pode ser restaurada"),
    DESTRUIDA("Dados apagados de vez; só restam os metadados");

    private final String descricao;

    EstadoVersaoEnum(String descricao) {
        this.descricao = descricao;
    }
}

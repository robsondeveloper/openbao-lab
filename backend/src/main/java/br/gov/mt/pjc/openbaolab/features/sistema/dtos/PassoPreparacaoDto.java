package br.gov.mt.pjc.openbaolab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PassoPreparacaoDto {
    private String descricao;
    /** CRIADO | JA_EXISTIA | ATUALIZADO */
    private String situacao;
}

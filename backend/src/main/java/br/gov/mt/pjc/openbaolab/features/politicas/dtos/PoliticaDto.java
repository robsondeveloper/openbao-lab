package br.gov.mt.pjc.openbaolab.features.politicas.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PoliticaDto {
    private String nome;
    private String hcl;
    /** root e default: embutidas no OpenBao, não podem ser apagadas. */
    private boolean embutida;
}

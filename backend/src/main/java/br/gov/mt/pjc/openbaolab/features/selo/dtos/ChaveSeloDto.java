package br.gov.mt.pjc.openbaolab.features.selo.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Uma das partes da chave raiz geradas no init (Shamir's Secret Sharing). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChaveSeloDto {
    private int indice;
    private String chave;
}

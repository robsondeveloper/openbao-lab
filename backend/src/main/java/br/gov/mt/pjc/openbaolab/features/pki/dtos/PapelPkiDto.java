package br.gov.mt.pjc.openbaolab.features.pki.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PapelPkiDto {
    private String nome;
    private List<String> dominiosPermitidos;
    private boolean permiteSubdominios;
    private long ttlMaximoSegundos;
    private String tipoChave;
    private int bitsChave;
}

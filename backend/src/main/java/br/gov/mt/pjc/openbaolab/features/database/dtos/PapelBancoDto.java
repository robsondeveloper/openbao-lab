package br.gov.mt.pjc.openbaolab.features.database.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PapelBancoDto {
    private String nome;
    private long ttlPadraoSegundos;
    private long ttlMaximoSegundos;
    private List<String> sqlCriacao;
}

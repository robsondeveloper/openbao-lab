package br.gov.mt.pjc.openbaolab.features.politicas.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TokenCriadoDto {
    private String token;
    private String accessor;
    private List<String> politicas;
    private long ttlSegundos;
    private boolean renovavel;
}

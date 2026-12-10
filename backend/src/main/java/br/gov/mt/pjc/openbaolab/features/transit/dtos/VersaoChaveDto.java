package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VersaoChaveDto {
    private int versao;
    private Instant criadaEm;
}

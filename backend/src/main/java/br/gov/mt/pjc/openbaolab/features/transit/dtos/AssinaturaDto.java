package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AssinaturaDto {
    private String assinatura;
    private int versaoChave;
}

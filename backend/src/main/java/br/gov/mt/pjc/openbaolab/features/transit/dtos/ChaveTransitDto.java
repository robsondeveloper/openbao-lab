package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChaveTransitDto {
    private String nome;
    private String tipo;
    private int versaoAtual;
    private int versaoMinimaDecriptacao;
    private int versaoMinimaCriptografia;
    private List<VersaoChaveDto> versoes;
    private boolean suportaCriptografia;
    private boolean suportaAssinatura;
    private boolean exclusaoPermitida;
}

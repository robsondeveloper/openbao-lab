package br.gov.mt.pjc.openbaolab.features.kv.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MetadadosDto {
    private String caminho;
    private int versaoAtual;
    private int versaoMaisAntiga;
    /** 0 = padrão da engine (10 versões). */
    private int maxVersoes;
    private boolean casObrigatorio;
    private Instant criadoEm;
    private Instant atualizadoEm;
    /** Da mais nova para a mais antiga. */
    private List<VersaoKvDto> versoes;
}

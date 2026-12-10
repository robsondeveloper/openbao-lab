package br.gov.mt.pjc.openbaolab.features.kv.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SegredoResumoDto {
    private String caminho;
    private int versaoAtual;
    private int totalVersoes;
    private Instant atualizadoEm;
    /** A versão atual sofreu soft delete. */
    private boolean excluido;
    /** A versão atual foi destruída. */
    private boolean destruido;
}

package br.gov.mt.pjc.openbaolab.features.kv.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SegredoDto {
    private String caminho;
    private int versao;
    /** null quando a versão foi excluída (soft delete) ou destruída. */
    private Map<String, String> dados;
    private Instant criadoEm;
    private Instant excluidoEm;
    private boolean destruido;
}

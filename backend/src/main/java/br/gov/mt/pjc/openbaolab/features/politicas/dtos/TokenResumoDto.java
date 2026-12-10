package br.gov.mt.pjc.openbaolab.features.politicas.dtos;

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
public class TokenResumoDto {
    private String accessor;
    private String nomeExibicao;
    private List<String> politicas;
    private long ttlSegundos;
    private Instant expiraEm;
    private String caminhoCriacao;
    private boolean orfao;
    private long usosRestantes;
}

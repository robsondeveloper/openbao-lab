package br.gov.mt.pjc.openbaolab.features.approle.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoginDto {
    private String token;
    private String accessor;
    private List<String> politicas;
    private long ttlSegundos;
    private boolean renovavel;
    private Map<String, String> metadados;
}

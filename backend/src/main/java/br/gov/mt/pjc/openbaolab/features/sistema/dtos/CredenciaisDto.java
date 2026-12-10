package br.gov.mt.pjc.openbaolab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Token raiz e comandos para usar a CLI. APENAS PARA ESTUDO. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CredenciaisDto {
    private String tokenRaiz;
    private String enderecoApi;
    private List<String> comandos;
}

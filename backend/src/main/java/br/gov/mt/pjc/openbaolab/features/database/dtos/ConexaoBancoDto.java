package br.gov.mt.pjc.openbaolab.features.database.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConexaoBancoDto {
    private String nome;
    private String plugin;
    /** Template: {{username}} e {{password}} são preenchidos pelo próprio OpenBao. */
    private String urlConexao;
    private String usuario;
    private List<String> papeisPermitidos;
}

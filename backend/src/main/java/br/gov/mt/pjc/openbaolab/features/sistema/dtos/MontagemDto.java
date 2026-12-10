package br.gov.mt.pjc.openbaolab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Uma engine de segredos ou um método de autenticação montado num caminho. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MontagemDto {
    private String caminho;
    private String tipo;
    private String descricao;
    /** Versão do KV ("1" ou "2") quando a engine é kv; null nas demais. */
    private String versao;
    private String accessor;
}

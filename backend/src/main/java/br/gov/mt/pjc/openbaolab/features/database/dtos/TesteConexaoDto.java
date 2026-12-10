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
public class TesteConexaoDto {
    private boolean conectou;
    private String usuarioAtual;
    private List<ProdutoDto> produtos;
    /** null quando nem conectou. */
    private Boolean escritaPermitida;
    private String mensagem;
}

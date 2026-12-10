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
public class ConfiguracaoBancoDto {
    private ConexaoBancoDto conexao;
    private List<PapelBancoDto> papeis;
}

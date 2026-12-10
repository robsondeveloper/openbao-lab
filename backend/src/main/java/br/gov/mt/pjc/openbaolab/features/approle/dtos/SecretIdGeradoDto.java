package br.gov.mt.pjc.openbaolab.features.approle.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SecretIdGeradoDto {
    /** null quando veio embrulhado: quem gerou não chega a ver o segredo. */
    private String secretId;
    private String accessor;
    private Long ttlSegundos;
    private Long usos;
    private EmbrulhoDto embrulho;
}

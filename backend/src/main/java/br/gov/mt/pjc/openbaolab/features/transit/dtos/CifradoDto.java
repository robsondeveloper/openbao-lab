package br.gov.mt.pjc.openbaolab.features.transit.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CifradoDto {
    /** "vault:v2:...": prefixo fixo, versão da chave usada e o texto cifrado em base64. */
    private String textoCifrado;
    private int versaoChave;
    /** O que de fato foi enviado ao OpenBao (null no rewrap, que nunca vê o texto plano). */
    private String textoPlanoBase64;
}

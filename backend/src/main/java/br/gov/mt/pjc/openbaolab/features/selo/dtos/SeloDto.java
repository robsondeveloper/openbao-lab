package br.gov.mt.pjc.openbaolab.features.selo.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SeloDto {
    private boolean inicializado;
    private boolean selado;
    /** Quantas partes bastam (threshold). */
    private int limite;
    private int totalChaves;
    /** Quantas partes já foram enviadas nesta tentativa de deslacre. */
    private int progresso;
    private String nonce;
    /** As partes geradas no init. APENAS PARA ESTUDO: num ambiente real cada uma fica com uma pessoa. */
    private List<ChaveSeloDto> chaves;
}

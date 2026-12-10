package br.gov.mt.pjc.openbaolab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StatusDto {
    private boolean inicializado;
    private boolean selado;
    private String tipoSelo;
    private int limite;
    private int totalChaves;
    private int progresso;
    private String versao;
    private String armazenamento;
    private String nomeCluster;
    private List<MontagemDto> montagens;
    private List<MontagemDto> autenticacoes;
    private List<DispositivoAuditoriaDto> auditorias;
}

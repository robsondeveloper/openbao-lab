package br.gov.mt.pjc.openbaolab.features.approle.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PapelAppRoleDto {
    private String nome;
    /** Identificador público do papel (como um "usuário"). */
    private String roleId;
    private List<String> politicas;
    private long ttlTokenSegundos;
    private long ttlMaximoTokenSegundos;
    private long ttlSecretIdSegundos;
    private long usosSecretId;
}

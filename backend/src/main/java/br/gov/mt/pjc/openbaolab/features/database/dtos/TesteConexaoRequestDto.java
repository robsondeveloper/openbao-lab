package br.gov.mt.pjc.openbaolab.features.database.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TesteConexaoRequestDto {
    @NotBlank(message = "Informe o usuário")
    @Size(max = 63, message = "O usuário deve ter no máximo 63 caracteres")
    @Schema(examples = "v-root-leitura-78Tt2Uo73qn6YOJhWuXI-1796931593")
    private String usuario;

    @NotBlank(message = "Informe a senha")
    @Size(max = 200, message = "A senha deve ter no máximo 200 caracteres")
    @Schema(examples = "5tlEZ1fHoJi0OwuSIpy-")
    private String senha;
}

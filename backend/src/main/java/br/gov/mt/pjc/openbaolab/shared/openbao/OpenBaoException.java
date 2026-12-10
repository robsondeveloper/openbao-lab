package br.gov.mt.pjc.openbaolab.shared.openbao;

import lombok.Getter;

import java.util.List;

/** O OpenBao respondeu com erro (4xx/5xx). O manipulador de exceções traduz para o frontend. */
@Getter
public class OpenBaoException extends RuntimeException {

    private final int status;
    private final List<String> erros;
    private final String caminho;

    public OpenBaoException(int status, List<String> erros, String caminho) {
        super(erros.isEmpty() ? "HTTP " + status : String.join("; ", erros));
        this.status = status;
        this.erros = erros;
        this.caminho = caminho;
    }

    /** O OpenBao responde 503 "Vault is sealed" para qualquer rota enquanto está selado. */
    public boolean selado() {
        return status == 503 && erros.stream().anyMatch(erro -> erro.toLowerCase().contains("sealed"));
    }
}

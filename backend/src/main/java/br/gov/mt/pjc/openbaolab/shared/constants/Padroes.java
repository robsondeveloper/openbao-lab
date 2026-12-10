package br.gov.mt.pjc.openbaolab.shared.constants;

/** Expressões regulares usadas na validação das entradas. */
public final class Padroes {

    private Padroes() {
    }

    /** Caminho dentro de um mount: "lab/app/config". */
    public static final String CAMINHO_SEGREDO = "^[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)*$";
    /** Nome de chave, política, papel: "lab-pagamentos". */
    public static final String NOME = "^[a-z0-9-]{3,40}$";
    /** Duração no formato do OpenBao: "30s", "15m", "1h". */
    public static final String DURACAO = "^[0-9]{1,5}[smh]$";
    /** Campo de um segredo KV. */
    public static final String CAMPO_SEGREDO = "^[A-Za-z0-9_.-]{1,60}$";
}

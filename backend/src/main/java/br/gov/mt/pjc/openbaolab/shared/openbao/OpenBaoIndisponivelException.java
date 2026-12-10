package br.gov.mt.pjc.openbaolab.shared.openbao;

/** Não houve resposta: OpenBao parado, endereço errado ou timeout. */
public class OpenBaoIndisponivelException extends RuntimeException {

    public OpenBaoIndisponivelException(String url, Throwable causa) {
        super("Não foi possível comunicar com o OpenBao em " + url + ". Ele está em execução?", causa);
    }
}

package br.gov.mt.pjc.openbaolab.shared.postgres;

/** O backend não conseguiu falar com o Postgres usando o usuário administrador do lab. */
public class BancoIndisponivelException extends RuntimeException {

    public BancoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}

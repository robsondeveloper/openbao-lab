package br.gov.mt.pjc.openbaolab.shared.openbao;

import br.gov.mt.pjc.openbaolab.shared.util.MascaraUtils;
import lombok.Getter;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Descreve uma chamada à API do OpenBao. Por padrão usa o token raiz do laboratório.
 *
 * <pre>{@code
 * RequisicaoBao.post("transit/encrypt/lab-pagamentos")
 *         .corpo(Map.of("plaintext", base64))
 *         .cli("bao write transit/encrypt/lab-pagamentos plaintext=...");
 * }</pre>
 */
@Getter
public class RequisicaoBao {

    public static final String IDENTIDADE_RAIZ = "root";
    public static final String IDENTIDADE_ANONIMA = "sem token";

    private final String metodo;
    /** Caminho relativo a /v1, ex.: "secret/data/lab/app/config". */
    private final String caminho;
    private Object corpo;
    private String cli;
    private boolean usarTokenRaiz = true;
    private String token;
    private String identidade = IDENTIDADE_RAIZ;
    private final Map<String, String> cabecalhos = new LinkedHashMap<>();
    private final Set<Integer> statusAceitos = new HashSet<>();
    private boolean registrada = true;

    private RequisicaoBao(String metodo, String caminho) {
        this.metodo = metodo;
        this.caminho = caminho;
    }

    public static RequisicaoBao get(String caminho) {
        return new RequisicaoBao("GET", caminho);
    }

    public static RequisicaoBao post(String caminho) {
        return new RequisicaoBao("POST", caminho);
    }

    public static RequisicaoBao put(String caminho) {
        return new RequisicaoBao("PUT", caminho);
    }

    public static RequisicaoBao delete(String caminho) {
        return new RequisicaoBao("DELETE", caminho);
    }

    /** LIST é um verbo HTTP próprio do OpenBao (equivale a GET com ?list=true). */
    public static RequisicaoBao list(String caminho) {
        return new RequisicaoBao("LIST", caminho);
    }

    public static RequisicaoBao de(String metodo, String caminho) {
        return new RequisicaoBao(metodo, caminho);
    }

    public RequisicaoBao corpo(Object corpo) {
        this.corpo = corpo;
        return this;
    }

    public RequisicaoBao cli(String cli) {
        this.cli = cli;
        return this;
    }

    /** Envia a chamada com outro token (o de uma aplicação, de um teste de política...). */
    public RequisicaoBao token(String outroToken) {
        this.usarTokenRaiz = false;
        this.token = outroToken;
        this.identidade = "token " + MascaraUtils.mascarar(outroToken);
        return this;
    }

    /** Envia a chamada com um wrapping token (response wrapping). */
    public RequisicaoBao tokenEmbrulho(String tokenEmbrulho) {
        token(tokenEmbrulho);
        this.identidade = "wrapping token " + MascaraUtils.mascarar(tokenEmbrulho);
        return this;
    }

    /** Chamadas que não exigem autenticação (status do selo, deslacre, login). */
    public RequisicaoBao semToken() {
        this.usarTokenRaiz = false;
        this.token = null;
        this.identidade = IDENTIDADE_ANONIMA;
        return this;
    }

    public RequisicaoBao cabecalho(String nome, String valor) {
        cabecalhos.put(nome, valor);
        return this;
    }

    /** Não aparece no terminal (ex.: espera em laço pelo nó ativo). */
    public RequisicaoBao silenciosa() {
        this.registrada = false;
        return this;
    }

    /** Status de erro que fazem parte do fluxo normal (ex.: 404 para "ainda não existe"). */
    public RequisicaoBao aceitar(int... status) {
        for (int codigo : status) {
            statusAceitos.add(codigo);
        }
        return this;
    }
}

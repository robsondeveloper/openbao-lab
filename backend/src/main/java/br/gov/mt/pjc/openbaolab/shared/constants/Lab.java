package br.gov.mt.pjc.openbaolab.shared.constants;

import java.util.List;

/**
 * Nomes de tudo o que o laboratório cria no OpenBao. Centralizados aqui para que a preparação,
 * os services e os testes usem exatamente os mesmos caminhos.
 */
public final class Lab {

    private Lab() {
    }

    // Engines de segredos (mounts)
    public static final String MOUNT_KV = "secret";
    public static final String MOUNT_TRANSIT = "transit";
    public static final String MOUNT_DATABASE = "database";
    public static final String MOUNT_PKI = "pki";
    public static final List<String> MOUNTS = List.of(MOUNT_KV, MOUNT_TRANSIT, MOUNT_DATABASE, MOUNT_PKI);

    // Métodos de autenticação
    public static final String AUTH_APPROLE = "approle";

    // Dispositivo de auditoria declarado em openbao/openbao.hcl
    public static final String AUDITORIA = "arquivo";
    public static final String ARQUIVO_AUDITORIA_NO_OPENBAO = "/openbao/logs/audit.log";

    // Shamir: 5 partes, 3 bastam para deslacrar
    public static final int PARTES_CHAVE = 5;
    public static final int LIMITE_PARTES = 3;

    // KV
    public static final String SEGREDO_APP = "lab/app/config";
    public static final String SEGREDO_OUTRO = "lab/outro/segredo";

    // Transit
    public static final String CHAVE_PAGAMENTOS = "lab-pagamentos";
    public static final String CHAVE_ASSINATURA = "lab-assinatura";

    // Database
    public static final String CONEXAO_BANCO = "loja";
    public static final String PAPEL_LEITURA = "leitura";
    public static final String PAPEL_ESCRITA = "escrita";
    public static final List<String> PAPEIS_BANCO = List.of(PAPEL_LEITURA, PAPEL_ESCRITA);

    // PKI
    public static final String CA_NOME_COMUM = "OpenBao Lab Root CA";
    public static final String PAPEL_PKI = "lab-local";
    public static final String DOMINIO_PKI = "lab.local";

    // Políticas
    public static final String POLITICA_LEITOR_APP = "lab-leitor-app";
    public static final String POLITICA_APP_PAGAMENTOS = "lab-app-pagamentos";
    public static final String POLITICA_ADMIN_KV = "lab-admin-kv";
    public static final List<String> POLITICAS = List.of(POLITICA_LEITOR_APP, POLITICA_APP_PAGAMENTOS, POLITICA_ADMIN_KV);
    public static final List<String> POLITICAS_EMBUTIDAS = List.of("root", "default");

    // AppRole
    public static final String PAPEL_APPROLE = "app-pagamentos";
}

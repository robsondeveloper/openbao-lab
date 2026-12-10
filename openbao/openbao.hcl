# ---------------------------------------------------------------------------
# OpenBao Lab — configuração do servidor
#
# Este é um servidor de verdade (NÃO o modo "-dev"): os dados ficam em disco,
# o servidor nasce SELADO e precisa ser inicializado e deslacrado. Quem faz isso
# na primeira subida é o backend (veja InicializadorOpenBao.java).
#
# Documentação: https://openbao.org/docs/configuration/
# ---------------------------------------------------------------------------

# Interface web nativa do OpenBao em http://localhost:28200/ui
ui = true

# Endereço que este nó anuncia para clientes e para outros nós do cluster.
api_addr     = "http://127.0.0.1:28200"
cluster_addr = "http://127.0.0.1:28201"

log_level = "info"

# Porta fora do padrão (8200) para não conflitar com outros containers.
# TLS desligado APENAS porque é um laboratório local: em produção, sempre TLS.
listener "tcp" {
  address         = "0.0.0.0:28200"
  cluster_address = "0.0.0.0:28201"
  tls_disable     = true
}

# Armazenamento integrado (Raft). Mesmo com um único nó, é o backend recomendado:
# o "file" foi descontinuado no OpenBao 2.7. Tudo o que é gravado aqui sai
# criptografado pela chave do barreira (barrier) — por isso o servidor precisa
# ser deslacrado para ler qualquer coisa.
# O diretório /openbao/file já existe na imagem com o dono certo (usuário openbao).
storage "raft" {
  path    = "/openbao/file"
  node_id = "openbao-lab-1"
}

# Dispositivo de auditoria declarativo. Desde o OpenBao 2.3.2 não é possível
# habilitar auditoria pela API (poderia criar arquivos em qualquer lugar do host):
# ela é configurada aqui. Cada requisição e resposta vira uma linha JSON, com os
# valores sensíveis trocados por HMAC-SHA256.
# mode 0644 permite que o backend (outro usuário, outro container) leia o arquivo.
audit "file" "arquivo" {
  description = "Log de auditoria do OpenBao Lab"
  options {
    file_path = "/openbao/logs/audit.log"
    mode      = "0644"
  }
}

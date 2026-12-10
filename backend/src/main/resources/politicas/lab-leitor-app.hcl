# Política lab-leitor-app
# Só LÊ os segredos da aplicação. Todo o resto é negado (deny by default).

# No KV v2 os DADOS ficam em secret/data/... (a CLI "bao kv get" esconde esse "data/")
path "secret/data/lab/app/*" {
  capabilities = ["read"]
}

# ...e a listagem e as versões ficam em secret/metadata/...
path "secret/metadata/lab/app/*" {
  capabilities = ["read", "list"]
}

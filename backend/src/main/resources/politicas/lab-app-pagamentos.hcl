# Política lab-app-pagamentos — o que a aplicação de pagamentos (AppRole app-pagamentos) pode fazer.

# Ler a configuração da aplicação
path "secret/data/lab/app/*" {
  capabilities = ["read"]
}

# Criptografia como serviço: cifra e decifra com a chave lab-pagamentos,
# mas nunca lê, exporta ou rotaciona a chave (isso é tarefa do time de segurança).
path "transit/encrypt/lab-pagamentos" {
  capabilities = ["update"]
}

path "transit/decrypt/lab-pagamentos" {
  capabilities = ["update"]
}

# Pede credenciais temporárias de LEITURA no banco "loja"
path "database/creds/leitura" {
  capabilities = ["read"]
}

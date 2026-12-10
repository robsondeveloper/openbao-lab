# Política lab-admin-kv — administra os segredos sob lab/, com uma exceção.

path "secret/data/lab/*" {
  capabilities = ["create", "read", "update", "patch", "delete"]
}

path "secret/metadata/lab/*" {
  capabilities = ["read", "list", "delete"]
}

# Operações de versão do KV v2 (soft delete, restaurar, destruir)
path "secret/delete/lab/*" {
  capabilities = ["update"]
}

path "secret/undelete/lab/*" {
  capabilities = ["update"]
}

path "secret/destroy/lab/*" {
  capabilities = ["update"]
}

# "deny" sempre vence: nem quem administra lab/ enxerga os segredos de produção.
path "secret/data/lab/producao/*" {
  capabilities = ["deny"]
}

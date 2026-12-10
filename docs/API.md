# OpenBao Lab — contrato da API REST

Backend Quarkus em `http://localhost:28180`. Todos os recursos ficam sob **`/v1`** — o mesmo prefixo da
API do OpenBao, mas em outro servidor: `/v1/kv/segredos` é o backend (porta 28180); o `caminho` de cada
`Chamada` mostrada no terminal, como `/v1/secret/data/...`, é a URL no OpenBao (porta 28200). Swagger e
health check continuam em `http://localhost:28180/q/...`.

## Envelope didático

Toda resposta de sucesso que conversa com o OpenBao (ou com o Postgres, ou lê o log de auditoria) vem
embrulhada em `Resultado<T>`:

```jsonc
{
  "dados": { /* T */ },
  "chamadas": [ /* Chamada[] — na ordem em que aconteceram */ ],
  "duracaoMs": 4.7            // duração total da requisição no backend
}
```

```jsonc
// Chamada: uma requisição HTTP ao OpenBao, um comando SQL ao Postgres ou uma leitura de arquivo
{
  "alvo": "OPENBAO",          // "OPENBAO" | "POSTGRES" | "ARQUIVO"
  "cli": "bao kv get -mount=secret lab/app/config",   // equivalente na CLI (ou o SQL / comando shell)
  "metodo": "GET",            // GET POST PUT DELETE LIST | SQL | LEITURA
  "caminho": "/v1/secret/data/lab/app/config",        // URL no OpenBao | banco | arquivo
  "status": 200,              // status HTTP do OpenBao; null para SQL/arquivo
  "duracaoMs": 1.8,
  "identidade": "root",       // "root" | "token s.Amn0…" | "wrapping token s.Ilwb…" | "sem token" | usuário do banco
  "cabecalhos": ["X-Vault-Wrap-TTL: 60s"],            // cabeçalhos relevantes além do token (pode ser [])
  "corpo": "{\"data\":{\"senha\":\"123\"}}",          // JSON enviado (mascarado, truncado) ou null
  "resposta": "{\"data\":{...}}",                     // JSON recebido (mascarado, truncado) ou null
  "erro": null                // mensagem de erro do OpenBao/SQL; null no sucesso e nos status que o
                              // backend esperava (ex.: 404 de uma lista vazia — o status continua visível)
}
```

Mascaramento: os campos `client_token`, `token`, `root_token`, `secret_id`, `password`, `private_key`,
`key`, `keys` e `keys_base64` — e qualquer valor com formato de token (`s.`, `b.` ou `r.` seguido de 16
ou mais caracteres) — aparecem como `s.Amn0••••` (4 primeiros caracteres + `••••`); valores com menos de
8 caracteres viram só `••••`, para não ficarem expostos por inteiro. O que o usuário digitou nos formulários
(dados de segredos, texto a cifrar) aparece como foi enviado — é um laboratório.

### Erros

```jsonc
{ "status": 503, "mensagem": "O OpenBao está selado...", "chamadas": [ /* Chamada[] até o erro */ ] }
```

| Situação | Status |
|---|---|
| Validação (Bean Validation) | 400 — formato padrão do Quarkus (`violations[]`), sem `chamadas` |
| OpenBao recusou (400) — ex.: CAS divergente, wrapping token já usado | 400 |
| OpenBao negou por política (403) | 403 |
| Não existe no OpenBao (404) | 404 |
| OpenBao selado | 503 — mensagem orienta a abrir a página Selo |
| OpenBao fora do ar | 503 |
| Postgres fora do ar | 503 |

Datas: ISO-8601 (`2026-12-10T19:39:13.959Z`). Durações (`ttl...Segundos`) em segundos inteiros.

---

## Sistema — `/v1/sistema`

### `GET /v1/sistema/saude` → `Resultado<Saude>`
Usado pelo badge de status (o frontend chama em silêncio, a cada 15 s). Nunca falha: se o OpenBao não
responder, volta `INDISPONIVEL`.
```jsonc
{ "estado": "ATIVO", "versao": "2.7.3", "latenciaMs": 1.2 }
// estado: "ATIVO" | "SELADO" | "NAO_INICIALIZADO" | "INDISPONIVEL"
```

### `GET /v1/sistema/status` → `Resultado<Status>`
```jsonc
{
  "inicializado": true, "selado": false, "tipoSelo": "shamir",
  "limite": 3, "totalChaves": 5, "progresso": 0,
  "versao": "2.7.3", "armazenamento": "raft", "nomeCluster": "vault-cluster-5c4a5892",
  "montagens": [ { "caminho": "secret/", "tipo": "kv", "descricao": "...", "versao": "2", "accessor": "kv_ac55e6d5" } ],
  "autenticacoes": [ { "caminho": "approle/", "tipo": "approle", "descricao": "", "versao": null, "accessor": "auth_approle_..." } ],
  "auditorias": [ { "caminho": "arquivo/", "tipo": "file", "descricao": "...", "arquivo": "/openbao/logs/audit.log" } ]
}
```
Selado → listas vazias (não é erro).

### `POST /v1/sistema/preparar` → `Resultado<Preparacao>`
Aplica, de forma idempotente, toda a configuração do laboratório (engines, políticas, AppRole, CA,
chaves Transit, conexão com o banco). O backend já faz isso sozinho ao subir; o botão existe para o
aluno ver cada chamada no terminal.
```jsonc
{ "passos": [ { "descricao": "Engine KV v2 em secret/", "situacao": "JA_EXISTIA" } ] }
// situacao: "CRIADO" | "JA_EXISTIA" | "ATUALIZADO"
```

### `POST /v1/sistema/recriar` → `Resultado<Preparacao>`
Desmonta engines/auth do lab e remove as políticas do lab (apaga segredos, chaves, certificados e
revoga credenciais), depois prepara tudo de novo.

### `GET /v1/sistema/credenciais` → `Resultado<Credenciais>`
Somente para estudo — nunca exponha isso num sistema real.
```jsonc
{
  "tokenRaiz": "s.hDmkpPSJwWpMwDDzqmjicsXd",
  "enderecoApi": "http://localhost:28200",
  "comandos": [ "docker exec -it openbao-lab-openbao sh", "export BAO_TOKEN=s.hDmk...", "bao status" ]
}
```

---

## Selo — `/v1/selo`

`Selo`:
```jsonc
{
  "inicializado": true, "selado": true,
  "limite": 3, "totalChaves": 5, "progresso": 1, "nonce": "783e7ea8-...",
  "chaves": [ { "indice": 1, "chave": "base64..." } ]   // as 5 partes geradas no init (APENAS no lab)
}
```

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/selo` | — | `Resultado<Selo>` |
| POST | `/v1/selo/selar` | — | `Resultado<Selo>` |
| POST | `/v1/selo/deslacrar` | `{ "chave": "base64..." }` (obrigatória) | `Resultado<Selo>` |
| POST | `/v1/selo/reiniciar` | — (descarta as partes já enviadas) | `Resultado<Selo>` |

Chave inválida → 400 com a mensagem do OpenBao.

---

## KV v2 — `/v1/kv` (engine montada em `secret/`)

`caminho` é relativo ao mount: `lab/app/config`. Regex: `^[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)*$`, até 200
caracteres.

`SegredoResumo`:
```jsonc
{ "caminho": "lab/app/config", "versaoAtual": 3, "totalVersoes": 3, "atualizadoEm": "...", "excluido": false, "destruido": false }
```
`Segredo`:
```jsonc
{ "caminho": "lab/app/config", "versao": 2, "dados": { "usuario": "admin" }, "criadoEm": "...", "excluidoEm": null, "destruido": false }
// dados = null quando a versão está excluída (soft delete) ou destruída
```
`Metadados`:
```jsonc
{
  "caminho": "lab/app/config", "versaoAtual": 3, "versaoMaisAntiga": 0, "maxVersoes": 0, "casObrigatorio": false,
  "criadoEm": "...", "atualizadoEm": "...",
  "versoes": [ { "versao": 3, "criadoEm": "...", "excluidoEm": null, "destruido": false, "estado": "ATIVA" } ]
  // ordenadas da mais nova para a mais antiga; estado: "ATIVA" | "EXCLUIDA" | "DESTRUIDA"
}
```

| Método | Caminho | Corpo / query | Retorno |
|---|---|---|---|
| GET | `/v1/kv/segredos` | — (lista recursiva, até 5 níveis de pasta) | `Resultado<SegredoResumo[]>` |
| GET | `/v1/kv/segredo?caminho=lab/app/config&versao=2` | `versao` opcional | `Resultado<Segredo>` |
| PUT | `/v1/kv/segredo` | `{ "caminho", "dados": {chave: valor}, "cas": number \| null }` | `Resultado<Metadados>` |
| DELETE | `/v1/kv/segredo?caminho=...` | — apaga metadados e TODAS as versões | `Resultado<Remocao>` |
| GET | `/v1/kv/metadados?caminho=...` | — | `Resultado<Metadados>` |
| POST | `/v1/kv/versoes/excluir` | `{ "caminho", "versoes": [1,2] }` | `Resultado<Metadados>` |
| POST | `/v1/kv/versoes/restaurar` | `{ "caminho", "versoes": [1] }` | `Resultado<Metadados>` |
| POST | `/v1/kv/versoes/destruir` | `{ "caminho", "versoes": [1] }` | `Resultado<Metadados>` |

`dados`: 1 a 20 pares; chave `^[A-Za-z0-9_.-]{1,60}$`, valor até 2000 caracteres.
CAS (check-and-set): `cas: 0` só grava se o segredo não existir; `cas: N` só grava se a versão atual for N.
Divergência → 400 `check-and-set parameter did not match the current version`.
`Remocao`: `{ "nome": "lab/app/config", "removido": true }`.

---

## Transit — `/v1/transit` (engine montada em `transit/`)

`ChaveTransit`:
```jsonc
{
  "nome": "lab-pagamentos", "tipo": "aes256-gcm96",
  "versaoAtual": 2, "versaoMinimaDecriptacao": 1, "versaoMinimaCriptografia": 0,
  "versoes": [ { "versao": 1, "criadaEm": "..." }, { "versao": 2, "criadaEm": "..." } ],
  "suportaCriptografia": true, "suportaAssinatura": false, "exclusaoPermitida": false
}
```

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/transit/chaves` | — | `Resultado<ChaveTransit[]>` |
| POST | `/v1/transit/chaves` | `{ "nome", "tipo" }` — tipo: `aes256-gcm96`, `chacha20-poly1305`, `ed25519`, `ecdsa-p256`, `rsa-2048` | `Resultado<ChaveTransit>` |
| POST | `/v1/transit/chaves/{nome}/rotacionar` | — | `Resultado<ChaveTransit>` |
| PUT | `/v1/transit/chaves/{nome}/versao-minima` | `{ "versaoMinimaDecriptacao": 2 }` | `Resultado<ChaveTransit>` |
| DELETE | `/v1/transit/chaves/{nome}` | — (libera a exclusão e exclui) | `Resultado<Remocao>` |
| POST | `/v1/transit/chaves/{nome}/criptografar` | `{ "textoPlano": "4111 1111 1111 1111" }` | `Resultado<Cifrado>` |
| POST | `/v1/transit/chaves/{nome}/descriptografar` | `{ "textoCifrado": "vault:v1:..." }` | `Resultado<Decifrado>` |
| POST | `/v1/transit/chaves/{nome}/recriptografar` | `{ "textoCifrado": "vault:v1:..." }` (rewrap) | `Resultado<Cifrado>` |
| POST | `/v1/transit/chaves/{nome}/assinar` | `{ "mensagem": "..." }` | `Resultado<Assinatura>` |
| POST | `/v1/transit/chaves/{nome}/verificar` | `{ "mensagem", "assinatura" }` | `Resultado<Verificacao>` |

`nome`: `^[a-z0-9-]{3,40}$`.
`Cifrado`: `{ "textoCifrado": "vault:v2:...", "versaoChave": 2, "textoPlanoBase64": "NDExMSAx..." }`
(`textoPlanoBase64` é `null` no rewrap).
`Decifrado`: `{ "textoPlano": "4111 1111 1111 1111", "textoPlanoBase64": "NDExMSAx..." }`.
`Assinatura`: `{ "assinatura": "vault:v1:MEUCIQ...", "versaoChave": 1 }`. `Verificacao`: `{ "valida": true }`.
Decifrar com versão abaixo da mínima → 400 (`ciphertext or signature version is disallowed by policy (too old)`).

Chaves criadas pelo lab: `lab-pagamentos` (aes256-gcm96) e `lab-assinatura` (ed25519).

---

## Database (credenciais dinâmicas) — `/v1/database` (engine em `database/`)

`ConfiguracaoBanco`:
```jsonc
{
  "conexao": { "nome": "loja", "plugin": "postgresql-database-plugin",
               "urlConexao": "postgresql://{{username}}:{{password}}@postgres:5432/loja?sslmode=disable",
               "usuario": "lab_admin", "papeisPermitidos": ["leitura", "escrita"] },
  "papeis": [ { "nome": "leitura", "ttlPadraoSegundos": 120, "ttlMaximoSegundos": 600,
                "sqlCriacao": ["CREATE ROLE \"{{name}}\" ...", "GRANT SELECT ..."] } ]
}
```
`CredencialBanco`:
```jsonc
{ "papel": "leitura", "usuario": "v-root-leitura-78Tt2Uo7...", "senha": "5tlEZ1fHoJi0OwuSIpy-",
  "leaseId": "database/creds/leitura/W3WC8uJtzPdTUi0FohvFNIuE", "duracaoSegundos": 120, "renovavel": true,
  "emitidaEm": "..." }
```
`Lease`:
```jsonc
{ "leaseId": "database/creds/leitura/W3WC...", "papel": "leitura", "emitidoEm": "...", "expiraEm": "...",
  "ttlSegundos": 87, "renovavel": true, "ultimaRenovacao": null }
```
`TesteConexao`:
```jsonc
{ "conectou": true, "usuarioAtual": "v-root-leitura-...", "produtos": [ { "id": 1, "nome": "Teclado mecânico", "preco": 349.90 } ],
  "escritaPermitida": false, "mensagem": "Conectado. INSERT negado: permission denied for table produtos" }
// Senha errada / usuário revogado → conectou=false, produtos=[], escritaPermitida=null, mensagem com o erro do Postgres
```
`UsuarioBanco`: `{ "nome": "v-root-leitura-...", "validoAte": "..." }`.

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/database/configuracao` | — | `Resultado<ConfiguracaoBanco>` |
| POST | `/v1/database/papeis/{papel}/credenciais` | — (`papel`: `leitura` \| `escrita`) | `Resultado<CredencialBanco>` |
| GET | `/v1/database/leases` | — | `Resultado<Lease[]>` |
| POST | `/v1/database/leases/renovar` | `{ "leaseId", "incrementoSegundos": 300 }` (60–600) | `Resultado<Lease>` |
| POST | `/v1/database/leases/revogar` | `{ "leaseId" }` | `Resultado<Remocao>` |
| POST | `/v1/database/testar` | `{ "usuario", "senha" }` | `Resultado<TesteConexao>` (chamadas com `alvo: "POSTGRES"`) |
| GET | `/v1/database/usuarios` | — (visão do DBA: `pg_roles` com prefixo `v-`) | `Resultado<UsuarioBanco[]>` |

Papéis criados pelo lab: `leitura` (SELECT) e `escrita` (SELECT/INSERT/UPDATE/DELETE), TTL padrão 2 min,
máximo 10 min.

---

## PKI — `/v1/pki` (engine em `pki/`)

`AutoridadeCertificadora`: `{ "nomeComum": "OpenBao Lab Root CA", "serial": "17:87:...", "validoDe": "...", "validoAte": "...", "emissor": "CN=OpenBao Lab Root CA", "certificadoPem": "-----BEGIN CERTIFICATE-----..." }`

`PapelPki`: `{ "nome": "lab-local", "dominiosPermitidos": ["lab.local"], "permiteSubdominios": true, "ttlMaximoSegundos": 259200, "tipoChave": "rsa", "bitsChave": 2048 }`

`Certificado`:
```jsonc
{ "serial": "24:7a:...", "nomeComum": "api.lab.local", "nomesAlternativos": ["api.lab.local"],
  "emissor": "CN=OpenBao Lab Root CA", "validoDe": "...", "validoAte": "...",
  "certificadoPem": "-----BEGIN CERTIFICATE-----...", "chavePrivadaPem": "-----BEGIN RSA PRIVATE KEY-----...",
  "tipoChavePrivada": "rsa" }
```
`CertificadoResumo`: `{ "serial", "nomeComum", "emissor", "validoDe", "validoAte", "revogado": false, "autoridade": false }`

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/pki/ca` | — | `Resultado<AutoridadeCertificadora>` |
| GET | `/v1/pki/papeis` | — | `Resultado<PapelPki[]>` |
| GET | `/v1/pki/certificados` | — (mais recentes primeiro, até 30) | `Resultado<CertificadoResumo[]>` |
| POST | `/v1/pki/certificados` | `{ "papel": "lab-local", "nomeComum": "api.lab.local", "nomesAlternativos": [], "ttl": "1h" }` | `Resultado<Certificado>` |
| POST | `/v1/pki/certificados/revogar` | `{ "serial" }` | `Resultado<Revogacao>` |

`ttl`: `^[0-9]+[smh]$`. Domínio fora do papel → 400 `common name google.com not allowed by this role`.
`Revogacao`: `{ "serial", "revogadoEm": "..." }`.

---

## Políticas e tokens — `/v1/politicas`, `/v1/tokens`

`Politica`: `{ "nome": "lab-leitor-app", "hcl": "path \"secret/data/lab/app/*\" {...}", "embutida": false }`
(`embutida` = `root` ou `default`, que não podem ser apagadas).

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/politicas` | — | `Resultado<string[]>` |
| GET | `/v1/politicas/{nome}` | — | `Resultado<Politica>` |
| PUT | `/v1/politicas/{nome}` | `{ "hcl": "..." }` | `Resultado<Politica>` |
| DELETE | `/v1/politicas/{nome}` | — | `Resultado<Remocao>` |

`nome` de política: `^[a-z0-9-]{3,40}$`. HCL inválido → 400 com a mensagem do OpenBao.

`TokenResumo`: `{ "accessor", "nomeExibicao": "token-leitor", "politicas": ["default","lab-leitor-app"], "ttlSegundos": 512, "expiraEm": "...", "caminhoCriacao": "auth/token/create", "orfao": false, "usosRestantes": 0 }`

`TokenCriado`: `{ "token": "s.pmFL...", "accessor", "politicas": [...], "ttlSegundos": 600, "renovavel": true }`

`TesteAcesso`:
```jsonc
{ "permitido": false, "status": 403, "capacidades": ["deny"],
  "mensagem": "permission denied", "resposta": null /* JSON do OpenBao quando permitido */ }
```

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/tokens` | — (todos os tokens via accessors; root aparece como "root") | `Resultado<TokenResumo[]>` |
| POST | `/v1/tokens` | `{ "politicas": ["lab-leitor-app"], "ttl": "15m", "nomeExibicao": "leitor", "usos": 0 }` | `Resultado<TokenCriado>` |
| DELETE | `/v1/tokens/{accessor}` | — (revoga) | `Resultado<Remocao>` |
| POST | `/v1/tokens/testar` | `{ "token", "operacao": "LER"\|"ESCREVER"\|"LISTAR"\|"EXCLUIR", "caminho": "secret/data/lab/app/config", "corpo": "{...}" \| null }` | `Resultado<TesteAcesso>` |

`tokens/testar` NUNCA devolve 403 do OpenBao como erro: devolve 200 com `permitido=false`. O `caminho`
aqui é o caminho completo da API (com `data/` no KV v2). `ttl`: `^[0-9]+[smh]$`. `usos`: 0 = ilimitado.

Políticas criadas pelo lab: `lab-leitor-app`, `lab-app-pagamentos`, `lab-admin-kv`.

---

## AppRole e response wrapping — `/v1/approle`

`PapelAppRole`: `{ "nome": "app-pagamentos", "roleId": "19d65fdd-...", "politicas": ["lab-app-pagamentos"], "ttlTokenSegundos": 300, "ttlMaximoTokenSegundos": 900, "ttlSecretIdSegundos": 600, "usosSecretId": 1 }`

`SecretIdGerado`:
```jsonc
// Sem embrulho:
{ "secretId": "45c8b4f1-...", "accessor": "0eeaad1a-...", "ttlSegundos": 600, "usos": 1, "embrulho": null }
// Com embrulho (o backend NÃO vê o secret_id — só o wrapping token):
{ "secretId": null, "accessor": null, "ttlSegundos": null, "usos": null,
  "embrulho": { "token": "s.Ilwb...", "ttlSegundos": 60, "criadoEm": "...", "caminhoCriacao": "auth/approle/role/app-pagamentos/secret-id" } }
```
`Login`: `{ "token": "s.Amn0...", "accessor", "politicas": ["default","lab-app-pagamentos"], "ttlSegundos": 300, "renovavel": true, "metadados": { "role_name": "app-pagamentos" } }`

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/approle/papeis` | — | `Resultado<PapelAppRole[]>` |
| POST | `/v1/approle/papeis/{nome}/secret-id` | `{ "embrulhar": true, "ttlEmbrulho": "60s" }` | `Resultado<SecretIdGerado>` |
| POST | `/v1/approle/embrulho/consultar` | `{ "token" }` (sys/wrapping/lookup) | `Resultado<Embrulho>` |
| POST | `/v1/approle/embrulho/abrir` | `{ "token" }` (sys/wrapping/unwrap — só funciona UMA vez) | `Resultado<SecretIdGerado>` |
| POST | `/v1/approle/login` | `{ "roleId", "secretId" }` | `Resultado<Login>` |

Depois do login, o frontend usa `POST /v1/tokens/testar` com o token obtido (ex.: `LER
secret/data/lab/app/config`, `ESCREVER transit/encrypt/lab-pagamentos`).
Segundo `abrir` do mesmo token → 400 `wrapping token is not valid or does not exist`.
Segundo login com o mesmo secret_id (usos = 1) → 400 `invalid role or secret ID`.

---

## Auditoria — `/v1/auditoria`

`EventoAuditoria`:
```jsonc
{ "hora": "...", "tipo": "response", "operacao": "read", "caminho": "secret/data/lab/app/config",
  "identidade": "root", "politicas": ["root"], "enderecoRemoto": "172.18.0.4",
  "erro": null, "tokenHmac": "hmac-sha256:ee6d...", "json": "{\n  \"time\": ... (entrada completa, formatada)" }
```

| Método | Caminho | Corpo / query | Retorno |
|---|---|---|---|
| GET | `/v1/auditoria/eventos?limite=40&filtro=secret` | `limite` 1–200 (padrão 40); `filtro` opcional (trecho do caminho) | `Resultado<EventoAuditoria[]>` (só entradas `response`, mais recentes primeiro) |
| POST | `/v1/auditoria/hash` | `{ "valor": "123" }` | `Resultado<HashAuditoria>` |

`HashAuditoria`: `{ "valor": "123", "hmac": "hmac-sha256:f2f4...", "ocorrencias": 2 }` (quantas linhas do
log contêm esse HMAC).

---

## Console — `/v1/console`

`POST /v1/console` com `{ "metodo": "GET"|"POST"|"PUT"|"DELETE"|"LIST", "caminho": "sys/mounts", "corpo": "{...}" | null, "token": null }`
→ `Resultado<Console>`: `{ "status": 200, "resposta": { /* JSON do OpenBao */ }, "erro": null }`.

- Sem `token` usa o token raiz. Com `token`, a chamada sai com ele (bom para testar políticas).
- Erros do OpenBao NÃO viram erro HTTP do lab: voltam em `status`/`erro` com HTTP 200.
- Bloqueados (400): `sys/seal`, `sys/unseal`, `sys/init`, `sys/generate-root*`, `sys/rekey*`,
  `sys/rotate*`, `sys/raw*`, `sys/step-down`, `sys/storage*` — use a página Selo ou a CLI.
- `caminho` sem `/v1/` na frente; `corpo` precisa ser JSON válido (400 se não for).

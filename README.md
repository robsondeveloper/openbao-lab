# OpenBao Lab

Laboratório didático para aprender **[OpenBao](https://openbao.org/)** na prática: um sistema web em que
cada tela exercita um recurso do cofre de segredos e **mostra as chamadas exatas** feitas à API HTTP
(`GET /v1/...`), o **comando equivalente na CLI `bao`**, qual token fez a chamada e quanto tempo levou.

| Camada | Tecnologia |
|---|---|
| Cofre de segredos | OpenBao 2.7.3 (`openbao/openbao:2.7.3`), modo servidor com armazenamento Raft |
| Banco de exemplo | PostgreSQL 18 (`postgres:18-alpine`), alvo das credenciais dinâmicas |
| Backend | Java 25 + Quarkus 4.0.2 (API HTTP do OpenBao chamada com o `HttpClient` do JDK, sem SDK) |
| Frontend | Angular 22 (standalone, signals, zoneless) servido por nginx |
| Infra | Docker Compose |

## O que é o OpenBao?

O OpenBao é um **cofre de segredos** de código aberto (licença MPL 2.0), mantido pela Linux Foundation.
Ele nasceu em 2023 como um *fork* do HashiCorp Vault, quando o Vault mudou para uma licença não livre, e
mantém a mesma API — inclusive o cabeçalho `X-Vault-Token` e o prefixo `vault:v1:` dos textos cifrados.

Ideias centrais que o laboratório explora:

- **Selo (seal)** → tudo o que o OpenBao grava em disco sai cifrado. Ao iniciar, ele não sabe decifrar
  nada: está *selado*. A chave mestra é dividida em 5 partes (Shamir) e são precisas 3 para deslacrá-lo.
- **Segredos estáticos versionados** (KV v2) → no lugar de senhas em arquivos `.env`, com histórico,
  *check-and-set*, exclusão reversível e destruição.
- **Segredos dinâmicos** (Database) → cada pedido cria um usuário novo no PostgreSQL, com prazo de
  validade (*lease*); quando o prazo acaba, o OpenBao apaga o usuário.
- **Criptografia como serviço** (Transit) → a aplicação cifra e assina sem nunca ver as chaves.
- **PKI** → uma autoridade certificadora interna que emite certificados de vida curta sob demanda.
- **Tudo é negado por padrão** → políticas ACL em HCL liberam *capabilities* em caminhos da API; tokens
  e AppRole dão identidade a pessoas e máquinas.
- **Auditoria** → cada requisição vai para um log, com tokens e segredos trocados por HMAC.

## Estrutura

```
openbao-lab/
├── backend/               # Quarkus 4 (Java 25)
├── frontend/              # Angular 22
├── openbao/openbao.hcl    # configuração comentada do servidor (listener, Raft, auditoria)
├── postgres/init.sql      # banco "loja" com a tabela produtos
├── docs/API.md            # contrato da API REST
└── docker-compose.yml
```

## Como rodar

Pré-requisito: Docker com Compose. Não é preciso ter Java, Maven ou Node instalados — o build acontece
dentro dos containers.

```bash
docker compose up -d --build
```

| Serviço | Endereço | Porta padrão evitada |
|---|---|---|
| Frontend | http://localhost:24300 | 4200 |
| Backend (API) | http://localhost:28180/api | 8080 |
| Swagger UI | http://localhost:28180/q/swagger-ui | — |
| Health check | http://localhost:28180/q/health | — |
| OpenBao (API e UI nativa) | http://localhost:28200 — UI em http://localhost:28200/ui | 8200 |
| PostgreSQL | `localhost:25432` (banco `loja`) | 5432 |

As portas são publicadas apenas em `127.0.0.1`, ou seja, só esta máquina acessa. Containers e volumes
usam o prefixo `openbao-lab` para não colidir com outros projetos.

### O que acontece na primeira subida

O OpenBao roda como servidor de verdade (não o modo `-dev`): ele nasce **não inicializado e selado**.
Ao subir, o backend:

1. executa `bao operator init` com 5 partes e limite 3 e guarda o resultado (partes da chave e token
   raiz) em `/app/dados/openbao-init.json`, no volume `openbao-lab_backend-dados` — **apenas para
   estudo**, veja as observações de segurança;
2. envia 3 partes (`bao operator unseal`) e espera o nó ficar ativo;
3. prepara o lab (é idempotente — o botão **Reaplicar configuração do lab** da tela inicial refaz):
   engines `secret/` (KV v2), `transit/`, `database/` e `pki/`, o método `approle/`, três políticas,
   segredos de exemplo, chaves Transit, a conexão com o PostgreSQL, a CA raiz e o papel AppRole.

Se você reiniciar **só o OpenBao** (`docker compose restart openbao`), ele volta selado e todas as telas
passam a responder 503: é a hora de abrir **Selo e deslacre** e enviar 3 das 5 partes. Reiniciar o
backend também deslacra (ele repete o passo 2).

### CLI `bao`

A tela inicial e `GET /api/sistema/credenciais` mostram o token raiz. Com ele, abra um shell no container
do OpenBao:

```bash
docker exec -it -e BAO_TOKEN=<token raiz> openbao-lab-openbao sh
bao status
bao secrets list -detailed
bao kv get -mount=secret lab/app/config
bao read database/creds/leitura
bao audit list -detailed
tail -n 2 /openbao/logs/audit.log      # o log de auditoria, uma linha JSON por evento
```

Qualquer comando que aparece no terminal da aplicação pode ser repetido aqui. Com `curl`, o mesmo:

```bash
curl -s -H "X-Vault-Token: <token raiz>" http://localhost:28200/v1/sys/mounts
```

### Parar

```bash
docker compose down        # para os containers e mantém os dados (o OpenBao volta selado na próxima subida
                           # e o backend o deslacra)
docker compose down -v     # para e apaga tudo: OpenBao, PostgreSQL, partes da chave e log de auditoria
```

## Roteiro de estudo

Cada tela tem um roteiro **Experimente**, uma seção **Conceito** com a teoria e o painel **Terminal** com
tudo o que o backend enviou ao OpenBao (ou ao PostgreSQL, ou leu do log). Os segredos do lab ficam em
`secret/lab/...`.

| # | Módulo | Caminho | Cenário | Chamadas principais |
|---|---|---|---|---|
| 1 | Início | `sys/` | Estado do servidor, engines e métodos montados | `sys/seal-status`, `sys/mounts`, `sys/auth`, `sys/audit` |
| 2 | Selo e deslacre | `sys/seal` | Selar o cofre e deslacrar com 3 das 5 partes (Shamir) | `sys/seal`, `sys/unseal`, `sys/seal-status` |
| 3 | KV v2 | `secret/` | Configuração de uma aplicação com histórico de versões | `kv put -cas`, `kv get -version`, `kv delete`, `kv undelete`, `kv destroy`, `kv metadata` |
| 4 | Transit | `transit/` | Cifrar um cartão, rotacionar a chave, recifrar, assinar pedidos | `transit/encrypt`, `decrypt`, `rewrap`, `keys/:nome/rotate`, `sign`, `verify` |
| 5 | Database | `database/` | Usuário temporário no PostgreSQL por pedido, com lease | `database/creds/:papel`, `sys/leases/renew`, `sys/leases/revoke` |
| 6 | PKI | `pki/` | CA interna emitindo certificados para `*.lab.local` | `pki/issue/:papel`, `pki/cert/ca`, `pki/revoke` |
| 7 | Políticas e tokens | `sys/policies/acl` | Escrever políticas HCL e testar o que um token pode fazer | `policy write`, `token create`, `sys/capabilities-self` |
| 8 | AppRole e wrapping | `auth/approle` | Login de uma aplicação com secret_id de uso único, entregue embrulhado | `role-id`, `secret-id` com `X-Vault-Wrap-TTL`, `sys/wrapping/unwrap`, `approle/login` |
| 9 | Auditoria | `audit: arquivo/` | Ler o log e provar, por HMAC, que um valor passou por ali | `sys/audit-hash/arquivo` + leitura de `/openbao/logs/audit.log` |
| 10 | Console | `/v1/*` | Qualquer chamada à API, com o token raiz ou outro | qualquer caminho |

Objetos criados pelo lab:

| Objeto | Para quê |
|---|---|
| `secret/lab/app/config`, `secret/lab/outro/segredo`, `secret/lab/producao/banco` | Segredos de exemplo para KV e para testar políticas |
| Chaves Transit `lab-pagamentos` (aes256-gcm96) e `lab-assinatura` (ed25519) | Cifrar e assinar |
| Papéis de banco `leitura` (só SELECT) e `escrita` (SELECT, INSERT, UPDATE, DELETE) | TTL de 2 min, máximo de 10 min |
| CA `OpenBao Lab Root CA` e papel PKI `lab-local` | Certificados para `lab.local` e subdomínios, até 72 h |
| Políticas `lab-leitor-app`, `lab-app-pagamentos`, `lab-admin-kv` | Ler a config do app; o que o app de pagamentos precisa; administrar `lab/` exceto `lab/producao/` |
| AppRole `app-pagamentos` | Token de 5 min com a política `lab-app-pagamentos`; secret_id de 1 uso e 10 min |

Sugestões para observar:

- **Selo**: selado, o OpenBao responde 503 até para o token raiz — nem ele consegue ler o próprio disco.
- **KV**: grave com `cas: 0` duas vezes; a segunda é recusada. Exclua uma versão e restaure; destrua
  outra e veja que só sobram os metadados.
- **Transit**: cifre, rotacione e cifre de novo o mesmo texto — `vault:v1:` e `vault:v2:` convivem. Depois
  suba a versão mínima de decifração para 2 e tente decifrar o texto antigo.
- **Database**: gere uma credencial de `leitura`, teste o login (o SELECT passa, o INSERT não), revogue o
  lease e teste de novo: o usuário sumiu do PostgreSQL.
- **Políticas**: crie um token com `lab-leitor-app` e tente ler `secret/data/lab/app/config` (permitido)
  e `secret/data/lab/outro/segredo` (403).
- **AppRole**: gere um secret_id embrulhado, abra o embrulho duas vezes — a segunda falha, e é assim que
  se detecta que alguém interceptou a entrega.
- **Auditoria**: procure o HMAC do valor `api_key` de `lab/app/config` no log; o valor em si nunca aparece.

### Exercícios propostos

1. **Política com exceção**: escreva uma política que libere `secret/data/lab/*` mas negue
   `secret/data/lab/producao/*` (`capabilities = ["deny"]`) e teste com um token.
2. **TTL e renovação**: crie um token com `ttl=1m` e `-use-limit=2` e veja quando ele deixa de funcionar.
3. **Rotação de credencial raiz do banco**: na CLI, `bao write -f database/rotate-root/loja` — depois disso,
   só o OpenBao conhece a senha do usuário administrador. (O lab passa a não conseguir listar os usuários
   na visão do DBA; recrie com `docker compose down -v`.)
4. **Certificado de curta duração**: emita um certificado com `ttl=2m`, salve o PEM e confira com
   `openssl x509 -noout -dates -in cert.pem`.
5. **Rekey**: na CLI, `bao operator rekey -init -key-shares=3 -key-threshold=2` e conclua com as partes
   atuais (o backend guarda as antigas: anote as novas e atualize `openbao-init.json`).
6. **Response wrapping de qualquer coisa**: `bao kv get -wrap-ttl=60s -mount=secret lab/app/config` e
   `bao unwrap <token>`.

## Desenvolvimento local (sem Docker para as aplicações)

Suba OpenBao e PostgreSQL e rode backend e frontend na máquina:

```bash
docker compose up -d openbao postgres
```

**Backend** (JDK 25):

```bash
cd backend
./mvnw quarkus:dev        # http://localhost:28180 — usa o OpenBao em localhost:28200 e o Postgres em localhost:25432
```

Em dev, as partes da chave e o token raiz ficam em `backend/.openbao-init.json` (ignorado pelo git). Se
o OpenBao já foi inicializado pelo backend do compose, copie o arquivo de lá antes:

```bash
docker compose cp backend:/app/dados/openbao-init.json backend/.openbao-init.json
```

A tela de Auditoria lê o log pelo volume compartilhado; fora do container, aponte
`LAB_ARQUIVO_AUDITORIA` para uma cópia do arquivo (`docker compose cp openbao:/openbao/logs/audit.log .`).

> O Quarkus 4.0.2 vem do Maven Central. Se o seu `~/.m2/settings.xml` redireciona tudo para um
> repositório corporativo que ainda não tem essa versão, o build local falha — nesse caso use o build
> via Docker (`docker compose build backend`) ou peça a inclusão do Quarkus 4 no repositório.

**Testes** do backend (`@QuarkusTest`, sem mocks, contra o OpenBao e o PostgreSQL reais do compose). Os
testes criam objetos com prefixo `teste-` e os removem; o teste de selo sela e deslacra o servidor:

```bash
docker compose up -d --build     # o backend precisa ter inicializado o OpenBao
docker run --rm --network openbao-lab_default -v "$PWD/backend:/src:ro" \
  -v openbao-lab_backend-dados:/app/dados:ro -v openbao-lab_openbao-auditoria:/app/auditoria:ro \
  -e OPENBAO_URL=http://openbao:28200 -e LAB_POSTGRES_JDBC_URL=jdbc:postgresql://postgres:5432/loja \
  maven:3.9-eclipse-temurin-25 sh -c 'cp -r /src /work && cd /work && mvn -B test'
```

**Frontend** (Node 22.22+ ou 24.15+):

```bash
cd frontend
npm install
npm start                 # http://localhost:24301 — /api é encaminhado para localhost:28180
```

## Configuração do OpenBao

O arquivo [`openbao/openbao.hcl`](openbao/openbao.hcl) é comentado bloco a bloco. Destaques:

- `storage "raft"`: armazenamento integrado, mesmo com um único nó (o `file` foi descontinuado).
- `listener "tcp"` na porta 28200 com `tls_disable = true` — só porque é local.
- `audit "file" "arquivo"`: no OpenBao 2.7 os dispositivos de auditoria são declarados na configuração;
  a API (`bao audit enable`) recusa criá-los.
- `ui = true`: a interface web nativa em http://localhost:28200/ui (entre com o token raiz) é um bom
  complemento para ver o mesmo estado por outro ângulo.

## Observações de segurança

Este é um ambiente de estudo e faz de propósito várias coisas que **nunca** se fazem em produção:

- As **partes da chave e o token raiz ficam num arquivo** (volume `backend-dados`) e aparecem na tela
  Selo. Em produção, cada parte fica com uma pessoa diferente — ou o deslacre é automático por um KMS
  (*auto-unseal*) — e o token raiz é revogado logo após a configuração inicial.
- O backend usa o **token raiz** para tudo. Uma aplicação real se autentica (AppRole, Kubernetes, JWT...)
  e recebe só as políticas de que precisa.
- **TLS desligado** entre todos os serviços. As portas só são publicadas em `127.0.0.1`: não exponha
  este compose na rede.
- O console da aplicação executa chamadas livres, mas bloqueia as que derrubariam o laboratório
  (`sys/seal`, `sys/unseal`, `sys/init`, `sys/generate-root`, `sys/rekey`, `sys/rotate`, `sys/raw`,
  `sys/step-down`, `sys/storage`). Para experimentá-las, use a página Selo ou a CLI.
- As respostas das telas mostram segredos em claro (é o objetivo do lab); no terminal, tokens, chaves e
  senhas aparecem mascarados (`s.ab••••`).

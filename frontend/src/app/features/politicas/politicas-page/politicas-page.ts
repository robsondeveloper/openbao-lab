import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, min, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { OperacaoTeste, TesteAcesso, TokenCriado, TokenResumo } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarJson, formatarSegundos } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { PoliticasApi } from '../politicas-api';
import { TokensApi } from '../tokens-api';

interface Modelo {
  titulo: string;
  nome: string;
  hcl: string;
}

interface Exemplo {
  rotulo: string;
  operacao: OperacaoTeste;
  caminho: string;
  corpo: string;
}

const MODELOS: Modelo[] = [
  {
    titulo: 'Ler uma pasta do KV',
    nome: 'lab-leitor-pasta',
    hcl: `# Lê os segredos de lab/app/* e lista a pasta.
# No KV v2 o conteúdo fica em data/ e a listagem em metadata/.
path "secret/data/lab/app/*" {
  capabilities = ["read"]
}

path "secret/metadata/lab/app/*" {
  capabilities = ["list", "read"]
}
`,
  },
  {
    titulo: 'Só cifrar (Transit)',
    nome: 'lab-so-cifra',
    hcl: `# Pode cifrar com lab-pagamentos, mas não decifrar:
# quem só grava dados nunca consegue lê-los de volta.
path "transit/encrypt/lab-pagamentos" {
  capabilities = ["update"]
}
`,
  },
  {
    titulo: 'Credenciais de banco',
    nome: 'lab-banco-leitura',
    hcl: `# Pode pedir credenciais dinâmicas do papel "leitura".
path "database/creds/leitura" {
  capabilities = ["read"]
}

# E renovar os próprios leases.
path "sys/leases/renew" {
  capabilities = ["update"]
}
`,
  },
  {
    titulo: 'deny vence tudo',
    nome: 'lab-com-excecao',
    hcl: `# Lê tudo em lab/...
path "secret/data/lab/*" {
  capabilities = ["read"]
}

# ...menos este segredo. "deny" ganha de qualquer outra regra,
# inclusive de outras políticas do mesmo token.
path "secret/data/lab/app/config" {
  capabilities = ["deny"]
}
`,
  },
];

const EXEMPLOS: Exemplo[] = [
  {
    rotulo: 'Ler lab/app/config',
    operacao: 'LER',
    caminho: 'secret/data/lab/app/config',
    corpo: '',
  },
  { rotulo: 'Listar lab/app', operacao: 'LISTAR', caminho: 'secret/metadata/lab/app', corpo: '' },
  {
    rotulo: 'Gravar lab/app/config',
    operacao: 'ESCREVER',
    caminho: 'secret/data/lab/app/config',
    corpo: '{"data":{"usuario":"intruso"}}',
  },
  {
    rotulo: 'Cifrar com Transit',
    operacao: 'ESCREVER',
    caminho: 'transit/encrypt/lab-pagamentos',
    corpo: '{"plaintext":"b2k="}',
  },
  { rotulo: 'Credencial de banco', operacao: 'LER', caminho: 'database/creds/leitura', corpo: '' },
  { rotulo: 'Ler a política root', operacao: 'LER', caminho: 'sys/policies/acl/root', corpo: '' },
];

const OPERACOES: { valor: OperacaoTeste; capacidade: string }[] = [
  { valor: 'LER', capacidade: 'read' },
  { valor: 'ESCREVER', capacidade: 'create/update' },
  { valor: 'LISTAR', capacidade: 'list' },
  { valor: 'EXCLUIR', capacidade: 'delete' },
];

@Component({
  selector: 'app-politicas-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, BotaoCopiar],
  templateUrl: './politicas-page.html',
  styleUrl: './politicas-page.scss',
  host: { class: 'pagina', 'data-tipo': 'acl' },
})
export class PoliticasPage {
  private readonly politicasApi = inject(PoliticasApi);
  private readonly tokensApi = inject(TokensApi);

  protected readonly modelos = MODELOS;
  protected readonly exemplos = EXEMPLOS;
  protected readonly operacoes = OPERACOES;
  protected readonly formatarSegundos = formatarSegundos;
  protected readonly formatarJson = formatarJson;

  protected readonly nomes = signal<string[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);

  // ---------- Editor de política ----------
  protected readonly politica = signal({ nome: '', hcl: '' });
  protected readonly politicaForm = form(this.politica, (p) => {
    required(p.nome, { message: 'Informe o nome da política' });
    pattern(p.nome, /^[a-z0-9-]{3,40}$/, { message: 'Use 3 a 40 minúsculas, números ou hífen' });
    required(p.hcl, { message: 'Escreva as regras em HCL' });
  });
  protected readonly aberta = signal<string | null>(null);
  protected readonly embutida = signal(false);
  protected readonly confirmandoExclusao = signal(false);
  protected readonly salvando = signal(false);

  protected readonly politicasParaToken = computed(() =>
    (this.nomes() ?? []).filter((n) => n !== 'root'),
  );

  // ---------- Tokens ----------
  protected readonly tokens = signal<TokenResumo[] | null>(null);
  protected readonly selecionadas = signal<string[]>(['lab-leitor-app']);
  protected readonly pedidoToken = signal({ ttl: '15m', nomeExibicao: 'leitor', usos: 0 });
  protected readonly tokenForm = form(this.pedidoToken, (t) => {
    required(t.ttl, { message: 'Informe o TTL' });
    pattern(t.ttl, /^[0-9]+[smh]$/, { message: 'TTL: número + s, m ou h (ex.: 15m)' });
    min(t.usos, 0, { message: 'Usos: 0 (ilimitado) ou mais' });
  });
  protected readonly tokenCriado = signal<TokenCriado | null>(null);
  protected readonly confirmandoRevogar = signal<string | null>(null);

  // ---------- Teste de acesso ----------
  protected readonly teste = signal<{
    token: string;
    operacao: OperacaoTeste;
    caminho: string;
    corpo: string;
  }>({ token: '', operacao: 'LER', caminho: 'secret/data/lab/app/config', corpo: '' });
  protected readonly testeForm = form(this.teste, (t) => {
    required(t.token, { message: 'Cole um token (ou crie um acima)' });
    required(t.caminho, { message: 'Informe o caminho da API' });
  });
  protected readonly erroCorpo = computed(() => {
    const corpo = this.teste().corpo.trim();
    if (!corpo) return null;
    try {
      JSON.parse(corpo);
      return null;
    } catch {
      return 'O corpo precisa ser JSON válido (ou ficar vazio).';
    }
  });
  protected readonly resultadoTeste = signal<TesteAcesso | null>(null);
  protected readonly testando = signal(false);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'LIST /v1/sys/policies/acl',
      cli: 'bao policy list',
      descricao: 'Nomes das políticas ACL.',
    },
    {
      endpoint: 'GET /v1/sys/policies/acl/:nome',
      cli: 'bao policy read lab-leitor-app',
      descricao: 'O HCL de uma política.',
    },
    {
      endpoint: 'PUT /v1/sys/policies/acl/:nome',
      cli: 'bao policy write lab-leitor-app politica.hcl',
      descricao: 'Cria ou substitui (vale na hora para tokens existentes).',
    },
    {
      endpoint: 'DELETE /v1/sys/policies/acl/:nome',
      cli: 'bao policy delete lab-leitor-app',
      descricao: 'Remove a política.',
    },
    {
      endpoint: 'POST /v1/auth/token/create',
      cli: 'bao token create -policy=lab-leitor-app -ttl=15m',
      descricao: 'Cria um token filho com as políticas escolhidas.',
    },
    {
      endpoint: 'LIST /v1/auth/token/accessors',
      cli: 'bao list auth/token/accessors',
      descricao: 'Accessors de todos os tokens (o token em si não aparece).',
    },
    {
      endpoint: 'POST /v1/auth/token/revoke-accessor',
      cli: 'bao token revoke -accessor <accessor>',
      descricao: 'Revoga um token (e os filhos) pelo accessor.',
    },
    {
      endpoint: 'POST /v1/sys/capabilities-self',
      cli: 'bao token capabilities secret/data/lab/app/config',
      descricao: 'O que o token atual pode fazer num caminho.',
    },
  ];

  constructor() {
    this.carregarPoliticas();
    this.carregarTokens();
  }

  private async executar(acao: () => Promise<void>): Promise<void> {
    this.erro.set(null);
    this.aviso.set(null);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    }
  }

  // ---------- Políticas ----------
  protected carregarPoliticas(): void {
    this.politicasApi.nomes().subscribe({
      next: (r) => this.nomes.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected abrir(nome: string): void {
    this.confirmandoExclusao.set(false);
    void this.executar(async () => {
      const r = await firstValueFrom(this.politicasApi.politica(nome));
      this.politica.set({ nome: r.dados.nome, hcl: r.dados.hcl });
      this.aberta.set(r.dados.nome);
      this.embutida.set(r.dados.embutida);
    });
  }

  protected novaPolitica(modelo?: Modelo): void {
    this.confirmandoExclusao.set(false);
    this.aberta.set(null);
    this.embutida.set(false);
    this.politica.set(modelo ? { nome: modelo.nome, hcl: modelo.hcl } : { nome: '', hcl: '' });
  }

  protected salvar(evento: Event): void {
    evento.preventDefault();
    submit(this.politicaForm, async () => {
      const { nome, hcl } = this.politica();
      this.salvando.set(true);
      await this.executar(async () => {
        const r = await firstValueFrom(this.politicasApi.salvar(nome, hcl));
        this.politica.set({ nome: r.dados.nome, hcl: r.dados.hcl });
        this.aberta.set(r.dados.nome);
        this.embutida.set(r.dados.embutida);
        this.aviso.set(
          `Política ${nome} gravada. Tokens que já a usam passam a seguir a nova versão na hora.`,
        );
        this.carregarPoliticas();
      });
      this.salvando.set(false);
      return undefined;
    });
  }

  protected excluir(): void {
    const nome = this.aberta();
    if (!nome || this.embutida()) return;
    if (!this.confirmandoExclusao()) {
      this.confirmandoExclusao.set(true);
      return;
    }
    this.confirmandoExclusao.set(false);
    void this.executar(async () => {
      await firstValueFrom(this.politicasApi.excluir(nome));
      this.aviso.set(`Política ${nome} excluída. Tokens que a citavam perdem essas permissões.`);
      this.novaPolitica();
      this.selecionadas.update((lista) => lista.filter((n) => n !== nome));
      this.carregarPoliticas();
    });
  }

  // ---------- Tokens ----------
  protected carregarTokens(): void {
    this.tokensApi.tokens().subscribe({
      next: (r) => this.tokens.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected alternarPolitica(nome: string, evento: Event): void {
    const marcado = (evento.target as HTMLInputElement).checked;
    this.selecionadas.update((lista) =>
      marcado ? [...lista, nome] : lista.filter((n) => n !== nome),
    );
  }

  protected criarToken(evento: Event): void {
    evento.preventDefault();
    submit(this.tokenForm, async () => {
      const { ttl, nomeExibicao, usos } = this.pedidoToken();
      await this.executar(async () => {
        const r = await firstValueFrom(
          this.tokensApi.criar({
            politicas: this.selecionadas(),
            ttl,
            nomeExibicao: nomeExibicao.trim(),
            usos: Number(usos) || 0,
          }),
        );
        this.tokenCriado.set(r.dados);
        this.teste.update((t) => ({ ...t, token: r.dados.token }));
        this.resultadoTeste.set(null);
        this.carregarTokens();
      });
      return undefined;
    });
  }

  protected revogar(accessor: string): void {
    if (this.confirmandoRevogar() !== accessor) {
      this.confirmandoRevogar.set(accessor);
      return;
    }
    this.confirmandoRevogar.set(null);
    void this.executar(async () => {
      await firstValueFrom(this.tokensApi.revogar(accessor));
      if (this.tokenCriado()?.accessor === accessor) {
        this.aviso.set(
          'Token revogado. Teste de novo: agora o OpenBao responde 403 para qualquer caminho.',
        );
      } else {
        this.aviso.set('Token revogado.');
      }
      this.carregarTokens();
    });
  }

  /** O token raiz do lab é usado pelo backend: revogá-lo quebraria todas as páginas. */
  protected podeRevogar(t: TokenResumo): boolean {
    return !t.politicas.includes('root');
  }

  // ---------- Teste ----------
  protected usarExemplo(exemplo: Exemplo): void {
    this.teste.update((t) => ({
      ...t,
      operacao: exemplo.operacao,
      caminho: exemplo.caminho,
      corpo: exemplo.corpo,
    }));
    this.resultadoTeste.set(null);
  }

  protected testar(evento: Event): void {
    evento.preventDefault();
    submit(this.testeForm, async () => {
      if (this.erroCorpo()) return undefined;
      const t = this.teste();
      this.testando.set(true);
      await this.executar(async () => {
        const r = await firstValueFrom(
          this.tokensApi.testar({
            token: t.token.trim(),
            operacao: t.operacao,
            caminho: t.caminho.trim().replace(/^\/?(v1\/)?/, ''),
            corpo: t.corpo.trim() || null,
          }),
        );
        this.resultadoTeste.set(r.dados);
      });
      this.testando.set(false);
      return undefined;
    });
  }
}

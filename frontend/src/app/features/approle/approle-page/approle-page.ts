import { DatePipe, KeyValuePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import {
  Embrulho,
  Login,
  OperacaoTeste,
  PapelAppRole,
  TesteAcesso,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarSegundos } from '../../../core/util/formatos';
import { criarRelogio, ttlRestante } from '../../../core/util/relogio';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { TokensApi } from '../../politicas/tokens-api';
import { AppRoleApi } from '../approle-api';

interface UsoToken {
  id: string;
  rotulo: string;
  operacao: OperacaoTeste;
  caminho: string;
  corpo: string | null;
  esperado: string;
}

interface ResultadoUso {
  uso: UsoToken;
  resultado: TesteAcesso;
}

const USOS: UsoToken[] = [
  {
    id: 'ler-config',
    rotulo: 'Ler a configuração da app',
    operacao: 'LER',
    caminho: 'secret/data/lab/app/config',
    corpo: null,
    esperado: 'permitido',
  },
  {
    id: 'cifrar',
    rotulo: 'Cifrar um cartão',
    operacao: 'ESCREVER',
    caminho: 'transit/encrypt/lab-pagamentos',
    corpo: '{"plaintext":"b2k="}',
    esperado: 'permitido',
  },
  {
    id: 'ler-outro',
    rotulo: 'Ler segredo de outra app',
    operacao: 'LER',
    caminho: 'secret/data/lab/outro',
    corpo: null,
    esperado: 'negado',
  },
];

@Component({
  selector: 'app-approle-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, DatePipe, KeyValuePipe, BotaoCopiar],
  templateUrl: './approle-page.html',
  styleUrl: './approle-page.scss',
  host: { class: 'pagina', 'data-tipo': 'approle' },
})
export class AppRolePage {
  private readonly api = inject(AppRoleApi);
  private readonly tokensApi = inject(TokensApi);
  protected readonly agora = criarRelogio();

  protected readonly formatarSegundos = formatarSegundos;
  protected readonly usos = USOS;

  protected readonly papel = signal<PapelAppRole | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  // Passo 2: gerar secret_id
  protected readonly geracao = signal({ embrulhar: true, ttlEmbrulho: '60s' });
  protected readonly geracaoForm = form(this.geracao, (g) => {
    required(g.ttlEmbrulho, { message: 'Informe o TTL do embrulho' });
    pattern(g.ttlEmbrulho, /^[0-9]+[smh]$/, { message: 'Use número + s, m ou h (ex.: 60s)' });
  });
  protected readonly embrulho = signal<(Embrulho & { recebidoEm: number }) | null>(null);
  protected readonly consulta = signal<Embrulho | null>(null);
  protected readonly aberturas = signal(0);
  protected readonly erroAbertura = signal<string | null>(null);
  protected readonly secretIdDireto = signal(false);

  protected readonly ttlEmbrulho = computed(() => {
    const e = this.embrulho();
    return e ? ttlRestante(e.ttlSegundos, e.recebidoEm, this.agora()) : 0;
  });

  // Passo 4: login
  protected readonly credenciais = signal({ roleId: '', secretId: '' });
  protected readonly loginForm = form(this.credenciais, (c) => {
    required(c.roleId, { message: 'Informe o role_id' });
    required(c.secretId, { message: 'Gere ou cole um secret_id' });
  });
  protected readonly login = signal<(Login & { recebidoEm: number }) | null>(null);
  protected readonly logins = signal(0);
  protected readonly erroLogin = signal<string | null>(null);
  protected readonly ttlLogin = computed(() => {
    const l = this.login();
    return l ? ttlRestante(l.ttlSegundos, l.recebidoEm, this.agora()) : 0;
  });

  // Passo 5: usar o token
  protected readonly resultados = signal<ResultadoUso[]>([]);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /v1/auth/approle/role/:papel/role-id',
      cli: 'bao read auth/approle/role/app-pagamentos/role-id',
      descricao: 'O identificador fixo do papel (“usuário”).',
    },
    {
      endpoint: 'POST /v1/auth/approle/role/:papel/secret-id',
      cli: 'bao write -f auth/approle/role/app-pagamentos/secret-id',
      descricao: 'Gera um secret_id novo (“senha” de uso limitado).',
    },
    {
      endpoint: 'header X-Vault-Wrap-TTL',
      cli: 'bao write -wrap-ttl=60s -f auth/approle/role/app-pagamentos/secret-id',
      descricao: 'Pede a resposta embrulhada num token de uso único.',
    },
    {
      endpoint: 'POST /v1/sys/wrapping/lookup',
      cli: 'bao write sys/wrapping/lookup token=s.xxx',
      descricao: 'Confere de onde veio o embrulho sem abri-lo.',
    },
    {
      endpoint: 'POST /v1/sys/wrapping/unwrap',
      cli: 'bao unwrap s.xxx',
      descricao: 'Abre o embrulho. Só funciona uma vez.',
    },
    {
      endpoint: 'POST /v1/auth/approle/login',
      cli: 'bao write auth/approle/login role_id=... secret_id=...',
      descricao: 'Troca role_id + secret_id por um token.',
    },
  ];

  constructor() {
    this.api.papeis().subscribe({
      next: (r) => {
        const papel = r.dados[0] ?? null;
        this.papel.set(papel);
        if (papel) this.credenciais.update((c) => ({ ...c, roleId: papel.roleId }));
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private async executar(acao: () => Promise<void>, destinoErro = this.erro): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    destinoErro.set(null);
    try {
      await acao();
    } catch (e) {
      destinoErro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }

  protected gerar(evento: Event): void {
    evento.preventDefault();
    const papel = this.papel();
    if (!papel) return;
    submit(this.geracaoForm, async () => {
      const { embrulhar, ttlEmbrulho } = this.geracao();
      await this.executar(async () => {
        const r = await firstValueFrom(this.api.gerarSecretId(papel.nome, embrulhar, ttlEmbrulho));
        this.consulta.set(null);
        this.aberturas.set(0);
        this.erroAbertura.set(null);
        this.login.set(null);
        this.erroLogin.set(null);
        this.logins.set(0);
        this.resultados.set([]);
        if (r.dados.embrulho) {
          this.embrulho.set({ ...r.dados.embrulho, recebidoEm: Date.now() });
          this.secretIdDireto.set(false);
          this.credenciais.update((c) => ({ ...c, secretId: '' }));
        } else {
          this.embrulho.set(null);
          this.secretIdDireto.set(true);
          this.credenciais.update((c) => ({ ...c, secretId: r.dados.secretId ?? '' }));
        }
      });
      return undefined;
    });
  }

  protected consultar(): void {
    const e = this.embrulho();
    if (!e) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.consultarEmbrulho(e.token));
      this.consulta.set(r.dados);
    }, this.erroAbertura);
  }

  protected abrir(): void {
    const e = this.embrulho();
    if (!e) return;
    this.aberturas.update((n) => n + 1);
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.abrirEmbrulho(e.token));
      this.credenciais.update((c) => ({ ...c, secretId: r.dados.secretId ?? '' }));
    }, this.erroAbertura);
  }

  protected entrar(evento: Event): void {
    evento.preventDefault();
    submit(this.loginForm, async () => {
      const { roleId, secretId } = this.credenciais();
      this.logins.update((n) => n + 1);
      await this.executar(async () => {
        const r = await firstValueFrom(this.api.login(roleId.trim(), secretId.trim()));
        this.login.set({ ...r.dados, recebidoEm: Date.now() });
        this.resultados.set([]);
      }, this.erroLogin);
      return undefined;
    });
  }

  protected usar(uso: UsoToken): void {
    const l = this.login();
    if (!l) return;
    void this.executar(async () => {
      const r = await firstValueFrom(
        this.tokensApi.testar({
          token: l.token,
          operacao: uso.operacao,
          caminho: uso.caminho,
          corpo: uso.corpo,
        }),
      );
      this.resultados.update((lista) => [
        { uso, resultado: r.dados },
        ...lista.filter((x) => x.uso.id !== uso.id),
      ]);
    });
  }

  protected resultadoDe(uso: UsoToken): TesteAcesso | null {
    return this.resultados().find((r) => r.uso.id === uso.id)?.resultado ?? null;
  }
}

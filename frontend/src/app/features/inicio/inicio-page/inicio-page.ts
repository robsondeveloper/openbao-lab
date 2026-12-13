import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Credenciais, Preparacao, SituacaoPasso, Status } from '../../../core/api/modelos';
import { ServidorStatus } from '../../../core/api/servidor-status';
import { MODULOS } from '../../../core/modulos';
import { mensagemDeErro } from '../../../core/util/erros';
import { mascarar } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { TipoTag } from '../../../shared/ui/tipo-tag/tipo-tag';
import { SistemaApi } from '../sistema-api';

const ROTULO_SITUACAO: Record<SituacaoPasso, string> = {
  CRIADO: 'criado',
  JA_EXISTIA: 'já existia',
  ATUALIZADO: 'atualizado',
};

@Component({
  selector: 'app-inicio-page',
  imports: [PaginaCabecalho, TabelaEndpoints, TipoTag, RouterLink, BotaoCopiar],
  templateUrl: './inicio-page.html',
  styleUrl: './inicio-page.scss',
  host: { class: 'pagina', 'data-tipo': 'sys' },
})
export class InicioPage {
  private readonly api = inject(SistemaApi);
  private readonly servidor = inject(ServidorStatus);

  protected readonly modulos = MODULOS.filter((m) => m.rota !== '');
  protected readonly status = signal<Status | null>(null);
  protected readonly carregando = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly preparacao = signal<{ titulo: string; dados: Preparacao } | null>(null);
  protected readonly confirmandoRecriar = signal(false);

  protected readonly credenciais = signal<Credenciais | null>(null);
  protected readonly tokenVisivel = signal(false);

  protected readonly rotuloSituacao = ROTULO_SITUACAO;
  protected readonly mascarar = mascarar;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /v1/sys/seal-status',
      cli: 'bao status',
      descricao: 'Inicializado? Selado? Quantas partes da chave faltam? Não exige token.',
    },
    {
      endpoint: 'GET /v1/sys/mounts',
      cli: 'bao secrets list',
      descricao: 'Engines de segredos montadas e seus caminhos.',
    },
    {
      endpoint: 'POST /v1/sys/mounts/:caminho',
      cli: 'bao secrets enable -path=secret kv-v2',
      descricao: 'Monta uma engine num caminho.',
    },
    {
      endpoint: 'GET /v1/sys/auth',
      cli: 'bao auth list',
      descricao: 'Métodos de autenticação habilitados (token, approle…).',
    },
    {
      endpoint: 'GET /v1/sys/audit',
      cli: 'bao audit list',
      descricao: 'Dispositivos de auditoria ativos.',
    },
    {
      endpoint: 'GET /v1/sys/health',
      cli: 'curl $BAO_ADDR/v1/sys/health',
      descricao: 'Saúde para balanceadores: 200, 501 (não inicializado) ou 503 (selado).',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.status().subscribe({
      next: (r) => {
        this.status.set(r.dados);
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }

  protected preparar(): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.preparacao.set(null);
    this.api.preparar().subscribe({
      next: (r) => {
        this.preparacao.set({ titulo: 'Configuração reaplicada', dados: r.dados });
        this.ocupado.set(false);
        this.carregar();
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  protected recriar(): void {
    if (!this.confirmandoRecriar()) {
      this.confirmandoRecriar.set(true);
      return;
    }
    this.confirmandoRecriar.set(false);
    this.ocupado.set(true);
    this.erro.set(null);
    this.preparacao.set(null);
    this.api.recriar().subscribe({
      next: (r) => {
        this.preparacao.set({ titulo: 'Laboratório recriado do zero', dados: r.dados });
        this.ocupado.set(false);
        this.carregar();
        this.servidor.verificar();
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  protected mostrarCredenciais(): void {
    if (this.credenciais()) {
      this.tokenVisivel.update((v) => !v);
      return;
    }
    this.api.credenciais().subscribe({
      next: (r) => {
        this.credenciais.set(r.dados);
        this.tokenVisivel.set(true);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

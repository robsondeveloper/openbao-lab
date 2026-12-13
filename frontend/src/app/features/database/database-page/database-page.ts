import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import {
  ConfiguracaoBanco,
  CredencialBanco,
  Lease,
  TesteConexao,
  UsuarioBanco,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarSegundos } from '../../../core/util/formatos';
import { criarRelogio, ttlRestante } from '../../../core/util/relogio';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { DatabaseApi } from '../database-api';

interface CredencialViva extends CredencialBanco {
  recebidaEm: number;
  revogada: boolean;
}

const INCREMENTO_RENOVACAO = 300;

@Component({
  selector: 'app-database-page',
  imports: [PaginaCabecalho, TabelaEndpoints, DatePipe, DecimalPipe, BotaoCopiar],
  templateUrl: './database-page.html',
  styleUrl: './database-page.scss',
  host: { class: 'pagina', 'data-tipo': 'database' },
})
export class DatabasePage {
  private readonly api = inject(DatabaseApi);
  protected readonly agora = criarRelogio();

  protected readonly configuracao = signal<ConfiguracaoBanco | null>(null);
  protected readonly credencial = signal<CredencialViva | null>(null);
  protected readonly teste = signal<TesteConexao | null>(null);
  protected readonly leases = signal<Lease[] | null>(null);
  private readonly leasesRecebidosEm = signal(Date.now());
  protected readonly usuarios = signal<UsuarioBanco[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly ttlCredencial = computed(() => {
    const c = this.credencial();
    if (!c) return 0;
    return ttlRestante(c.duracaoSegundos, c.recebidaEm, this.agora());
  });

  protected readonly leasesVivos = computed(() =>
    (this.leases() ?? []).map((l) => ({
      ...l,
      restante: ttlRestante(l.ttlSegundos, this.leasesRecebidosEm(), this.agora()),
    })),
  );

  protected readonly formatarSegundos = formatarSegundos;
  protected readonly incremento = INCREMENTO_RENOVACAO;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/database/config/:conexao',
      cli: 'bao write database/config/loja plugin_name=postgresql-database-plugin ...',
      descricao: 'Ensina ao OpenBao como chegar ao banco e com qual usuário “raiz”.',
    },
    {
      endpoint: 'POST /v1/database/roles/:papel',
      cli: 'bao write database/roles/leitura creation_statements=... default_ttl=2m',
      descricao: 'O SQL que cria cada usuário e por quanto tempo ele vale.',
    },
    {
      endpoint: 'GET /v1/database/creds/:papel',
      cli: 'bao read database/creds/leitura',
      descricao: 'Gera um usuário novo agora e devolve usuário, senha e lease.',
    },
    {
      endpoint: 'LIST /v1/sys/leases/lookup/database/creds/:papel',
      cli: 'bao list sys/leases/lookup/database/creds/leitura',
      descricao: 'Leases ativos de um papel.',
    },
    {
      endpoint: 'PUT /v1/sys/leases/lookup',
      cli: 'bao lease lookup <lease_id>',
      descricao: 'Detalhes de um lease: emissão e expiração.',
    },
    {
      endpoint: 'PUT /v1/sys/leases/renew',
      cli: 'bao lease renew -increment=5m <lease_id>',
      descricao: 'Estende o prazo (até o max_ttl do papel).',
    },
    {
      endpoint: 'PUT /v1/sys/leases/revoke',
      cli: 'bao lease revoke <lease_id>',
      descricao: 'Encerra agora: o OpenBao apaga o usuário no banco.',
    },
  ];

  constructor() {
    this.api.configuracao().subscribe({
      next: (r) => this.configuracao.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.carregarLeases();
    this.carregarUsuarios();
  }

  protected carregarLeases(): void {
    this.api.leases().subscribe({
      next: (r) => {
        this.leases.set(r.dados);
        this.leasesRecebidosEm.set(Date.now());
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected carregarUsuarios(): void {
    this.api.usuarios().subscribe({
      next: (r) => this.usuarios.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private atualizarVisoes(): void {
    this.carregarLeases();
    this.carregarUsuarios();
  }

  private async executar(acao: () => Promise<void>): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    this.aviso.set(null);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }

  protected gerar(papel: string): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.gerarCredencial(papel));
      this.credencial.set({ ...r.dados, recebidaEm: Date.now(), revogada: false });
      this.teste.set(null);
      this.atualizarVisoes();
    });
  }

  protected testar(): void {
    const c = this.credencial();
    if (!c) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.testar(c.usuario, c.senha));
      this.teste.set(r.dados);
    });
  }

  protected renovar(leaseId: string): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.renovar(leaseId, INCREMENTO_RENOVACAO));
      const c = this.credencial();
      if (c && c.leaseId === leaseId) {
        this.credencial.set({ ...c, duracaoSegundos: r.dados.ttlSegundos, recebidaEm: Date.now() });
      }
      this.aviso.set(
        `Lease renovado: vale mais ${formatarSegundos(r.dados.ttlSegundos)} (limitado pelo max_ttl).`,
      );
      this.atualizarVisoes();
    });
  }

  protected revogar(leaseId: string): void {
    void this.executar(async () => {
      await firstValueFrom(this.api.revogar(leaseId));
      const c = this.credencial();
      if (c && c.leaseId === leaseId) {
        this.credencial.set({ ...c, revogada: true });
      }
      this.aviso.set(
        'Lease revogado: o OpenBao executou DROP ROLE no Postgres. Teste o login de novo.',
      );
      this.atualizarVisoes();
    });
  }

  /** "database/creds/leitura/W3WC8u..." → "W3WC8u…" para caber na tabela. */
  protected idCurto(leaseId: string): string {
    const final = leaseId.split('/').pop() ?? leaseId;
    return final.length > 10 ? final.slice(0, 10) + '…' : final;
  }
}

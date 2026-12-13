import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ChaveSelo, Selo } from '../../../core/api/modelos';
import { ServidorStatus } from '../../../core/api/servidor-status';
import { mensagemDeErro } from '../../../core/util/erros';
import { mascarar } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { SeloApi } from '../selo-api';

@Component({
  selector: 'app-selo-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField],
  templateUrl: './selo-page.html',
  styleUrl: './selo-page.scss',
  host: { class: 'pagina', 'data-tipo': 'sys' },
})
export class SeloPage {
  private readonly api = inject(SeloApi);
  private readonly servidor = inject(ServidorStatus);

  protected readonly selo = signal<Selo | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly confirmandoSelar = signal(false);
  /** Índices (1..n) das partes já enviadas nesta rodada de deslacre. */
  protected readonly enviadas = signal<ReadonlySet<number>>(new Set());

  protected readonly manual = signal({ chave: '' });
  protected readonly manualForm = form(this.manual, (m) => {
    required(m.chave, { message: 'Cole uma parte da chave (base64)' });
  });

  /** Uma "vaga" por parte necessária: preenchida conforme o progresso. */
  protected readonly vagas = computed(() => {
    const s = this.selo();
    if (!s) return [];
    return Array.from({ length: s.limite }, (_, i) => i < s.progresso);
  });

  protected readonly mascarar = mascarar;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /v1/sys/seal-status',
      cli: 'bao status',
      descricao: 'Estado do selo, limite (t), total de partes (n) e progresso.',
    },
    {
      endpoint: 'POST /v1/sys/init',
      cli: 'bao operator init -key-shares=5 -key-threshold=3',
      descricao:
        'Inicializa: gera a chave raiz, divide em partes e devolve o token raiz. Só uma vez.',
    },
    {
      endpoint: 'POST /v1/sys/unseal',
      cli: 'bao operator unseal <parte>',
      descricao: 'Entrega uma parte. Ao atingir o limite, o cofre abre.',
    },
    {
      endpoint: 'POST /v1/sys/unseal {"reset":true}',
      cli: 'bao operator unseal -reset',
      descricao: 'Descarta as partes já enviadas nesta rodada.',
    },
    {
      endpoint: 'POST /v1/sys/seal',
      cli: 'bao operator seal',
      descricao: 'Fecha o cofre na hora (exige sudo/root). A chave sai da memória.',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.api.selo().subscribe({
      next: (r) => this.aplicar(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected selar(): void {
    if (!this.confirmandoSelar()) {
      this.confirmandoSelar.set(true);
      return;
    }
    this.confirmandoSelar.set(false);
    this.executar(
      () => firstValueFrom(this.api.selar()),
      'Cofre selado. Agora qualquer leitura devolve 503.',
    );
  }

  protected reiniciar(): void {
    this.executar(
      () => firstValueFrom(this.api.reiniciar()),
      'Progresso descartado: comece de novo.',
    );
  }

  protected enviar(chave: ChaveSelo): void {
    this.executar(async () => {
      const r = await firstValueFrom(this.api.deslacrar(chave.chave));
      this.enviadas.update((s) => new Set([...s, chave.indice]));
      return r;
    });
  }

  protected enviarManual(evento: Event): void {
    evento.preventDefault();
    submit(this.manualForm, async () => {
      const chave = this.manual().chave.trim();
      await this.executar(() => firstValueFrom(this.api.deslacrar(chave)));
      return undefined;
    });
  }

  /** Envia as partes uma a uma, em sequência, até o cofre abrir — como 3 guardiões em fila. */
  protected async automatico(): Promise<void> {
    const s = this.selo();
    if (!s) return;
    this.ocupado.set(true);
    this.erro.set(null);
    this.aviso.set(null);
    try {
      for (const chave of s.chaves) {
        if (!this.selo()?.selado) break;
        if (this.enviadas().has(chave.indice)) continue;
        const r = await firstValueFrom(this.api.deslacrar(chave.chave));
        this.enviadas.update((set) => new Set([...set, chave.indice]));
        this.aplicar(r.dados);
      }
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
      this.servidor.verificar();
    }
  }

  private async executar(acao: () => Promise<{ dados: Selo }>, mensagem?: string): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    this.aviso.set(null);
    try {
      const r = await acao();
      this.aplicar(r.dados);
      if (mensagem) this.aviso.set(mensagem);
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
      this.servidor.verificar();
    }
  }

  private aplicar(selo: Selo): void {
    const anterior = this.selo();
    this.selo.set(selo);
    if (!selo.selado || selo.progresso === 0) {
      this.enviadas.set(new Set());
    }
    if (anterior?.selado && !selo.selado) {
      this.aviso.set('Cofre aberto! O OpenBao reconstruiu a chave raiz e voltou a atender.');
    }
  }
}

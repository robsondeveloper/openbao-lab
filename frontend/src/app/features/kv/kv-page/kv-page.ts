import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { EstadoVersao, Metadados, Segredo, SegredoResumo } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { AcaoVersao, KvApi } from '../kv-api';

interface Par {
  id: number;
  chave: string;
  valor: string;
}

const CAMINHO_VALIDO = /^[A-Za-z0-9_.-]+(\/[A-Za-z0-9_.-]+)*$/;
const CHAVE_VALIDA = /^[A-Za-z0-9_.-]{1,60}$/;

const ROTULO_ESTADO: Record<EstadoVersao, string> = {
  ATIVA: 'ativa',
  EXCLUIDA: 'excluída',
  DESTRUIDA: 'destruída',
};

@Component({
  selector: 'app-kv-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, DatePipe],
  templateUrl: './kv-page.html',
  styleUrl: './kv-page.scss',
  host: { class: 'pagina', 'data-tipo': 'kv' },
})
export class KvPage {
  private readonly api = inject(KvApi);
  private sequencia = 2;

  protected readonly lista = signal<SegredoResumo[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);

  // ---------- Editor ----------
  protected readonly edicao = signal({ caminho: 'lab/app/config', cas: '' });
  protected readonly edicaoForm = form(this.edicao, (e) => {
    required(e.caminho, { message: 'Informe o caminho (ex.: lab/app/config)' });
    pattern(e.caminho, CAMINHO_VALIDO, {
      message: 'Use letras, números, _ . - separados por /, sem / no início ou no fim',
    });
    pattern(e.cas, /^\d*$/, { message: 'CAS é um número inteiro ≥ 0 (ou vazio)' });
  });
  protected readonly pares = signal<Par[]>([
    { id: 1, chave: 'usuario', valor: 'app_pagamentos' },
    { id: 2, chave: 'senha', valor: 'S3nh@-de-exemplo' },
  ]);
  protected readonly erroPares = computed(() => {
    const pares = this.pares();
    if (!pares.length) return 'Adicione ao menos um par chave = valor.';
    if (pares.length > 20) return 'No máximo 20 pares.';
    const invalida = pares.find((p) => !CHAVE_VALIDA.test(p.chave));
    if (invalida)
      return `Chave inválida: "${invalida.chave}" (use letras, números, _ . -, até 60).`;
    const nomes = pares.map((p) => p.chave);
    if (new Set(nomes).size !== nomes.length) return 'Há chaves repetidas.';
    if (pares.some((p) => p.valor.length > 2000)) return 'Cada valor pode ter até 2000 caracteres.';
    return null;
  });
  protected readonly gravando = signal(false);

  // ---------- Visualização ----------
  protected readonly segredo = signal<Segredo | null>(null);
  protected readonly metadados = signal<Metadados | null>(null);
  protected readonly confirmandoApagar = signal(false);
  protected readonly confirmandoDestruir = signal<number | null>(null);
  protected readonly paresSegredo = computed(() => Object.entries(this.segredo()?.dados ?? {}));

  protected readonly rotuloEstado = ROTULO_ESTADO;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/secret/data/:caminho',
      cli: 'bao kv put -mount=secret lab/app/config usuario=x',
      descricao: 'Grava uma nova versão (aceita options.cas).',
    },
    {
      endpoint: 'GET /v1/secret/data/:caminho?version=N',
      cli: 'bao kv get -mount=secret -version=N lab/app/config',
      descricao: 'Lê a versão atual ou uma versão específica.',
    },
    {
      endpoint: 'LIST /v1/secret/metadata/:pasta',
      cli: 'bao kv list -mount=secret lab',
      descricao: 'Lista chaves de uma pasta (terminam em / quando são pastas).',
    },
    {
      endpoint: 'GET /v1/secret/metadata/:caminho',
      cli: 'bao kv metadata get -mount=secret lab/app/config',
      descricao: 'Histórico de versões e configuração do segredo.',
    },
    {
      endpoint: 'POST /v1/secret/delete/:caminho',
      cli: 'bao kv delete -mount=secret -versions=2 lab/app/config',
      descricao: 'Exclusão reversível (soft delete) de versões.',
    },
    {
      endpoint: 'POST /v1/secret/undelete/:caminho',
      cli: 'bao kv undelete -mount=secret -versions=2 lab/app/config',
      descricao: 'Restaura versões excluídas.',
    },
    {
      endpoint: 'PUT /v1/secret/destroy/:caminho',
      cli: 'bao kv destroy -mount=secret -versions=2 lab/app/config',
      descricao: 'Apaga o conteúdo da versão para sempre.',
    },
    {
      endpoint: 'DELETE /v1/secret/metadata/:caminho',
      cli: 'bao kv metadata delete -mount=secret lab/app/config',
      descricao: 'Remove o segredo inteiro, com todas as versões.',
    },
  ];

  constructor() {
    this.carregarLista();
  }

  protected carregarLista(): void {
    this.api.segredos().subscribe({
      next: (r) => this.lista.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  /** Divide "lab/app/config" em pasta "lab/app/" e nome "config" para a lista em árvore. */
  protected partes(caminho: string): { pasta: string; nome: string } {
    const i = caminho.lastIndexOf('/');
    return i < 0
      ? { pasta: '', nome: caminho }
      : { pasta: caminho.slice(0, i + 1), nome: caminho.slice(i + 1) };
  }

  // ---------- Editor ----------
  protected adicionarPar(): void {
    this.pares.update((lista) => [...lista, { id: ++this.sequencia, chave: '', valor: '' }]);
  }

  protected removerPar(id: number): void {
    this.pares.update((lista) => lista.filter((p) => p.id !== id));
  }

  protected alterarPar(id: number, campo: 'chave' | 'valor', evento: Event): void {
    const valor = (evento.target as HTMLInputElement).value;
    this.pares.update((lista) => lista.map((p) => (p.id === id ? { ...p, [campo]: valor } : p)));
  }

  protected gravar(evento: Event): void {
    evento.preventDefault();
    submit(this.edicaoForm, async () => {
      if (this.erroPares()) return undefined;
      const { caminho, cas } = this.edicao();
      const dados = Object.fromEntries(this.pares().map((p) => [p.chave, p.valor]));
      this.gravando.set(true);
      this.erro.set(null);
      this.aviso.set(null);
      try {
        const r = await firstValueFrom(
          this.api.gravar(caminho, dados, cas === '' ? null : Number(cas)),
        );
        this.aviso.set(`Versão ${r.dados.versaoAtual} de ${caminho} gravada.`);
        this.edicao.update((e) => ({ ...e, cas: '' }));
        this.carregarLista();
        await this.abrir(caminho);
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      } finally {
        this.gravando.set(false);
      }
      return undefined;
    });
  }

  /** Copia o segredo aberto para o editor, com CAS = versão atual (atualização segura). */
  protected editarAtual(): void {
    const s = this.segredo();
    const m = this.metadados();
    if (!s?.dados || !m) return;
    this.edicao.set({ caminho: s.caminho, cas: String(m.versaoAtual) });
    this.pares.set(
      Object.entries(s.dados).map(([chave, valor]) => ({ id: ++this.sequencia, chave, valor })),
    );
  }

  // ---------- Visualização ----------
  protected async abrir(caminho: string, versao?: number): Promise<void> {
    this.confirmandoApagar.set(false);
    this.confirmandoDestruir.set(null);
    this.erro.set(null);
    try {
      const meta = await firstValueFrom(this.api.metadados(caminho));
      this.metadados.set(meta.dados);
      await this.lerVersao(caminho, versao);
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    }
  }

  protected mudarVersao(evento: Event): void {
    const m = this.metadados();
    if (!m) return;
    void this.lerVersao(m.caminho, Number((evento.target as HTMLSelectElement).value));
  }

  private async lerVersao(caminho: string, versao?: number): Promise<void> {
    try {
      const r = await firstValueFrom(this.api.segredo(caminho, versao));
      this.segredo.set(r.dados);
    } catch (e) {
      // Versão excluída/destruída: o OpenBao responde 404; mostramos o estado pelos metadados.
      if (e instanceof HttpErrorResponse && e.status === 404) {
        const v = this.metadados()?.versoes.find(
          (x) => x.versao === (versao ?? this.metadados()?.versaoAtual),
        );
        this.segredo.set({
          caminho,
          versao: v?.versao ?? versao ?? 0,
          dados: null,
          criadoEm: v?.criadoEm ?? '',
          excluidoEm: v?.excluidoEm ?? null,
          destruido: v?.destruido ?? false,
        });
      } else {
        this.erro.set(mensagemDeErro(e));
      }
    }
  }

  protected acaoVersao(acao: AcaoVersao, versao: number): void {
    const m = this.metadados();
    if (!m) return;
    if (acao === 'destruir' && this.confirmandoDestruir() !== versao) {
      this.confirmandoDestruir.set(versao);
      return;
    }
    this.confirmandoDestruir.set(null);
    this.erro.set(null);
    this.aviso.set(null);
    this.api.versoes(acao, m.caminho, [versao]).subscribe({
      next: (r) => {
        this.metadados.set(r.dados);
        const atual = this.segredo()?.versao ?? r.dados.versaoAtual;
        void this.lerVersao(m.caminho, atual);
        this.carregarLista();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected apagarTudo(): void {
    const m = this.metadados();
    if (!m) return;
    if (!this.confirmandoApagar()) {
      this.confirmandoApagar.set(true);
      return;
    }
    this.confirmandoApagar.set(false);
    this.api.apagarTudo(m.caminho).subscribe({
      next: () => {
        this.aviso.set(`${m.caminho} removido com todas as versões e metadados.`);
        this.metadados.set(null);
        this.segredo.set(null);
        this.carregarLista();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

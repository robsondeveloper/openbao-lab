import { Service, computed, signal } from '@angular/core';
import { Chamada } from '../api/modelos';

/** Uma linha do terminal: uma chamada à API do lab e as chamadas que ela fez ao OpenBao/Postgres. */
export interface EntradaTerminal {
  id: number;
  hora: Date;
  metodo: string;
  url: string;
  status: number | null;
  chamadas: Chamada[];
  duracaoMs: number | null;
  /** Erro sem envelope (ex.: backend fora do ar). */
  erro: string | null;
}

const LIMITE_ENTRADAS = 150;

@Service()
export class TerminalStore {
  private sequencia = 0;
  private readonly _entradas = signal<EntradaTerminal[]>([]);

  readonly entradas = this._entradas.asReadonly();
  /** Aberto por padrão em telas largas; no celular começa recolhido para não cobrir a página. */
  readonly aberto = signal(
    typeof window === 'undefined' || window.matchMedia('(min-width: 900px)').matches,
  );
  readonly totalOpenBao = computed(() =>
    this._entradas().reduce(
      (total, entrada) => total + entrada.chamadas.filter((c) => c.alvo === 'OPENBAO').length,
      0,
    ),
  );

  registrar(entrada: Omit<EntradaTerminal, 'id' | 'hora'>): void {
    const nova: EntradaTerminal = { ...entrada, id: ++this.sequencia, hora: new Date() };
    this._entradas.update((lista) => [...lista, nova].slice(-LIMITE_ENTRADAS));
  }

  limpar(): void {
    this._entradas.set([]);
  }

  alternar(): void {
    this.aberto.update((valor) => !valor);
  }
}

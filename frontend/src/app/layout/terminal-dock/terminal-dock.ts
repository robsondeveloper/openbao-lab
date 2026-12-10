import { DatePipe } from '@angular/common';
import { Component, ElementRef, afterRenderEffect, inject, viewChild } from '@angular/core';
import { Chamada } from '../../core/api/modelos';
import { TerminalStore } from '../../core/terminal/terminal-store';
import {
  faixaLatencia,
  formatarDuracao,
  formatarJson,
  larguraLatencia,
} from '../../core/util/formatos';

const PROMPT: Record<Chamada['alvo'], string> = {
  OPENBAO: 'bao>',
  POSTGRES: 'psql>',
  ARQUIVO: '$',
};

/**
 * O "fio": cada chamada à API do lab e, dentro dela, cada requisição HTTP que o backend fez ao
 * OpenBao (com o equivalente na CLI), cada SQL enviado ao Postgres e cada leitura de arquivo.
 */
@Component({
  selector: 'app-terminal-dock',
  imports: [DatePipe],
  templateUrl: './terminal-dock.html',
  styleUrl: './terminal-dock.scss',
})
export class TerminalDock {
  protected readonly terminal = inject(TerminalStore);
  private readonly log = viewChild<ElementRef<HTMLElement>>('log');

  protected readonly formatarDuracao = formatarDuracao;
  protected readonly larguraLatencia = larguraLatencia;
  protected readonly faixaLatencia = faixaLatencia;
  protected readonly formatarJson = formatarJson;

  constructor() {
    // Sempre mostra a entrada mais recente (rolagem para o fim) quando chega algo novo.
    afterRenderEffect(() => {
      this.terminal.entradas();
      const elemento = this.log()?.nativeElement;
      if (elemento) {
        elemento.scrollTop = elemento.scrollHeight;
      }
    });
  }

  protected prompt(chamada: Chamada): string {
    return PROMPT[chamada.alvo] ?? '>';
  }

  protected classeStatus(status: number | null): string {
    if (status === null) return 'status status--erro';
    if (status === 429) return 'status status--alerta';
    return status < 400 ? 'status status--ok' : 'status status--erro';
  }

  /** Linha secundária da chamada: "GET /v1/secret/data/x → 200 · root · 1.8 ms". */
  protected detalhe(chamada: Chamada): string {
    const partes = [`${chamada.metodo} ${chamada.caminho}`];
    if (chamada.status !== null) partes[0] += ` → ${chamada.status}`;
    if (chamada.identidade) partes.push(chamada.identidade);
    partes.push(formatarDuracao(chamada.duracaoMs));
    return partes.join(' · ');
  }
}

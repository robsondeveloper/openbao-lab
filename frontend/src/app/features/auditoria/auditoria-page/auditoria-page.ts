import { DatePipe } from '@angular/common';
import { Component, effect, inject, signal } from '@angular/core';
import { FormField, form, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { EventoAuditoria, HashAuditoria } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { AuditoriaApi } from '../auditoria-api';

const INTERVALO_AUTOMATICO_MS = 3000;

const ESTROFE_AUDITORIA = `# openbao/openbao.hcl
audit "file" "arquivo" {
  description = "Log de auditoria do OpenBao Lab"
  options {
    file_path = "/openbao/logs/audit.log"
    mode      = "0644"
  }
}`;

@Component({
  selector: 'app-auditoria-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, DatePipe],
  templateUrl: './auditoria-page.html',
  styleUrl: './auditoria-page.scss',
  host: { class: 'pagina', 'data-tipo': 'audit' },
})
export class AuditoriaPage {
  private readonly api = inject(AuditoriaApi);

  protected readonly estrofe = ESTROFE_AUDITORIA;
  protected readonly limites = ['20', '40', '100', '200'];

  protected readonly eventos = signal<EventoAuditoria[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly carregando = signal(false);
  protected readonly automatico = signal(false);
  protected readonly atualizadoEm = signal<number | null>(null);

  protected readonly filtros = signal({ filtro: '', limite: '40' });
  protected readonly filtrosForm = form(this.filtros);

  protected readonly pedidoHash = signal({ valor: 'S3nh@-de-exemplo' });
  protected readonly hashForm = form(this.pedidoHash, (h) => {
    required(h.valor, { message: 'Digite o valor que quer procurar no log' });
  });
  protected readonly hash = signal<HashAuditoria | null>(null);
  protected readonly erroHash = signal<string | null>(null);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /v1/sys/audit',
      cli: 'bao audit list -detailed',
      descricao: 'Dispositivos de auditoria ativos.',
    },
    {
      endpoint: 'POST /v1/sys/audit-hash/:dispositivo',
      cli: 'bao write sys/audit-hash/arquivo input=123',
      descricao: 'Calcula o HMAC que o dispositivo gravaria para um valor.',
    },
    {
      endpoint: 'arquivo /openbao/logs/audit.log',
      cli: 'docker exec openbao-lab-openbao tail -f /openbao/logs/audit.log',
      descricao: 'Uma linha JSON por requisição e por resposta.',
    },
  ];

  constructor() {
    this.carregar();
    effect((aoLimpar) => {
      if (!this.automatico()) return;
      const id = setInterval(() => this.carregar(true), INTERVALO_AUTOMATICO_MS);
      aoLimpar(() => clearInterval(id));
    });
  }

  protected carregar(silencioso = false): void {
    const { filtro, limite } = this.filtros();
    if (!silencioso) this.carregando.set(true);
    this.api.eventos(Number(limite), filtro, silencioso).subscribe({
      next: (r) => {
        this.eventos.set(r.dados);
        this.erro.set(null);
        this.atualizadoEm.set(Date.now());
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }

  protected aplicar(evento: Event): void {
    evento.preventDefault();
    this.carregar();
  }

  protected alternarAutomatico(evento: Event): void {
    this.automatico.set((evento.target as HTMLInputElement).checked);
  }

  protected calcularHash(evento: Event): void {
    evento.preventDefault();
    submit(this.hashForm, async () => {
      this.erroHash.set(null);
      try {
        const r = await firstValueFrom(this.api.hash(this.pedidoHash().valor));
        this.hash.set(r.dados);
      } catch (e) {
        this.erroHash.set(mensagemDeErro(e));
      }
      return undefined;
    });
  }

  /** Cor da linha conforme a operação (read, update, list, delete...). */
  protected classeOperacao(operacao: string): string {
    return ['read', 'list'].includes(operacao)
      ? 'leitura'
      : operacao === 'delete'
        ? 'remocao'
        : 'escrita';
  }
}

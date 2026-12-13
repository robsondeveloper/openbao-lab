import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Console, MetodoConsole } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarJson } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { ConsoleApi } from '../console-api';

interface PedidoForm {
  metodo: MetodoConsole;
  caminho: string;
  corpo: string;
  token: string;
}

interface Exemplo {
  rotulo: string;
  metodo: MetodoConsole;
  caminho: string;
  corpo: string;
}

interface ItemHistorico {
  id: number;
  hora: number;
  pedido: PedidoForm;
  status: number | null;
  bloqueado: boolean;
}

const LIMITE_HISTORICO = 12;

const METODOS: MetodoConsole[] = ['GET', 'POST', 'PUT', 'DELETE', 'LIST'];

const EXEMPLOS: Exemplo[] = [
  { rotulo: 'Engines montadas', metodo: 'GET', caminho: 'sys/mounts', corpo: '' },
  { rotulo: 'Segredos em lab/', metodo: 'LIST', caminho: 'secret/metadata/lab', corpo: '' },
  {
    rotulo: 'Política lab-leitor-app',
    metodo: 'GET',
    caminho: 'sys/policies/acl/lab-leitor-app',
    corpo: '',
  },
  {
    rotulo: 'Minhas capacidades',
    metodo: 'POST',
    caminho: 'sys/capabilities-self',
    corpo: '{"paths":["secret/data/lab/app/config","sys/seal"]}',
  },
  {
    rotulo: 'Leases de banco',
    metodo: 'LIST',
    caminho: 'sys/leases/lookup/database/creds/leitura',
    corpo: '',
  },
  { rotulo: 'Quem sou eu', metodo: 'GET', caminho: 'auth/token/lookup-self', corpo: '' },
  {
    rotulo: 'Bytes aleatórios',
    metodo: 'POST',
    caminho: 'sys/tools/random/32',
    corpo: '{"format":"hex"}',
  },
  {
    rotulo: 'Hash SHA-256',
    metodo: 'POST',
    caminho: 'sys/tools/hash/sha2-256',
    corpo: '{"input":"b2xhIG11bmRv","format":"hex"}',
  },
];

@Component({
  selector: 'app-console-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, DatePipe, BotaoCopiar],
  templateUrl: './console-page.html',
  styleUrl: './console-page.scss',
  host: { class: 'pagina', 'data-tipo': 'api' },
})
export class ConsolePage {
  private readonly api = inject(ConsoleApi);
  private sequencia = 0;

  protected readonly metodos = METODOS;
  protected readonly exemplos = EXEMPLOS;

  protected readonly pedido = signal<PedidoForm>({
    metodo: 'GET',
    caminho: 'sys/mounts',
    corpo: '',
    token: '',
  });
  protected readonly pedidoForm = form(this.pedido, (p) => {
    required(p.caminho, { message: 'Informe o caminho (ex.: sys/mounts)' });
  });
  protected readonly erroCorpo = computed(() => {
    const corpo = this.pedido().corpo.trim();
    if (!corpo) return null;
    try {
      JSON.parse(corpo);
      return null;
    } catch {
      return 'O corpo precisa ser JSON válido (ou ficar vazio).';
    }
  });

  protected readonly caminhoLimpo = computed(() => limparCaminho(this.pedido().caminho));
  protected readonly comandoCurl = computed(() => {
    const p = this.pedido();
    const corpo = p.corpo.trim();
    const token = p.token.trim() ? p.token.trim() : '$BAO_TOKEN';
    return (
      `curl -s -X ${p.metodo} -H "X-Vault-Token: ${token}" ` +
      (corpo ? `-d '${corpo}' ` : '') +
      `http://localhost:28200/v1/${this.caminhoLimpo()}`
    );
  });
  protected readonly comandoCli = computed(() => {
    const p = this.pedido();
    const caminho = this.caminhoLimpo();
    const corpo = p.corpo.trim();
    switch (p.metodo) {
      case 'GET':
        return `bao read ${caminho}`;
      case 'LIST':
        return `bao list ${caminho}`;
      case 'DELETE':
        return `bao delete ${caminho}`;
      default:
        return corpo ? `echo '${corpo}' | bao write ${caminho} -` : `bao write -f ${caminho}`;
    }
  });

  protected readonly executando = signal(false);
  protected readonly resultado = signal<Console | null>(null);
  protected readonly bloqueio = signal<string | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly historico = signal<ItemHistorico[]>([]);
  protected readonly respostaFormatada = computed(() => formatarJson(this.resultado()?.resposta));

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'qualquer /v1/*',
      cli: 'bao read|write|list|delete <caminho>',
      descricao: 'Tudo no OpenBao é um caminho HTTP; a CLI só monta os pedidos.',
    },
    {
      endpoint: 'GET /v1/sys/internal/specs/openapi',
      cli: 'bao read sys/internal/specs/openapi',
      descricao: 'A especificação OpenAPI das engines montadas.',
    },
    {
      endpoint: 'POST /v1/sys/capabilities-self',
      cli: 'bao token capabilities <caminho>',
      descricao: 'O que o token pode fazer num caminho.',
    },
    {
      endpoint: 'qualquer caminho + -output-curl-string',
      cli: 'bao kv get -output-curl-string -mount=secret lab/app/config',
      descricao: 'Mostra o curl equivalente a um comando da CLI.',
    },
  ];

  protected usarExemplo(exemplo: Exemplo): void {
    this.pedido.update((p) => ({
      ...p,
      metodo: exemplo.metodo,
      caminho: exemplo.caminho,
      corpo: exemplo.corpo,
    }));
  }

  protected repetir(item: ItemHistorico): void {
    this.pedido.set({ ...item.pedido });
  }

  protected enviar(evento: Event): void {
    evento.preventDefault();
    submit(this.pedidoForm, async () => {
      if (this.erroCorpo()) return undefined;
      const p = this.pedido();
      const caminho = limparCaminho(p.caminho);
      this.executando.set(true);
      this.erro.set(null);
      this.bloqueio.set(null);
      this.resultado.set(null);
      let status: number | null = null;
      let bloqueado = false;
      try {
        const r = await firstValueFrom(
          this.api.executar({
            metodo: p.metodo,
            caminho,
            corpo: p.corpo.trim() || null,
            token: p.token.trim() || null,
          }),
        );
        this.resultado.set(r.dados);
        status = r.dados.status;
      } catch (e) {
        if (e instanceof HttpErrorResponse && e.status === 400) {
          bloqueado = true;
          this.bloqueio.set(mensagemDeErro(e));
        } else {
          this.erro.set(mensagemDeErro(e));
        }
      } finally {
        this.executando.set(false);
      }
      this.historico.update((lista) =>
        [
          { id: ++this.sequencia, hora: Date.now(), pedido: { ...p, caminho }, status, bloqueado },
          ...lista,
        ].slice(0, LIMITE_HISTORICO),
      );
      return undefined;
    });
  }

  protected faixaStatus(status: number | null): 'ok' | 'erro' | 'neutro' {
    if (status === null) return 'neutro';
    return status < 400 ? 'ok' : 'erro';
  }
}

/** Aceita "/v1/sys/mounts", "v1/sys/mounts" ou "/sys/mounts" e devolve "sys/mounts". */
export function limparCaminho(caminho: string): string {
  return caminho.trim().replace(/^\/+/, '').replace(/^v1\//, '').replace(/^\/+/, '');
}

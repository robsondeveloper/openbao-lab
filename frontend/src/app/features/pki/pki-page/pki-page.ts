import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import {
  AutoridadeCertificadora,
  Certificado,
  CertificadoResumo,
  PapelPki,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarSegundos } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { PkiApi } from '../pki-api';

@Component({
  selector: 'app-pki-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, DatePipe, BotaoCopiar],
  templateUrl: './pki-page.html',
  styleUrl: './pki-page.scss',
  host: { class: 'pagina', 'data-tipo': 'pki' },
})
export class PkiPage {
  private readonly api = inject(PkiApi);

  protected readonly ca = signal<AutoridadeCertificadora | null>(null);
  protected readonly papeis = signal<PapelPki[]>([]);
  protected readonly certificados = signal<CertificadoResumo[] | null>(null);
  protected readonly emitido = signal<Certificado | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly emitindo = signal(false);
  protected readonly confirmandoRevogar = signal<string | null>(null);

  protected readonly pedido = signal({
    papel: 'lab-local',
    nomeComum: 'api.lab.local',
    nomesAlternativos: 'www.lab.local',
    ttl: '1h',
  });
  protected readonly pedidoForm = form(this.pedido, (p) => {
    required(p.papel, { message: 'Escolha um papel' });
    required(p.nomeComum, { message: 'Informe o nome comum (CN)' });
    required(p.ttl, { message: 'Informe a validade' });
    pattern(p.ttl, /^[0-9]+[smh]$/, { message: 'Use número + s, m ou h (ex.: 30m, 1h, 72h)' });
  });

  protected readonly formatarSegundos = formatarSegundos;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/pki/root/generate/internal',
      cli: 'bao write pki/root/generate/internal common_name="OpenBao Lab Root CA" ttl=87600h',
      descricao: 'Cria a CA raiz; a chave privada nunca sai do OpenBao.',
    },
    {
      endpoint: 'GET /v1/pki/cert/ca',
      cli: 'bao read pki/cert/ca',
      descricao: 'Certificado público da CA (para os clientes confiarem).',
    },
    {
      endpoint: 'POST /v1/pki/roles/:papel',
      cli: 'bao write pki/roles/lab-local allowed_domains=lab.local allow_subdomains=true max_ttl=72h',
      descricao: 'Regras de emissão: domínios, validade máxima, tipo de chave.',
    },
    {
      endpoint: 'POST /v1/pki/issue/:papel',
      cli: 'bao write pki/issue/lab-local common_name=api.lab.local ttl=1h',
      descricao: 'Gera par de chaves + certificado assinado.',
    },
    {
      endpoint: 'LIST /v1/pki/certs',
      cli: 'bao list pki/certs',
      descricao: 'Seriais dos certificados emitidos.',
    },
    {
      endpoint: 'GET /v1/pki/cert/:serial',
      cli: 'bao read pki/cert/24:7a:...',
      descricao: 'Certificado de um serial (sem a chave privada).',
    },
    {
      endpoint: 'POST /v1/pki/revoke',
      cli: 'bao write pki/revoke serial_number=24:7a:...',
      descricao: 'Revoga e coloca o serial na CRL.',
    },
  ];

  constructor() {
    this.api.ca().subscribe({
      next: (r) => this.ca.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.api.papeis().subscribe({
      next: (r) => {
        this.papeis.set(r.dados);
        if (r.dados.length && !r.dados.some((p) => p.nome === this.pedido().papel)) {
          this.pedido.update((p) => ({ ...p, papel: r.dados[0].nome }));
        }
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.carregarCertificados();
  }

  protected carregarCertificados(): void {
    this.api.certificados().subscribe({
      next: (r) => this.certificados.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected emitir(evento: Event): void {
    evento.preventDefault();
    submit(this.pedidoForm, async () => {
      const p = this.pedido();
      this.emitindo.set(true);
      this.erro.set(null);
      this.aviso.set(null);
      try {
        const r = await firstValueFrom(
          this.api.emitir({
            papel: p.papel,
            nomeComum: p.nomeComum.trim(),
            nomesAlternativos: p.nomesAlternativos
              .split(',')
              .map((n) => n.trim())
              .filter((n) => n.length > 0),
            ttl: p.ttl,
          }),
        );
        this.emitido.set(r.dados);
        this.carregarCertificados();
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      } finally {
        this.emitindo.set(false);
      }
      return undefined;
    });
  }

  protected revogar(serial: string): void {
    if (this.confirmandoRevogar() !== serial) {
      this.confirmandoRevogar.set(serial);
      return;
    }
    this.confirmandoRevogar.set(null);
    this.erro.set(null);
    this.api.revogar(serial).subscribe({
      next: () => {
        this.aviso.set(`Certificado ${serial} revogado: o serial entrou na CRL da CA.`);
        this.carregarCertificados();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

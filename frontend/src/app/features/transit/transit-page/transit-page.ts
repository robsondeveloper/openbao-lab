import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import {
  Assinatura,
  ChaveTransit,
  Cifrado,
  Decifrado,
  TipoChaveTransit,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { partesCifrado } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { TransitApi } from '../transit-api';

const TIPOS: { valor: TipoChaveTransit; descricao: string }[] = [
  { valor: 'aes256-gcm96', descricao: 'AES-256-GCM (cifrar/decifrar)' },
  { valor: 'chacha20-poly1305', descricao: 'ChaCha20-Poly1305 (cifrar/decifrar)' },
  { valor: 'ed25519', descricao: 'Ed25519 (assinar/verificar)' },
  { valor: 'ecdsa-p256', descricao: 'ECDSA P-256 (assinar/verificar)' },
  { valor: 'rsa-2048', descricao: 'RSA 2048 (ambos)' },
];

@Component({
  selector: 'app-transit-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, DatePipe, BotaoCopiar],
  templateUrl: './transit-page.html',
  styleUrl: './transit-page.scss',
  host: { class: 'pagina', 'data-tipo': 'transit' },
})
export class TransitPage {
  private readonly api = inject(TransitApi);

  protected readonly tipos = TIPOS;
  protected readonly chaves = signal<ChaveTransit[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly confirmandoExclusao = signal<string | null>(null);

  protected readonly chavesCifrar = computed(() =>
    (this.chaves() ?? []).filter((c) => c.suportaCriptografia),
  );
  protected readonly chavesAssinar = computed(() =>
    (this.chaves() ?? []).filter((c) => c.suportaAssinatura),
  );

  // ---------- Nova chave ----------
  protected readonly nova = signal<{ nome: string; tipo: TipoChaveTransit }>({
    nome: '',
    tipo: 'aes256-gcm96',
  });
  protected readonly novaForm = form(this.nova, (n) => {
    required(n.nome, { message: 'Informe o nome' });
    pattern(n.nome, /^[a-z0-9-]{3,40}$/, { message: 'Use 3 a 40 minúsculas, números ou hífen' });
  });

  // ---------- Cifrar / decifrar ----------
  protected readonly chaveCifra = signal('lab-pagamentos');
  protected readonly cifra = signal({ textoPlano: '4111 1111 1111 1111' });
  protected readonly cifraForm = form(this.cifra, (c) => {
    required(c.textoPlano, { message: 'Digite um texto' });
  });
  protected readonly cifrado = signal<Cifrado | null>(null);
  protected readonly partesCifradoAtual = computed(() => {
    const c = this.cifrado();
    return c ? partesCifrado(c.textoCifrado) : null;
  });

  protected readonly decifra = signal({ textoCifrado: '' });
  protected readonly decifraForm = form(this.decifra, (d) => {
    required(d.textoCifrado, { message: 'Cole um texto cifrado (vault:vN:...)' });
  });
  protected readonly decifrado = signal<Decifrado | null>(null);
  protected readonly reembrulhado = signal<Cifrado | null>(null);
  protected readonly versaoDoCifrado = computed(
    () => partesCifrado(this.decifra().textoCifrado)?.versao ?? null,
  );

  // ---------- Assinar / verificar ----------
  protected readonly chaveAssinatura = signal('lab-assinatura');
  protected readonly assinaturaModelo = signal({
    mensagem: 'pedido 42: R$ 1.899,00',
    assinatura: '',
  });
  protected readonly assinaturaForm = form(this.assinaturaModelo, (a) => {
    required(a.mensagem, { message: 'Digite a mensagem' });
  });
  protected readonly assinatura = signal<Assinatura | null>(null);
  protected readonly verificacao = signal<boolean | null>(null);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/transit/keys/:chave',
      cli: 'bao write -f transit/keys/lab-pagamentos type=aes256-gcm96',
      descricao: 'Cria uma chave nomeada. Ela nunca sai do OpenBao.',
    },
    {
      endpoint: 'GET /v1/transit/keys/:chave',
      cli: 'bao read transit/keys/lab-pagamentos',
      descricao: 'Metadados: tipo, versões, versão mínima para decifrar.',
    },
    {
      endpoint: 'POST /v1/transit/keys/:chave/rotate',
      cli: 'bao write -f transit/keys/lab-pagamentos/rotate',
      descricao: 'Cria uma nova versão; as antigas continuam decifrando.',
    },
    {
      endpoint: 'POST /v1/transit/keys/:chave/config',
      cli: 'bao write transit/keys/lab-pagamentos/config min_decryption_version=2',
      descricao: 'Aposenta versões antigas ou libera a exclusão.',
    },
    {
      endpoint: 'POST /v1/transit/encrypt/:chave',
      cli: 'bao write transit/encrypt/lab-pagamentos plaintext=$(base64 <<< "...")',
      descricao: 'Cifra um texto (enviado em base64). Devolve vault:vN:…',
    },
    {
      endpoint: 'POST /v1/transit/decrypt/:chave',
      cli: 'bao write transit/decrypt/lab-pagamentos ciphertext=vault:v1:...',
      descricao: 'Decifra e devolve o texto em base64.',
    },
    {
      endpoint: 'POST /v1/transit/rewrap/:chave',
      cli: 'bao write transit/rewrap/lab-pagamentos ciphertext=vault:v1:...',
      descricao: 'Recifra com a versão mais nova sem revelar o texto.',
    },
    {
      endpoint: 'POST /v1/transit/sign/:chave',
      cli: 'bao write transit/sign/lab-assinatura input=...',
      descricao: 'Assina (chaves assimétricas).',
    },
    {
      endpoint: 'POST /v1/transit/verify/:chave',
      cli: 'bao write transit/verify/lab-assinatura input=... signature=...',
      descricao: 'Confere uma assinatura.',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.api.chaves().subscribe({
      next: (r) => this.chaves.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private atualizarChave(chave: ChaveTransit): void {
    this.chaves.update((lista) => {
      const atual = lista ?? [];
      return atual.some((c) => c.nome === chave.nome)
        ? atual.map((c) => (c.nome === chave.nome ? chave : c))
        : [...atual, chave];
    });
  }

  private async executar(acao: () => Promise<void>): Promise<void> {
    this.erro.set(null);
    this.aviso.set(null);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    }
  }

  // ---------- Chaves ----------
  protected criar(evento: Event): void {
    evento.preventDefault();
    submit(this.novaForm, async () => {
      const { nome, tipo } = this.nova();
      await this.executar(async () => {
        const r = await firstValueFrom(this.api.criar(nome, tipo));
        this.atualizarChave(r.dados);
        this.aviso.set(`Chave ${nome} criada (versão 1).`);
      });
      return undefined;
    });
  }

  protected rotacionar(nome: string): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.rotacionar(nome));
      this.atualizarChave(r.dados);
      this.aviso.set(
        `${nome} agora está na versão ${r.dados.versaoAtual}. Novas cifras usam v${r.dados.versaoAtual}.`,
      );
    });
  }

  protected mudarVersaoMinima(nome: string, evento: Event): void {
    const versao = Number((evento.target as HTMLSelectElement).value);
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.versaoMinima(nome, versao));
      this.atualizarChave(r.dados);
      this.aviso.set(`${nome}: textos cifrados com versão abaixo de v${versao} não decifram mais.`);
    });
  }

  protected excluir(nome: string): void {
    if (this.confirmandoExclusao() !== nome) {
      this.confirmandoExclusao.set(nome);
      return;
    }
    this.confirmandoExclusao.set(null);
    void this.executar(async () => {
      await firstValueFrom(this.api.excluir(nome));
      this.chaves.update((lista) => (lista ?? []).filter((c) => c.nome !== nome));
      this.aviso.set(`Chave ${nome} excluída: tudo o que ela cifrou ficou ilegível para sempre.`);
    });
  }

  protected versoesAte(chave: ChaveTransit): number[] {
    return Array.from({ length: chave.versaoAtual }, (_, i) => i + 1);
  }

  // ---------- Cifrar / decifrar ----------
  protected escolher(sinal: 'cifra' | 'assinatura', evento: Event): void {
    const valor = (evento.target as HTMLSelectElement).value;
    if (sinal === 'cifra') this.chaveCifra.set(valor);
    else this.chaveAssinatura.set(valor);
  }

  protected cifrar(evento: Event): void {
    evento.preventDefault();
    submit(this.cifraForm, async () => {
      await this.executar(async () => {
        const r = await firstValueFrom(
          this.api.criptografar(this.chaveCifra(), this.cifra().textoPlano),
        );
        this.cifrado.set(r.dados);
        this.decifra.set({ textoCifrado: r.dados.textoCifrado });
        this.decifrado.set(null);
        this.reembrulhado.set(null);
      });
      return undefined;
    });
  }

  protected decifrar(evento: Event): void {
    evento.preventDefault();
    submit(this.decifraForm, async () => {
      await this.executar(async () => {
        this.decifrado.set(null);
        const r = await firstValueFrom(
          this.api.descriptografar(this.chaveCifra(), this.decifra().textoCifrado.trim()),
        );
        this.decifrado.set(r.dados);
      });
      return undefined;
    });
  }

  protected recriptografar(): void {
    const texto = this.decifra().textoCifrado.trim();
    if (!texto) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.recriptografar(this.chaveCifra(), texto));
      this.reembrulhado.set(r.dados);
      this.decifra.set({ textoCifrado: r.dados.textoCifrado });
    });
  }

  // ---------- Assinar / verificar ----------
  protected assinar(evento: Event): void {
    evento.preventDefault();
    submit(this.assinaturaForm, async () => {
      await this.executar(async () => {
        const r = await firstValueFrom(
          this.api.assinar(this.chaveAssinatura(), this.assinaturaModelo().mensagem),
        );
        this.assinatura.set(r.dados);
        this.assinaturaModelo.update((m) => ({ ...m, assinatura: r.dados.assinatura }));
        this.verificacao.set(null);
      });
      return undefined;
    });
  }

  protected verificar(): void {
    const { mensagem, assinatura } = this.assinaturaModelo();
    if (!mensagem || !assinatura) return;
    void this.executar(async () => {
      const r = await firstValueFrom(
        this.api.verificar(this.chaveAssinatura(), mensagem, assinatura.trim()),
      );
      this.verificacao.set(r.dados.valida);
    });
  }
}

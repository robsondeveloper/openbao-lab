import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  Assinatura,
  ChaveTransit,
  Cifrado,
  Decifrado,
  Remocao,
  Resultado,
  TipoChaveTransit,
  Verificacao,
} from '../../core/api/modelos';

@Service()
export class TransitApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/transit/chaves';

  private url(nome: string, acao = ''): string {
    return `${this.base}/${encodeURIComponent(nome)}${acao ? '/' + acao : ''}`;
  }

  chaves() {
    return this.http.get<Resultado<ChaveTransit[]>>(this.base);
  }

  criar(nome: string, tipo: TipoChaveTransit) {
    return this.http.post<Resultado<ChaveTransit>>(this.base, { nome, tipo });
  }

  rotacionar(nome: string) {
    return this.http.post<Resultado<ChaveTransit>>(this.url(nome, 'rotacionar'), null);
  }

  versaoMinima(nome: string, versaoMinimaDecriptacao: number) {
    return this.http.put<Resultado<ChaveTransit>>(this.url(nome, 'versao-minima'), {
      versaoMinimaDecriptacao,
    });
  }

  excluir(nome: string) {
    return this.http.delete<Resultado<Remocao>>(this.url(nome));
  }

  criptografar(nome: string, textoPlano: string) {
    return this.http.post<Resultado<Cifrado>>(this.url(nome, 'criptografar'), { textoPlano });
  }

  descriptografar(nome: string, textoCifrado: string) {
    return this.http.post<Resultado<Decifrado>>(this.url(nome, 'descriptografar'), {
      textoCifrado,
    });
  }

  recriptografar(nome: string, textoCifrado: string) {
    return this.http.post<Resultado<Cifrado>>(this.url(nome, 'recriptografar'), { textoCifrado });
  }

  assinar(nome: string, mensagem: string) {
    return this.http.post<Resultado<Assinatura>>(this.url(nome, 'assinar'), { mensagem });
  }

  verificar(nome: string, mensagem: string, assinatura: string) {
    return this.http.post<Resultado<Verificacao>>(this.url(nome, 'verificar'), {
      mensagem,
      assinatura,
    });
  }
}

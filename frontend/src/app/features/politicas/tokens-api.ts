import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  OperacaoTeste,
  Remocao,
  Resultado,
  TesteAcesso,
  TokenCriado,
  TokenResumo,
} from '../../core/api/modelos';

export interface PedidoToken {
  politicas: string[];
  ttl: string;
  nomeExibicao: string;
  usos: number;
}

export interface PedidoTeste {
  token: string;
  operacao: OperacaoTeste;
  caminho: string;
  corpo: string | null;
}

/** Tokens: criar, listar, revogar e testar o que um token consegue fazer. Usado também pelo AppRole. */
@Service()
export class TokensApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/tokens';

  tokens() {
    return this.http.get<Resultado<TokenResumo[]>>(this.base);
  }

  criar(pedido: PedidoToken) {
    return this.http.post<Resultado<TokenCriado>>(this.base, pedido);
  }

  revogar(accessor: string) {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/${encodeURIComponent(accessor)}`);
  }

  testar(pedido: PedidoTeste) {
    return this.http.post<Resultado<TesteAcesso>>(`${this.base}/testar`, pedido);
  }
}

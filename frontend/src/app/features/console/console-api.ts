import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Console, MetodoConsole, Resultado } from '../../core/api/modelos';

export interface PedidoConsole {
  metodo: MetodoConsole;
  caminho: string;
  corpo: string | null;
  token: string | null;
}

@Service()
export class ConsoleApi {
  private readonly http = inject(HttpClient);

  executar(pedido: PedidoConsole) {
    return this.http.post<Resultado<Console>>('/api/console', pedido);
  }
}

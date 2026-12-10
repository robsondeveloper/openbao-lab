import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Politica, Remocao, Resultado } from '../../core/api/modelos';

@Service()
export class PoliticasApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/politicas';

  nomes() {
    return this.http.get<Resultado<string[]>>(this.base);
  }

  politica(nome: string) {
    return this.http.get<Resultado<Politica>>(`${this.base}/${encodeURIComponent(nome)}`);
  }

  salvar(nome: string, hcl: string) {
    return this.http.put<Resultado<Politica>>(`${this.base}/${encodeURIComponent(nome)}`, { hcl });
  }

  excluir(nome: string) {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/${encodeURIComponent(nome)}`);
  }
}

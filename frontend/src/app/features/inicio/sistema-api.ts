import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Credenciais, Preparacao, Resultado, Status } from '../../core/api/modelos';

@Service()
export class SistemaApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/sistema';

  status() {
    return this.http.get<Resultado<Status>>(`${this.base}/status`);
  }

  preparar() {
    return this.http.post<Resultado<Preparacao>>(`${this.base}/preparar`, null);
  }

  recriar() {
    return this.http.post<Resultado<Preparacao>>(`${this.base}/recriar`, null);
  }

  credenciais() {
    return this.http.get<Resultado<Credenciais>>(`${this.base}/credenciais`);
  }
}

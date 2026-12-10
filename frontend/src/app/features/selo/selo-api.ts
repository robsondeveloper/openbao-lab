import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Resultado, Selo } from '../../core/api/modelos';

@Service()
export class SeloApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/selo';

  selo() {
    return this.http.get<Resultado<Selo>>(this.base);
  }

  selar() {
    return this.http.post<Resultado<Selo>>(`${this.base}/selar`, null);
  }

  deslacrar(chave: string) {
    return this.http.post<Resultado<Selo>>(`${this.base}/deslacrar`, { chave });
  }

  reiniciar() {
    return this.http.post<Resultado<Selo>>(`${this.base}/reiniciar`, null);
  }
}

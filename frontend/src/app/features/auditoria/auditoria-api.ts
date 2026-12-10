import { HttpClient, HttpContext } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { EventoAuditoria, HashAuditoria, Resultado } from '../../core/api/modelos';
import { SILENCIOSO } from '../../core/terminal/terminal-interceptor';

@Service()
export class AuditoriaApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/auditoria';

  /** @param silencioso true para a atualização automática (não polui o terminal). */
  eventos(limite: number, filtro: string, silencioso = false) {
    const params: Record<string, string | number> = { limite };
    if (filtro.trim()) params['filtro'] = filtro.trim();
    return this.http.get<Resultado<EventoAuditoria[]>>(`${this.base}/eventos`, {
      params,
      context: new HttpContext().set(SILENCIOSO, silencioso),
    });
  }

  hash(valor: string) {
    return this.http.post<Resultado<HashAuditoria>>(`${this.base}/hash`, { valor });
  }
}

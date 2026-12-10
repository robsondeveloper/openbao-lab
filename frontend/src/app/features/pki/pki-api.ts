import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  AutoridadeCertificadora,
  Certificado,
  CertificadoResumo,
  PapelPki,
  Resultado,
  Revogacao,
} from '../../core/api/modelos';

export interface PedidoCertificado {
  papel: string;
  nomeComum: string;
  nomesAlternativos: string[];
  ttl: string;
}

@Service()
export class PkiApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/pki';

  ca() {
    return this.http.get<Resultado<AutoridadeCertificadora>>(`${this.base}/ca`);
  }

  papeis() {
    return this.http.get<Resultado<PapelPki[]>>(`${this.base}/papeis`);
  }

  certificados() {
    return this.http.get<Resultado<CertificadoResumo[]>>(`${this.base}/certificados`);
  }

  emitir(pedido: PedidoCertificado) {
    return this.http.post<Resultado<Certificado>>(`${this.base}/certificados`, pedido);
  }

  revogar(serial: string) {
    return this.http.post<Resultado<Revogacao>>(`${this.base}/certificados/revogar`, { serial });
  }
}

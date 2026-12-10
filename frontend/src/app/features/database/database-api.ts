import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  ConfiguracaoBanco,
  CredencialBanco,
  Lease,
  Remocao,
  Resultado,
  TesteConexao,
  UsuarioBanco,
} from '../../core/api/modelos';

@Service()
export class DatabaseApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/database';

  configuracao() {
    return this.http.get<Resultado<ConfiguracaoBanco>>(`${this.base}/configuracao`);
  }

  gerarCredencial(papel: string) {
    return this.http.post<Resultado<CredencialBanco>>(
      `${this.base}/papeis/${encodeURIComponent(papel)}/credenciais`,
      null,
    );
  }

  leases() {
    return this.http.get<Resultado<Lease[]>>(`${this.base}/leases`);
  }

  renovar(leaseId: string, incrementoSegundos: number) {
    return this.http.post<Resultado<Lease>>(`${this.base}/leases/renovar`, {
      leaseId,
      incrementoSegundos,
    });
  }

  revogar(leaseId: string) {
    return this.http.post<Resultado<Remocao>>(`${this.base}/leases/revogar`, { leaseId });
  }

  testar(usuario: string, senha: string) {
    return this.http.post<Resultado<TesteConexao>>(`${this.base}/testar`, { usuario, senha });
  }

  usuarios() {
    return this.http.get<Resultado<UsuarioBanco[]>>(`${this.base}/usuarios`);
  }
}

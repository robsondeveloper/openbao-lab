import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  Embrulho,
  Login,
  PapelAppRole,
  Resultado,
  SecretIdGerado,
} from '../../core/api/modelos';

@Service()
export class AppRoleApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/approle';

  papeis() {
    return this.http.get<Resultado<PapelAppRole[]>>(`${this.base}/papeis`);
  }

  gerarSecretId(papel: string, embrulhar: boolean, ttlEmbrulho: string) {
    return this.http.post<Resultado<SecretIdGerado>>(
      `${this.base}/papeis/${encodeURIComponent(papel)}/secret-id`,
      { embrulhar, ttlEmbrulho },
    );
  }

  consultarEmbrulho(token: string) {
    return this.http.post<Resultado<Embrulho>>(`${this.base}/embrulho/consultar`, { token });
  }

  abrirEmbrulho(token: string) {
    return this.http.post<Resultado<SecretIdGerado>>(`${this.base}/embrulho/abrir`, { token });
  }

  login(roleId: string, secretId: string) {
    return this.http.post<Resultado<Login>>(`${this.base}/login`, { roleId, secretId });
  }
}

import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  Metadados,
  Remocao,
  Resultado,
  Segredo,
  SegredoResumo,
} from '../../core/api/modelos';

export type AcaoVersao = 'excluir' | 'restaurar' | 'destruir';

@Service()
export class KvApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/kv';

  segredos() {
    return this.http.get<Resultado<SegredoResumo[]>>(`${this.base}/segredos`);
  }

  segredo(caminho: string, versao?: number | null) {
    const params: Record<string, string | number> = { caminho };
    if (versao) params['versao'] = versao;
    return this.http.get<Resultado<Segredo>>(`${this.base}/segredo`, { params });
  }

  gravar(caminho: string, dados: Record<string, string>, cas: number | null) {
    return this.http.put<Resultado<Metadados>>(`${this.base}/segredo`, { caminho, dados, cas });
  }

  apagarTudo(caminho: string) {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/segredo`, { params: { caminho } });
  }

  metadados(caminho: string) {
    return this.http.get<Resultado<Metadados>>(`${this.base}/metadados`, { params: { caminho } });
  }

  versoes(acao: AcaoVersao, caminho: string, versoes: number[]) {
    return this.http.post<Resultado<Metadados>>(`${this.base}/versoes/${acao}`, {
      caminho,
      versoes,
    });
  }
}

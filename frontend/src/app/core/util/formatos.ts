/** Duração em segundos para leitura humana: 45s, 2min 5s, 3h 10min, 2d 4h. */
export function formatarSegundos(segundos: number | null | undefined): string {
  if (segundos === null || segundos === undefined || Number.isNaN(segundos)) return '—';
  if (segundos <= 0) return '0s';
  const s = Math.floor(segundos);
  if (s < 60) return `${s}s`;
  const minutos = Math.floor(s / 60);
  const resto = s % 60;
  if (minutos < 60) return resto ? `${minutos}min ${resto}s` : `${minutos}min`;
  const horas = Math.floor(minutos / 60);
  if (horas < 24) return minutos % 60 ? `${horas}h ${minutos % 60}min` : `${horas}h`;
  const dias = Math.floor(horas / 24);
  return horas % 24 ? `${dias}d ${horas % 24}h` : `${dias}d`;
}

/** Duração em ms com precisão adequada à escala (0.42 ms, 12 ms, 1503 ms). */
export function formatarDuracao(ms: number | null | undefined): string {
  if (ms === null || ms === undefined || Number.isNaN(ms)) return '—';
  if (ms < 1) return `${ms.toFixed(2)} ms`;
  if (ms < 10) return `${ms.toFixed(1)} ms`;
  return `${Math.round(ms)} ms`;
}

/** Faixa de latência usada para colorir durações. */
export function faixaLatencia(ms: number | null): 'rapida' | 'media' | 'lenta' {
  if (ms === null || ms < 30) return 'rapida';
  if (ms < 300) return 'media';
  return 'lenta';
}

/**
 * Largura (0–100%) de uma barra de latência em escala logarítmica:
 * 0,1 ms ≈ 0% e 3000 ms ≈ 100%. Em escala linear, 2 ms nem apareceria ao lado de 1500 ms.
 */
export function larguraLatencia(ms: number | null): number {
  if (ms === null || ms <= 0) return 0;
  const min = Math.log10(0.1);
  const max = Math.log10(3000);
  const valor = (Math.log10(ms) - min) / (max - min);
  return Math.max(2, Math.min(100, valor * 100));
}

/** Esconde a maior parte de um valor sensível: "s.hDmkpPSJ..." → "s.hD••••••••". */
export function mascarar(valor: string | null | undefined, visiveis = 4): string {
  if (!valor) return '';
  if (valor.length <= visiveis) return '•'.repeat(valor.length);
  return valor.slice(0, visiveis) + '•'.repeat(Math.min(12, valor.length - visiveis));
}

/**
 * Separa um texto cifrado do Transit nas partes "vault", "vN" e o restante,
 * para destacar a versão da chave usada. Retorna null se não estiver no formato.
 */
export function partesCifrado(
  texto: string,
): { prefixo: string; versao: number; restante: string } | null {
  const casamento = /^([a-z]+):v(\d+):(.*)$/s.exec(texto.trim());
  if (!casamento) return null;
  return { prefixo: casamento[1], versao: Number(casamento[2]), restante: casamento[3] };
}

/** Tenta formatar um texto como JSON indentado; devolve o próprio texto se não for JSON. */
export function formatarJson(valor: unknown): string {
  if (valor === null || valor === undefined) return '';
  if (typeof valor !== 'string') return JSON.stringify(valor, null, 2);
  try {
    return JSON.stringify(JSON.parse(valor), null, 2);
  } catch {
    return valor;
  }
}

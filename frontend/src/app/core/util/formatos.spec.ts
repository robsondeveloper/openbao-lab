import {
  formatarDuracao,
  formatarJson,
  formatarSegundos,
  larguraLatencia,
  mascarar,
  partesCifrado,
} from './formatos';

describe('formatos', () => {
  it('formata durações em segundos para leitura humana', () => {
    expect(formatarSegundos(45)).toBe('45s');
    expect(formatarSegundos(125)).toBe('2min 5s');
    expect(formatarSegundos(3600)).toBe('1h');
    expect(formatarSegundos(259200)).toBe('3d');
    expect(formatarSegundos(0)).toBe('0s');
    expect(formatarSegundos(null)).toBe('—');
  });

  it('formata milissegundos conforme a escala', () => {
    expect(formatarDuracao(0.4212)).toBe('0.42 ms');
    expect(formatarDuracao(4.27)).toBe('4.3 ms');
    expect(formatarDuracao(1503.4)).toBe('1503 ms');
    expect(formatarDuracao(null)).toBe('—');
  });

  it('limita a barra de latência entre 2% e 100%', () => {
    expect(larguraLatencia(null)).toBe(0);
    expect(larguraLatencia(0.01)).toBe(2);
    expect(larguraLatencia(10_000)).toBe(100);
  });

  it('mascara valores sensíveis mantendo o começo', () => {
    expect(mascarar('s.hDmkpPSJwWpMwDDz')).toBe('s.hD' + '•'.repeat(12));
    expect(mascarar('abc')).toBe('•••');
    expect(mascarar(null)).toBe('');
  });

  it('separa prefixo, versão e conteúdo de um texto cifrado do Transit', () => {
    expect(partesCifrado('vault:v2:abc==')).toEqual({
      prefixo: 'vault',
      versao: 2,
      restante: 'abc==',
    });
    expect(partesCifrado('texto comum')).toBeNull();
  });

  it('indenta JSON e devolve textos comuns intactos', () => {
    expect(formatarJson('{"a":1}')).toBe('{\n  "a": 1\n}');
    expect(formatarJson('não é json')).toBe('não é json');
    expect(formatarJson(null)).toBe('');
  });
});

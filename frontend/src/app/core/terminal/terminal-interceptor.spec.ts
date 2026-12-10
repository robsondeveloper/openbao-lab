import { temEnvelope } from './terminal-interceptor';

describe('temEnvelope', () => {
  it('reconhece o envelope do backend pelas chamadas', () => {
    expect(temEnvelope({ dados: 1, chamadas: [] })).toBe(true);
    expect(temEnvelope({ mensagem: 'erro', chamadas: [{ alvo: 'OPENBAO' }] })).toBe(true);
    expect(temEnvelope({ dados: 1 })).toBe(false);
    expect(temEnvelope(null)).toBe(false);
    expect(temEnvelope('texto')).toBe(false);
  });
});

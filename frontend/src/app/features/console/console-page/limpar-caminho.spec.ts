import { limparCaminho } from './console-page';

describe('limparCaminho', () => {
  it('remove /v1/ e barras iniciais', () => {
    expect(limparCaminho('/v1/sys/mounts')).toBe('sys/mounts');
    expect(limparCaminho('v1/sys/mounts')).toBe('sys/mounts');
    expect(limparCaminho('  /sys/mounts ')).toBe('sys/mounts');
    expect(limparCaminho('secret/metadata/lab')).toBe('secret/metadata/lab');
  });
});

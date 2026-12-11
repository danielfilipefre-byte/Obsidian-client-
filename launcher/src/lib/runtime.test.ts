import { describe, expect, it } from 'vitest';
import { getPlatformLabel } from './runtime';

describe('getPlatformLabel', () => {
  it('returns readable names for supported desktop targets', () => {
    expect(getPlatformLabel('windows')).toBe('Windows');
    expect(getPlatformLabel('darwin')).toBe('macOS');
    expect(getPlatformLabel('macos')).toBe('macOS');
    expect(getPlatformLabel('linux')).toBe('Linux');
  });

  it('keeps unknown targets visible and labels a missing target', () => {
    expect(getPlatformLabel('freebsd')).toBe('freebsd');
    expect(getPlatformLabel(undefined)).toBe('Ambiente de desenvolvimento');
  });
});

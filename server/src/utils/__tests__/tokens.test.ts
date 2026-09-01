import { describe, expect, it } from 'vitest';
import { generateRefreshToken, hashRefreshToken, signAccessToken, verifyAccessToken } from '../tokens.js';

describe('Token Utilities', () => {
  it('signs and verifies valid access tokens', () => {
    const payload = { sub: 'usr_123', role: 'USER' as const };
    const token = signAccessToken(payload);

    expect(token).toBeTypeOf('string');
    expect(token.length).toBeGreaterThan(20);

    const verified = verifyAccessToken(token);
    expect(verified.sub).toBe('usr_123');
    expect(verified.role).toBe('USER');
  });

  it('generates unique refresh tokens and produces deterministic hashes', () => {
    const res1 = generateRefreshToken();
    const res2 = generateRefreshToken();

    expect(res1.token).not.toBe(res2.token);
    expect(res1.hash).not.toBe(res2.hash);

    const hashCheck = hashRefreshToken(res1.token);
    expect(hashCheck).toBe(res1.hash);
  });
});

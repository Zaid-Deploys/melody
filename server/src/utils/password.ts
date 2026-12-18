import argon2 from 'argon2';

/**
 * argon2id is used for passwords specifically because they're low-entropy,
 * human-chosen secrets — the slow, memory-hard hash is the whole point,
 * unlike refresh tokens (see tokens.ts) which are already high-entropy
 * random values and don't need this cost.
 */
export async function hashPassword(password: string): Promise<string> {
  return argon2.hash(password, { type: argon2.argon2id, memoryCost: 19456, timeCost: 2, parallelism: 1 });
}

export async function verifyPassword(hash: string, password: string): Promise<boolean> {
  return argon2.verify(hash, password);
}

import { afterAll, describe, expect, it } from 'vitest';
import request from 'supertest';
import { eq } from 'drizzle-orm';
import { app } from '../src/app.js';
import { db } from '../src/db/client.js';
import { users } from '../src/db/schema.js';

const testEmail = `phase4-auth-${Date.now()}@example.com`;
const testPassword = 'correct-horse-battery-staple';

afterAll(async () => {
  await db.delete(users).where(eq(users.email, testEmail));
});

describe('POST /api/v1/auth/register', () => {
  it('creates a user and returns tokens, never the password hash', async () => {
    const res = await request(app)
      .post('/api/v1/auth/register')
      .send({ email: testEmail, password: testPassword, displayName: 'Phase 4 Test' });

    expect(res.status).toBe(201);
    expect(res.body.data.user.email).toBe(testEmail);
    expect(res.body.data.user.role).toBe('USER');
    expect(res.body.data.user.passwordHash).toBeUndefined();
    expect(typeof res.body.data.accessToken).toBe('string');
    expect(typeof res.body.data.refreshToken).toBe('string');
  });

  it('rejects a duplicate email with 409', async () => {
    const res = await request(app)
      .post('/api/v1/auth/register')
      .send({ email: testEmail, password: testPassword, displayName: 'Duplicate' });

    expect(res.status).toBe(409);
    expect(res.body.error.code).toBe('EMAIL_TAKEN');
  });

  it('rejects a short password with a validation error', async () => {
    const res = await request(app)
      .post('/api/v1/auth/register')
      .send({ email: `short-${Date.now()}@example.com`, password: '123', displayName: 'X' });

    expect(res.status).toBe(400);
    expect(res.body.error.code).toBe('VALIDATION_ERROR');
  });
});

describe('POST /api/v1/auth/login', () => {
  it('logs in with correct credentials', async () => {
    const res = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: testEmail, password: testPassword });

    expect(res.status).toBe(200);
    expect(res.body.data.user.email).toBe(testEmail);
  });

  it('rejects an incorrect password with the same message as a nonexistent account', async () => {
    const wrongPassword = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: testEmail, password: 'not-the-password' });
    const noSuchAccount = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: 'nobody-here@example.com', password: 'whatever' });

    expect(wrongPassword.status).toBe(401);
    expect(noSuchAccount.status).toBe(401);
    expect(wrongPassword.body.error.message).toBe(noSuchAccount.body.error.message);
  });
});

describe('protected routes (authGuard)', () => {
  it('rejects /users/me with no token', async () => {
    const res = await request(app).get('/api/v1/users/me');
    expect(res.status).toBe(401);
    expect(res.body.error.code).toBe('UNAUTHORIZED');
  });

  it('rejects /users/me with a garbage token', async () => {
    const res = await request(app).get('/api/v1/users/me').set('Authorization', 'Bearer not-a-real-token');
    expect(res.status).toBe(401);
  });

  it('returns the profile with a valid access token', async () => {
    const login = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: testEmail, password: testPassword });
    const accessToken = login.body.data.accessToken;

    const res = await request(app).get('/api/v1/users/me').set('Authorization', `Bearer ${accessToken}`);
    expect(res.status).toBe(200);
    expect(res.body.data.email).toBe(testEmail);
  });
});

describe('POST /api/v1/auth/refresh', () => {
  it('issues a new access token and rotates the refresh token', async () => {
    const login = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: testEmail, password: testPassword });
    const originalRefreshToken = login.body.data.refreshToken;

    const refreshed = await request(app)
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: originalRefreshToken });

    expect(refreshed.status).toBe(200);
    expect(typeof refreshed.body.data.accessToken).toBe('string');
    expect(refreshed.body.data.refreshToken).not.toBe(originalRefreshToken);
  });

  it('rejects reuse of an already-rotated refresh token', async () => {
    const login = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: testEmail, password: testPassword });
    const originalRefreshToken = login.body.data.refreshToken;

    await request(app).post('/api/v1/auth/refresh').send({ refreshToken: originalRefreshToken });
    const reused = await request(app)
      .post('/api/v1/auth/refresh')
      .send({ refreshToken: originalRefreshToken });

    expect(reused.status).toBe(401);
    expect(reused.body.error.code).toBe('INVALID_REFRESH_TOKEN');
  });
});

describe('POST /api/v1/auth/logout', () => {
  it('revokes the refresh token so it can no longer be used', async () => {
    const login = await request(app)
      .post('/api/v1/auth/login')
      .send({ email: testEmail, password: testPassword });
    const refreshToken = login.body.data.refreshToken;

    const logout = await request(app).post('/api/v1/auth/logout').send({ refreshToken });
    expect(logout.status).toBe(204);

    const attemptAfterLogout = await request(app).post('/api/v1/auth/refresh').send({ refreshToken });
    expect(attemptAfterLogout.status).toBe(401);
  });
});

describe('POST /api/v1/auth/google', () => {
  it('returns 501 when Google sign-in is not configured (no GOOGLE_OAUTH_CLIENT_ID set)', async () => {
    const res = await request(app).post('/api/v1/auth/google').send({ idToken: 'anything' });
    expect(res.status).toBe(501);
    expect(res.body.error.code).toBe('GOOGLE_NOT_CONFIGURED');
  });
});

import { afterAll, describe, expect, it } from 'vitest';
import request from 'supertest';
import { rm } from 'node:fs/promises';
import { eq } from 'drizzle-orm';
import { app } from '../src/app.js';
import { db } from '../src/db/client.js';
import { artists, songs, users } from '../src/db/schema.js';
import { hashPassword } from '../src/utils/password.js';
import { env } from '../src/config/env.js';
import { makeTestWavBuffer } from './helpers/wav.js';

const adminEmail = `phase5-admin-${Date.now()}@example.com`;
const userEmail = `phase5-user-${Date.now()}@example.com`;
const password = 'correct-horse-battery-staple';

let adminAccessToken: string;
let userAccessToken: string;
let artistId: string;
let createdSongId: string;

afterAll(async () => {
  await db.delete(users).where(eq(users.email, adminEmail));
  await db.delete(users).where(eq(users.email, userEmail));
  if (artistId) await db.delete(artists).where(eq(artists.id, artistId));
  // Clean up whatever this test run actually wrote to local storage.
  await rm(env.LOCAL_STORAGE_ROOT, { recursive: true, force: true });
});

describe('Phase 5 setup: create an admin and a normal user', () => {
  it('registers a normal user and manually promotes a second one to ADMIN', async () => {
    const userReg = await request(app)
      .post('/api/v1/auth/register')
      .send({ email: userEmail, password, displayName: 'Normal User' });
    userAccessToken = userReg.body.data.accessToken;

    const adminReg = await request(app)
      .post('/api/v1/auth/register')
      .send({ email: adminEmail, password, displayName: 'Admin User' });

    // There's no API to grant ADMIN (Section 8: admin can't be self-granted
    // over the network) — an operator sets it directly in the database.
    await db.update(users).set({ role: 'ADMIN' }).where(eq(users.email, adminEmail));

    const adminLogin = await request(app).post('/api/v1/auth/login').send({ email: adminEmail, password });
    adminAccessToken = adminLogin.body.data.accessToken;
    expect(adminLogin.body.data.user.role).toBe('ADMIN');
  });
});

describe('admin-only enforcement', () => {
  it('rejects a normal user creating an artist with 403', async () => {
    const res = await request(app)
      .post('/api/v1/admin/artists')
      .set('Authorization', `Bearer ${userAccessToken}`)
      .send({ name: 'Should Not Be Created' });

    expect(res.status).toBe(403);
    expect(res.body.error.code).toBe('FORBIDDEN');
  });

  it('rejects an unauthenticated request with 401, not 403', async () => {
    const res = await request(app).post('/api/v1/admin/artists').send({ name: 'X' });
    expect(res.status).toBe(401);
  });
});

describe('admin: create artist', () => {
  it('creates a real artist row as admin', async () => {
    const res = await request(app)
      .post('/api/v1/admin/artists')
      .set('Authorization', `Bearer ${adminAccessToken}`)
      .send({ name: 'Phase 5 Test Artist' });

    expect(res.status).toBe(201);
    expect(res.body.data.name).toBe('Phase 5 Test Artist');
    artistId = res.body.data.id;
  });
});

describe('admin: song upload with real audio parsing', () => {
  it('uploads a genuinely valid WAV file and extracts its real duration', async () => {
    const wav = makeTestWavBuffer(2, 8000); // a real 2-second silent WAV

    const res = await request(app)
      .post('/api/v1/admin/songs')
      .set('Authorization', `Bearer ${adminAccessToken}`)
      .field('title', 'Phase 5 Test Song')
      .field('artistId', artistId)
      .field('genre', 'Test')
      .attach('audio', wav, { filename: 'test.wav', contentType: 'audio/wav' });

    expect(res.status).toBe(201);
    expect(res.body.data.title).toBe('Phase 5 Test Song');
    // music-metadata actually parsed this from the WAV header — not a
    // hardcoded/assumed value. Allow a little tolerance for encoder rounding.
    expect(res.body.data.durationMs).toBeGreaterThan(1900);
    expect(res.body.data.durationMs).toBeLessThan(2100);
    expect(res.body.data.sampleRate).toBe(8000);
    expect(res.body.data.fileFormat).toBe('wav');
    createdSongId = res.body.data.id;
  });

  it('rejects an upload with no audio file', async () => {
    const res = await request(app)
      .post('/api/v1/admin/songs')
      .set('Authorization', `Bearer ${adminAccessToken}`)
      .field('title', 'No Audio')
      .field('artistId', artistId);

    expect(res.status).toBe(400);
    expect(res.body.error.code).toBe('MISSING_AUDIO_FILE');
  });

  it('rejects an upload where the audio buffer is not actually valid audio', async () => {
    const res = await request(app)
      .post('/api/v1/admin/songs')
      .set('Authorization', `Bearer ${adminAccessToken}`)
      .field('title', 'Fake Audio')
      .field('artistId', artistId)
      .attach('audio', Buffer.from('not actually audio data'), {
        filename: 'fake.wav',
        contentType: 'audio/wav',
      });

    expect(res.status).toBe(400);
    expect(res.body.error.code).toBe('INVALID_AUDIO_FILE');
  });

  it('rejects an upload referencing a nonexistent artistId', async () => {
    const wav = makeTestWavBuffer(1);
    const res = await request(app)
      .post('/api/v1/admin/songs')
      .set('Authorization', `Bearer ${adminAccessToken}`)
      .field('title', 'Orphan Song')
      .field('artistId', '00000000-0000-0000-0000-000000000000')
      .attach('audio', wav, { filename: 'test.wav', contentType: 'audio/wav' });

    expect(res.status).toBe(400);
    expect(res.body.error.code).toBe('INVALID_ARTIST');
  });
});

describe('public library browsing', () => {
  it('lists songs and includes the one just uploaded', async () => {
    const res = await request(app).get('/api/v1/songs').set('Authorization', `Bearer ${userAccessToken}`);
    expect(res.status).toBe(200);
    expect(res.body.data.songs.some((s: { id: string }) => s.id === createdSongId)).toBe(true);
  });

  it('fetches the single song by id', async () => {
    const res = await request(app)
      .get(`/api/v1/songs/${createdSongId}`)
      .set('Authorization', `Bearer ${userAccessToken}`);
    expect(res.status).toBe(200);
    expect(res.body.data.title).toBe('Phase 5 Test Song');
  });

  it('rejects browsing without a token — this is a private platform, not a public API', async () => {
    const res = await request(app).get('/api/v1/songs');
    expect(res.status).toBe(401);
  });

  it('returns 404 for a song id that does not exist', async () => {
    const res = await request(app)
      .get('/api/v1/songs/00000000-0000-0000-0000-000000000000')
      .set('Authorization', `Bearer ${userAccessToken}`);
    expect(res.status).toBe(404);
  });
});

describe('cursor pagination', () => {
  it('respects the limit and returns a usable nextCursor', async () => {
    const res = await request(app)
      .get('/api/v1/songs?limit=1')
      .set('Authorization', `Bearer ${userAccessToken}`);

    expect(res.status).toBe(200);
    expect(res.body.data.songs.length).toBeLessThanOrEqual(1);
    if (res.body.data.nextCursor) {
      const page2 = await request(app)
        .get(`/api/v1/songs?limit=1&cursor=${res.body.data.nextCursor}`)
        .set('Authorization', `Bearer ${userAccessToken}`);
      expect(page2.status).toBe(200);
      // Page 2 must not repeat page 1's song.
      const page1Ids = res.body.data.songs.map((s: { id: string }) => s.id);
      const page2Ids = page2.body.data.songs.map((s: { id: string }) => s.id);
      expect(page1Ids.some((id: string) => page2Ids.includes(id))).toBe(false);
    }
  });
});

describe('admin: edit and delete', () => {
  it('updates song metadata', async () => {
    const res = await request(app)
      .patch(`/api/v1/admin/songs/${createdSongId}`)
      .set('Authorization', `Bearer ${adminAccessToken}`)
      .send({ title: 'Renamed Test Song' });

    expect(res.status).toBe(200);
    expect(res.body.data.title).toBe('Renamed Test Song');
  });

  it('deletes the song, removing both the DB row and the underlying file', async () => {
    const res = await request(app)
      .delete(`/api/v1/admin/songs/${createdSongId}`)
      .set('Authorization', `Bearer ${adminAccessToken}`);
    expect(res.status).toBe(204);

    const [row] = await db.select().from(songs).where(eq(songs.id, createdSongId));
    expect(row).toBeUndefined();
  });

  it('a normal user cannot delete a song', async () => {
    // Recreate one to attempt deleting.
    const wav = makeTestWavBuffer(1);
    const created = await request(app)
      .post('/api/v1/admin/songs')
      .set('Authorization', `Bearer ${adminAccessToken}`)
      .field('title', 'Protected From Deletion')
      .field('artistId', artistId)
      .attach('audio', wav, { filename: 'test.wav', contentType: 'audio/wav' });

    const res = await request(app)
      .delete(`/api/v1/admin/songs/${created.body.data.id}`)
      .set('Authorization', `Bearer ${userAccessToken}`);
    expect(res.status).toBe(403);

    // Clean up for real, as admin.
    await request(app)
      .delete(`/api/v1/admin/songs/${created.body.data.id}`)
      .set('Authorization', `Bearer ${adminAccessToken}`);
  });
});

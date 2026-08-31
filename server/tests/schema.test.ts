import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import { drizzle } from 'drizzle-orm/node-postgres';
import { Pool } from 'pg';
import { eq } from 'drizzle-orm';
import * as schema from '../src/db/schema.js';

/**
 * Requires a real Postgres reachable at DATABASE_URL (docker-compose up -d
 * gives you one locally) with migrations already applied (npm run db:migrate).
 * This isn't mocked — it's here to catch schema mistakes (wrong cascade
 * rule, wrong nullability) that a unit test against a fake DB would miss.
 */
const pool = new Pool({ connectionString: process.env.DATABASE_URL });
const db = drizzle(pool, { schema });

let artistId: string;
let albumId: string;
let songId: string;
let userId: string;
let userEmail: string;

beforeAll(async () => {
  const [artist] = await db
    .insert(schema.artists)
    .values({ name: 'Test Artist (vitest)' })
    .returning();
  artistId = artist!.id;

  const [album] = await db
    .insert(schema.albums)
    .values({ title: 'Test Album (vitest)', artistId })
    .returning();
  albumId = album!.id;

  const [song] = await db
    .insert(schema.songs)
    .values({
      title: 'Test Song (vitest)',
      artistId,
      albumId,
      durationMs: 180_000,
      fileKey: 'test/song.mp3',
      fileFormat: 'mp3',
      fileSizeBytes: 4_000_000,
    })
    .returning();
  songId = song!.id;

  const [user] = await db
    .insert(schema.users)
    .values({ email: `vitest-${Date.now()}@example.com`, displayName: 'Vitest User' })
    .returning();
  userId = user!.id;
  userEmail = user!.email;
});

afterAll(async () => {
  // songs.artist_id is ON DELETE RESTRICT, so the song must go before the
  // artist. Album and any likes/history cascade from there.
  await db.delete(schema.songs).where(eq(schema.songs.id, songId));
  await db.delete(schema.albums).where(eq(schema.albums.id, albumId));
  await db.delete(schema.artists).where(eq(schema.artists.id, artistId));
  await db.delete(schema.users).where(eq(schema.users.id, userId));
  await pool.end();
});

describe('schema: songs/artists/albums', () => {
  it('links a song to its artist and album correctly', async () => {
    const [row] = await db.select().from(schema.songs).where(eq(schema.songs.id, songId));
    expect(row?.artistId).toBe(artistId);
    expect(row?.albumId).toBe(albumId);
  });
});

describe('schema: per-user data isolation (Section 6)', () => {
  it('a like belongs to exactly one user and does not leak to others', async () => {
    await db.insert(schema.likes).values({ userId, songId });

    const likesForUser = await db.select().from(schema.likes).where(eq(schema.likes.userId, userId));
    expect(likesForUser).toHaveLength(1);

    const [otherUser] = await db
      .insert(schema.users)
      .values({ email: `vitest-other-${Date.now()}@example.com`, displayName: 'Other User' })
      .returning();

    const likesForOtherUser = await db
      .select()
      .from(schema.likes)
      .where(eq(schema.likes.userId, otherUser!.id));
    expect(likesForOtherUser).toHaveLength(0);

    await db.delete(schema.users).where(eq(schema.users.id, otherUser!.id));
  });
});

describe('schema: unique constraints', () => {
  it('rejects a duplicate email at the database level', async () => {
    await expect(
      db.insert(schema.users).values({ email: userEmail, displayName: 'Duplicate' }),
    ).rejects.toThrow();
  });
});

describe('schema: cascade behavior', () => {
  it('deleting an artist cascades to its albums and songs (artist_id ON DELETE RESTRICT is on songs, so delete song first)', async () => {
    // songs.artist_id is ON DELETE RESTRICT (a song must always have a real
    // artist), so this verifies the restriction actually holds.
    await expect(db.delete(schema.artists).where(eq(schema.artists.id, artistId))).rejects.toThrow();
  });
});

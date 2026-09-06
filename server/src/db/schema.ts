import {
  pgTable,
  pgEnum,
  uuid,
  text,
  integer,
  bigint,
  boolean,
  timestamp,
  primaryKey,
  uniqueIndex,
} from 'drizzle-orm/pg-core';
import { relations } from 'drizzle-orm';

/**
 * Section E of the architecture doc, as actual Drizzle table definitions.
 * `file_key` / `artwork_key` / `lyrics_key` on songs are opaque strings
 * resolved by whichever StorageProvider is active (AWS or the future J7
 * Prime) — this table never references AWS-specific concepts directly.
 */

export const userRole = pgEnum('user_role', ['USER', 'ADMIN']);
export const lyricsFormat = pgEnum('lyrics_format', ['PLAIN', 'LRC']);

export const users = pgTable('users', {
  id: uuid('id').defaultRandom().primaryKey(),
  email: text('email').notNull().unique(),
  passwordHash: text('password_hash'), // nullable: Google-only accounts have no password
  googleId: text('google_id').unique(),
  displayName: text('display_name').notNull(),
  role: userRole('role').notNull().default('USER'),
  createdAt: timestamp('created_at', { withTimezone: true }).defaultNow().notNull(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).defaultNow().notNull(),
});

export const artists = pgTable('artists', {
  id: uuid('id').defaultRandom().primaryKey(),
  name: text('name').notNull(),
  imageKey: text('image_key'),
  createdAt: timestamp('created_at', { withTimezone: true }).defaultNow().notNull(),
});

export const albums = pgTable('albums', {
  id: uuid('id').defaultRandom().primaryKey(),
  title: text('title').notNull(),
  artistId: uuid('artist_id')
    .notNull()
    .references(() => artists.id, { onDelete: 'cascade' }),
  artworkKey: text('artwork_key'),
  releaseYear: integer('release_year'),
  createdAt: timestamp('created_at', { withTimezone: true }).defaultNow().notNull(),
});

export const songs = pgTable('songs', {
  id: uuid('id').defaultRandom().primaryKey(),
  title: text('title').notNull(),
  artistId: uuid('artist_id')
    .notNull()
    .references(() => artists.id, { onDelete: 'restrict' }),
  albumId: uuid('album_id').references(() => albums.id, { onDelete: 'set null' }),
  genre: text('genre'),
  language: text('language'),
  durationMs: integer('duration_ms').notNull(),

  // Opaque storage keys — never a raw filesystem path or AWS URL. Resolved
  // via StorageProvider.getStreamUrl() at request time (Phase 5/9).
  fileKey: text('file_key').notNull(),
  artworkKey: text('artwork_key'),
  lyricsKey: text('lyrics_key'),
  lyricsFormat: lyricsFormat('lyrics_format'),

  fileFormat: text('file_format').notNull(),
  fileSizeBytes: bigint('file_size_bytes', { mode: 'number' }).notNull(),
  bitrate: integer('bitrate'),
  sampleRate: integer('sample_rate'),

  releaseYear: integer('release_year'),
  trackNumber: integer('track_number'),
  discNumber: integer('disc_number'),

  createdAt: timestamp('created_at', { withTimezone: true }).defaultNow().notNull(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).defaultNow().notNull(),
});

export const playlists = pgTable('playlists', {
  id: uuid('id').defaultRandom().primaryKey(),
  ownerUserId: uuid('owner_user_id')
    .notNull()
    .references(() => users.id, { onDelete: 'cascade' }),
  title: text('title').notNull(),
  description: text('description'),
  isPublic: boolean('is_public').notNull().default(false),
  createdAt: timestamp('created_at', { withTimezone: true }).defaultNow().notNull(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).defaultNow().notNull(),
});

export const playlistSongs = pgTable(
  'playlist_songs',
  {
    playlistId: uuid('playlist_id')
      .notNull()
      .references(() => playlists.id, { onDelete: 'cascade' }),
    songId: uuid('song_id')
      .notNull()
      .references(() => songs.id, { onDelete: 'cascade' }),
    position: integer('position').notNull(),
  },
  (t) => ({
    pk: primaryKey({ columns: [t.playlistId, t.songId] }),
  }),
);

// Per-user data — Section 6: a like/history entry for one user must never
// leak into another user's view of the shared catalog.
export const likes = pgTable(
  'likes',
  {
    userId: uuid('user_id')
      .notNull()
      .references(() => users.id, { onDelete: 'cascade' }),
    songId: uuid('song_id')
      .notNull()
      .references(() => songs.id, { onDelete: 'cascade' }),
    createdAt: timestamp('created_at', { withTimezone: true }).defaultNow().notNull(),
  },
  (t) => ({
    pk: primaryKey({ columns: [t.userId, t.songId] }),
  }),
);

export const history = pgTable('history', {
  id: uuid('id').defaultRandom().primaryKey(),
  userId: uuid('user_id')
    .notNull()
    .references(() => users.id, { onDelete: 'cascade' }),
  songId: uuid('song_id')
    .notNull()
    .references(() => songs.id, { onDelete: 'cascade' }),
  playedAt: timestamp('played_at', { withTimezone: true }).defaultNow().notNull(),
  completionPct: integer('completion_pct'),
  wasSkipped: boolean('was_skipped').notNull().default(false),
});

// Rotated on every refresh (Section G of the architecture doc): the old
// token is revoked, not deleted, so reuse of a stolen refresh token is
// detectable rather than silently accepted.
export const refreshTokens = pgTable(
  'refresh_tokens',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: uuid('user_id')
      .notNull()
      .references(() => users.id, { onDelete: 'cascade' }),
    tokenHash: text('token_hash').notNull(),
    expiresAt: timestamp('expires_at', { withTimezone: true }).notNull(),
    revokedAt: timestamp('revoked_at', { withTimezone: true }),
    createdAt: timestamp('created_at', { withTimezone: true }).defaultNow().notNull(),
  },
  (t) => ({
    tokenHashIdx: uniqueIndex('refresh_tokens_token_hash_idx').on(t.tokenHash),
  }),
);

// --- Relations (used for Drizzle's relational query API in later phases) ---

export const usersRelations = relations(users, ({ many }) => ({
  playlists: many(playlists),
  likes: many(likes),
  history: many(history),
  refreshTokens: many(refreshTokens),
}));

export const artistsRelations = relations(artists, ({ many }) => ({
  albums: many(albums),
  songs: many(songs),
}));

export const albumsRelations = relations(albums, ({ one, many }) => ({
  artist: one(artists, { fields: [albums.artistId], references: [artists.id] }),
  songs: many(songs),
}));

export const songsRelations = relations(songs, ({ one, many }) => ({
  artist: one(artists, { fields: [songs.artistId], references: [artists.id] }),
  album: one(albums, { fields: [songs.albumId], references: [albums.id] }),
  playlistSongs: many(playlistSongs),
  likes: many(likes),
  history: many(history),
}));

export const playlistsRelations = relations(playlists, ({ one, many }) => ({
  owner: one(users, { fields: [playlists.ownerUserId], references: [users.id] }),
  playlistSongs: many(playlistSongs),
}));

export const playlistSongsRelations = relations(playlistSongs, ({ one }) => ({
  playlist: one(playlists, { fields: [playlistSongs.playlistId], references: [playlists.id] }),
  song: one(songs, { fields: [playlistSongs.songId], references: [songs.id] }),
}));

export const likesRelations = relations(likes, ({ one }) => ({
  user: one(users, { fields: [likes.userId], references: [users.id] }),
  song: one(songs, { fields: [likes.songId], references: [songs.id] }),
}));

export const historyRelations = relations(history, ({ one }) => ({
  user: one(users, { fields: [history.userId], references: [users.id] }),
  song: one(songs, { fields: [history.songId], references: [songs.id] }),
}));

export const refreshTokensRelations = relations(refreshTokens, ({ one }) => ({
  user: one(users, { fields: [refreshTokens.userId], references: [users.id] }),
}));



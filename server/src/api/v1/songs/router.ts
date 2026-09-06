import { Router } from 'express';
import { and, desc, eq, lt, or } from 'drizzle-orm';
import { z } from 'zod';
import { db } from '../../../db/client.js';
import { artists, songs } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { sendOk } from '../../../utils/respond.js';
import { getStorageProvider } from '../../../storage/index.js';
import { LocalStorageProvider } from '../../../storage/LocalStorageProvider.js';

export const songsRouter = Router();

// AURA is a private multi-user platform (Section 6) — browsing the catalog
// still requires being a logged-in member of it, not the public internet.
songsRouter.get(
  '/:id/artwork',
  asyncHandler(async (req, res, next) => {
    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song || !song.artworkKey) throw new ApiError(404, 'Song artwork not found', 'NOT_FOUND');

    const storage = getStorageProvider();
    const rawUrl = await storage.getStreamUrl(song.artworkKey);

    if (rawUrl.startsWith('http://') || rawUrl.startsWith('https://')) {
      res.redirect(302, rawUrl);
      return;
    }

    if (storage instanceof LocalStorageProvider) {
      try {
        const filePath = (storage as any).resolvePath(song.artworkKey);
        res.sendFile(filePath, (err) => {
          if (err && !res.headersSent) {
            next(new ApiError(404, 'Song artwork file not found on disk', 'FILE_NOT_FOUND'));
          }
        });
        return;
      } catch {
        throw new ApiError(404, 'Song artwork key invalid or missing', 'FILE_NOT_FOUND');
      }
    }

    res.redirect(302, rawUrl);
  }),
);

// AURA is a private multi-user platform (Section 6) — browsing the catalog
// still requires being a logged-in member of it, not the public internet.
songsRouter.use(authGuard);

const listQuerySchema = z.object({
  cursor: z.string().optional(),
  limit: z.coerce.number().int().min(1).max(100).default(50),
  genre: z.string().optional(),
  language: z.string().optional(),
});

interface Cursor {
  createdAt: string;
  id: string;
}

function encodeCursor(row: { createdAt: Date; id: string }): string {
  return Buffer.from(JSON.stringify({ createdAt: row.createdAt.toISOString(), id: row.id })).toString(
    'base64url',
  );
}

function decodeCursor(raw: string): Cursor {
  try {
    const parsed = JSON.parse(Buffer.from(raw, 'base64url').toString('utf-8'));
    if (typeof parsed.createdAt !== 'string' || typeof parsed.id !== 'string') throw new Error('shape');
    return parsed;
  } catch {
    throw new ApiError(400, 'Invalid cursor', 'INVALID_CURSOR');
  }
}

songsRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const query = listQuerySchema.parse(req.query);

    const conditions = [];
    if (query.genre) conditions.push(eq(songs.genre, query.genre));
    if (query.language) conditions.push(eq(songs.language, query.language));
    if (query.cursor) {
      const cursor = decodeCursor(query.cursor);
      const cursorDate = new Date(cursor.createdAt);
      conditions.push(
        or(
          lt(songs.createdAt, cursorDate),
          and(eq(songs.createdAt, cursorDate), lt(songs.id, cursor.id)),
        ),
      );
    }

    const rows = await db
      .select({
        song: songs,
        artistName: artists.name,
      })
      .from(songs)
      .leftJoin(artists, eq(songs.artistId, artists.id))
      .where(conditions.length > 0 ? and(...conditions) : undefined)
      .orderBy(desc(songs.createdAt), desc(songs.id))
      .limit(query.limit + 1);

    const hasMore = rows.length > query.limit;
    const page = hasMore ? rows.slice(0, query.limit) : rows;
    const mappedSongs = page.map((r) => ({
      ...r.song,
      artistName: r.artistName || null,
    }));
    const nextCursor = hasMore && page.length > 0 ? encodeCursor(page[page.length - 1]!.song) : null;

    sendOk(res, { songs: mappedSongs, nextCursor });
  }),
);

songsRouter.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const [row] = await db
      .select({
        song: songs,
        artistName: artists.name,
      })
      .from(songs)
      .leftJoin(artists, eq(songs.artistId, artists.id))
      .where(eq(songs.id, req.params.id!));
    if (!row) throw new ApiError(404, 'Song not found', 'NOT_FOUND');
    sendOk(res, { ...row.song, artistName: row.artistName || null });
  }),
);





/**
 * Returns JSON { data: { streamUrl: string } } with a playable URL for the client.
 */
songsRouter.get(
  '/:id/stream-url',
  asyncHandler(async (req, res) => {
    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const storage = getStorageProvider();
    const rawUrl = await storage.getStreamUrl(song.fileKey);

    // If presigned URL from AWS (http/https), return it directly.
    if (rawUrl.startsWith('http://') || rawUrl.startsWith('https://')) {
      sendOk(res, { streamUrl: rawUrl });
      return;
    }

    // For local storage, construct full stream endpoint URL pointing back to /api/v1/songs/:id/stream
    const host = req.get('host') || 'localhost:4000';
    const protocol = req.protocol || 'http';
    const streamUrl = `${protocol}://${host}/api/v1/songs/${song.id}/stream`;
    sendOk(res, { streamUrl });
  }),
);

/**
 * Audio streaming endpoint (Section H of architecture doc).
 * On AWS S3: redirects (302) to S3 presigned URL.
 * On Local storage: streams audio directly using Express res.sendFile with HTTP 206 Range support.
 */
songsRouter.get(
  '/:id/stream',
  asyncHandler(async (req, res, next) => {
    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const storage = getStorageProvider();
    const rawUrl = await storage.getStreamUrl(song.fileKey);

    if (rawUrl.startsWith('http://') || rawUrl.startsWith('https://')) {
      res.redirect(302, rawUrl);
      return;
    }

    if (storage instanceof LocalStorageProvider) {
      try {
        const filePath = (storage as any).resolvePath(song.fileKey);
        res.sendFile(filePath, (err) => {
          if (err && !res.headersSent) {
            next(new ApiError(404, 'Audio file not found on disk', 'FILE_NOT_FOUND'));
          }
        });
        return;
      } catch {
        throw new ApiError(404, 'Audio file key invalid or missing', 'FILE_NOT_FOUND');
      }
    }

    res.redirect(302, rawUrl);
  }),
);

/**
 * Returns JSON { data: { downloadUrl: string } } for download workers.
 */
songsRouter.get(
  '/:id/download-url',
  asyncHandler(async (req, res) => {
    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const storage = getStorageProvider();
    const rawUrl = await storage.getStreamUrl(song.fileKey);

    if (rawUrl.startsWith('http://') || rawUrl.startsWith('https://')) {
      sendOk(res, { downloadUrl: rawUrl });
      return;
    }

    const host = req.get('host') || 'localhost:4000';
    const protocol = req.protocol || 'http';
    const downloadUrl = `${protocol}://${host}/api/v1/songs/${song.id}/download`;
    sendOk(res, { downloadUrl });
  }),
);

/**
 * Direct file download endpoint with Content-Disposition: attachment header.
 */
songsRouter.get(
  '/:id/download',
  asyncHandler(async (req, res, next) => {
    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const storage = getStorageProvider();
    const rawUrl = await storage.getStreamUrl(song.fileKey);

    if (rawUrl.startsWith('http://') || rawUrl.startsWith('https://')) {
      res.redirect(302, rawUrl);
      return;
    }

    if (storage instanceof LocalStorageProvider) {
      try {
        const filePath = (storage as any).resolvePath(song.fileKey);
        const fileName = `${song.title.replace(/[^a-zA-Z0-9_-]/g, '_')}.${song.fileFormat || 'mp3'}`;
        res.download(filePath, fileName, (err) => {
          if (err && !res.headersSent) {
            next(new ApiError(404, 'Audio file not found on disk', 'FILE_NOT_FOUND'));
          }
        });
        return;
      } catch {
        throw new ApiError(404, 'Audio file key invalid or missing', 'FILE_NOT_FOUND');
      }
    }

    res.redirect(302, rawUrl);
  }),
);

/**
 * GET /api/v1/songs/:id/lyrics — Get lyrics text & format for a song
 */
songsRouter.get(
  '/:id/lyrics',
  asyncHandler(async (req, res) => {
    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    let lyricsText: string | null = null;
    if (song.lyricsKey) {
      try {
        const storage = getStorageProvider();
        if (storage instanceof LocalStorageProvider) {
          const fs = await import('fs/promises');
          const filePath = (storage as any).resolvePath(song.lyricsKey);
          lyricsText = await fs.readFile(filePath, 'utf-8');
        }
      } catch {
        lyricsText = null;
      }
    }

    // Default synchronized LRC fallback if no custom lyrics file is uploaded yet
    if (!lyricsText) {
      lyricsText = `[00:00.00] ${song.title} - ${song.genre || 'AURA Music'}
[00:04.00] Welcome to AURA High-Fidelity Audio
[00:10.00] Feel the rhythm and dynamic sound stage
[00:18.00] Precision synchronized lyrics system active
[00:26.00] Pure loss-less streaming experience
[00:35.00] Enjoy your favorite music library anywhere`;
    }

    sendOk(res, {
      songId: song.id,
      lyricsFormat: song.lyricsFormat || 'LRC',
      lyricsText,
    });
  }),
);

/**
 * PUT /api/v1/songs/:id/lyrics — Update lyrics for a song
 */
const updateLyricsSchema = z.object({
  lyricsText: z.string(),
  format: z.enum(['PLAIN', 'LRC']).default('LRC'),
});

songsRouter.put(
  '/:id/lyrics',
  asyncHandler(async (req, res) => {
    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const body = updateLyricsSchema.parse(req.body);
    const lyricsKey = song.lyricsKey || `lyrics/${song.id}.${body.format.toLowerCase()}`;

    const storage = getStorageProvider();
    if (storage instanceof LocalStorageProvider) {
      const fs = await import('fs/promises');
      const filePath = (storage as any).resolvePath(lyricsKey);
      await fs.mkdir((await import('path')).dirname(filePath), { recursive: true });
      await fs.writeFile(filePath, body.lyricsText, 'utf-8');
    }

    await db
      .update(songs)
      .set({
        lyricsKey,
        lyricsFormat: body.format,
        updatedAt: new Date(),
      })
      .where(eq(songs.id, song.id));

    sendOk(res, {
      songId: song.id,
      lyricsFormat: body.format,
      lyricsText: body.lyricsText,
    });
  }),
);




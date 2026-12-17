import { Router } from 'express';
import { ilike, or, and, eq } from 'drizzle-orm';
import { z } from 'zod';
import { db } from '../../../db/client.js';
import { albums, artists, songs } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { sendOk } from '../../../utils/respond.js';

export const searchRouter = Router();
searchRouter.use(authGuard);

const searchQuerySchema = z.object({
  q: z.string().optional().default(''),
  genre: z.string().optional(),
  language: z.string().optional(),
  limit: z.coerce.number().int().min(1).max(50).default(20),
});

// GET /api/v1/search — Global search across songs, artists, and albums
searchRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const query = searchQuerySchema.parse(req.query);
    const searchTerm = query.q.trim();

    if (!searchTerm && !query.genre && !query.language) {
      return sendOk(res, { songs: [], artists: [], albums: [] });
    }

    const pattern = `%${searchTerm}%`;

    // 1. Search Songs
    const songConditions = [];
    if (searchTerm) {
      songConditions.push(or(ilike(songs.title, pattern), ilike(artists.name, pattern)));
    }
    if (query.genre) {
      songConditions.push(eq(songs.genre, query.genre));
    }
    if (query.language) {
      songConditions.push(eq(songs.language, query.language));
    }

    const matchedRows = await db
      .select({ song: songs, artistName: artists.name })
      .from(songs)
      .leftJoin(artists, eq(songs.artistId, artists.id))
      .where(and(...songConditions))
      .limit(query.limit);
    const matchedSongs = matchedRows.map((r) => ({ ...r.song, artistName: r.artistName || null }));

    // 2. Search Artists
    const matchedArtists = searchTerm
      ? await db
          .select()
          .from(artists)
          .where(ilike(artists.name, pattern))
          .limit(10)
      : [];

    // 3. Search Albums
    const matchedAlbums = searchTerm
      ? await db
          .select()
          .from(albums)
          .where(ilike(albums.title, pattern))
          .limit(10)
      : [];

    sendOk(res, {
      songs: matchedSongs,
      artists: matchedArtists,
      albums: matchedAlbums,
    });
  }),
);

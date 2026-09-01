import { Router } from 'express';
import { eq, ne } from 'drizzle-orm';
import { z } from 'zod';
import { db } from '../../../db/client.js';
import { songs } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { sendOk } from '../../../utils/respond.js';

export const recommendationsRouter = Router();

recommendationsRouter.use(authGuard);

const smartShuffleQuerySchema = z.object({
  currentSongId: z.string().optional(),
  limit: z.coerce.number().int().min(1).max(50).default(20),
});

/**
 * GET /api/v1/recommendations/smart-shuffle
 * Generates a contextual smart shuffle recommendation queue.
 */
recommendationsRouter.get(
  '/smart-shuffle',
  asyncHandler(async (req, res) => {
    const query = smartShuffleQuerySchema.parse(req.query);

    let seedSong: typeof songs.$inferSelect | undefined;
    if (query.currentSongId) {
      const [found] = await db.select().from(songs).where(eq(songs.id, query.currentSongId));
      seedSong = found;
    }

    const allSongs = await db
      .select()
      .from(songs)
      .where(seedSong ? ne(songs.id, seedSong.id) : undefined);

    if (allSongs.length === 0) {
      sendOk(res, { songs: seedSong ? [seedSong] : [] });
      return;
    }

    // Score songs based on genre/language/artist matching if seed is present
    const scoredSongs = allSongs.map((song) => {
      let score = 1.0;
      if (seedSong) {
        if (seedSong.artistId === song.artistId) score += 4.0;
        if (seedSong.genre && seedSong.genre === song.genre) score += 3.0;
        if (seedSong.language && seedSong.language === song.language) score += 2.0;
      }
      // Add random jitter for freshness
      const weight = score * (0.8 + Math.random() * 0.4);
      return { song, weight };
    });

    // Sort by weighted recommendation score
    scoredSongs.sort((a, b) => b.weight - a.weight);

    const recommended = scoredSongs.slice(0, query.limit).map((item) => item.song);

    sendOk(res, { songs: recommended });
  }),
);

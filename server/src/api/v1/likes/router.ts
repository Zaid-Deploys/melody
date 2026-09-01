import { Router } from 'express';
import { and, desc, eq } from 'drizzle-orm';
import { db } from '../../../db/client.js';
import { likes, songs } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { sendOk } from '../../../utils/respond.js';

export const likesRouter = Router();
likesRouter.use(authGuard);

// GET /api/v1/likes — List liked songs for current user
likesRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;

    const rows = await db
      .select({
        song: songs,
        likedAt: likes.createdAt,
      })
      .from(likes)
      .innerJoin(songs, eq(likes.songId, songs.id))
      .where(eq(likes.userId, userId))
      .orderBy(desc(likes.createdAt));

    const likedSongs = rows.map((r) => r.song);
    sendOk(res, { songs: likedSongs });
  }),
);

// POST /api/v1/likes/:songId — Like a song
likesRouter.post(
  '/:songId',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;
    const songId = req.params.songId!;

    const [song] = await db.select().from(songs).where(eq(songs.id, songId));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    await db
      .insert(likes)
      .values({ userId, songId })
      .onConflictDoNothing();

    sendOk(res, { liked: true });
  }),
);

// DELETE /api/v1/likes/:songId — Unlike a song
likesRouter.delete(
  '/:songId',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;
    const songId = req.params.songId!;

    await db
      .delete(likes)
      .where(and(eq(likes.userId, userId), eq(likes.songId, songId)));

    sendOk(res, { liked: false });
  }),
);

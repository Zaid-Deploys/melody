import { Router } from 'express';
import { desc, eq } from 'drizzle-orm';
import { z } from 'zod';
import { db } from '../../../db/client.js';
import { history, songs } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { sendOk } from '../../../utils/respond.js';

export const historyRouter = Router();
historyRouter.use(authGuard);

const recordHistorySchema = z.object({
  songId: z.string().uuid(),
  completionPct: z.number().int().min(0).max(100).optional(),
  wasSkipped: z.boolean().optional().default(false),
});

// POST /api/v1/history — Record play entry
historyRouter.post(
  '/',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;
    const body = recordHistorySchema.parse(req.body);

    const [song] = await db.select().from(songs).where(eq(songs.id, body.songId));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const [entry] = await db
      .insert(history)
      .values({
        userId,
        songId: body.songId,
        completionPct: body.completionPct,
        wasSkipped: body.wasSkipped,
      })
      .returning();

    sendOk(res, entry);
  }),
);

// GET /api/v1/history — Get user listening history
historyRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;

    const rows = await db
      .select({
        historyId: history.id,
        playedAt: history.playedAt,
        completionPct: history.completionPct,
        wasSkipped: history.wasSkipped,
        song: songs,
      })
      .from(history)
      .innerJoin(songs, eq(history.songId, songs.id))
      .where(eq(history.userId, userId))
      .orderBy(desc(history.playedAt))
      .limit(50);

    sendOk(res, { history: rows });
  }),
);

import { Router } from 'express';
import { eq } from 'drizzle-orm';
import { db } from '../../../db/client.js';
import { artists } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { sendOk } from '../../../utils/respond.js';

export const artistsRouter = Router();
artistsRouter.use(authGuard);

// Expected catalog size (Section 40) is small enough that a full list
// without cursor pagination is fine — songs.ts is where that matters.
artistsRouter.get(
  '/',
  asyncHandler(async (_req, res) => {
    const rows = await db.select().from(artists);
    sendOk(res, { artists: rows });
  }),
);

artistsRouter.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const [artist] = await db.select().from(artists).where(eq(artists.id, req.params.id!));
    if (!artist) throw new ApiError(404, 'Artist not found', 'NOT_FOUND');
    sendOk(res, artist);
  }),
);

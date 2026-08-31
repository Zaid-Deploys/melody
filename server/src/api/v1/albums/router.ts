import { Router } from 'express';
import { eq } from 'drizzle-orm';
import { db } from '../../../db/client.js';
import { albums } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { sendOk } from '../../../utils/respond.js';

export const albumsRouter = Router();
albumsRouter.use(authGuard);

albumsRouter.get(
  '/',
  asyncHandler(async (_req, res) => {
    const rows = await db.select().from(albums);
    sendOk(res, { albums: rows });
  }),
);

albumsRouter.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const [album] = await db.select().from(albums).where(eq(albums.id, req.params.id!));
    if (!album) throw new ApiError(404, 'Album not found', 'NOT_FOUND');
    sendOk(res, album);
  }),
);

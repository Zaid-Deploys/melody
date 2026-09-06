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

albumsRouter.get(
  '/:id/artwork',
  asyncHandler(async (req, res, next) => {
    const [album] = await db.select().from(albums).where(eq(albums.id, req.params.id!));
    if (!album || !album.artworkKey) throw new ApiError(404, 'Album artwork not found', 'NOT_FOUND');

    const { getStorageProvider } = await import('../../../storage/index.js');
    const { LocalStorageProvider } = await import('../../../storage/LocalStorageProvider.js');
    const storage = getStorageProvider();
    const rawUrl = await storage.getStreamUrl(album.artworkKey);

    if (rawUrl.startsWith('http://') || rawUrl.startsWith('https://')) {
      res.redirect(302, rawUrl);
      return;
    }

    if (storage instanceof LocalStorageProvider) {
      try {
        const filePath = (storage as any).resolvePath(album.artworkKey);
        res.sendFile(filePath, (err) => {
          if (err && !res.headersSent) {
            next(new ApiError(404, 'Album artwork file not found on disk', 'FILE_NOT_FOUND'));
          }
        });
        return;
      } catch {
        throw new ApiError(404, 'Album artwork key invalid or missing', 'FILE_NOT_FOUND');
      }
    }

    res.redirect(302, rawUrl);
  }),
);


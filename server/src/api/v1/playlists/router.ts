import { Router } from 'express';
import { and, asc, desc, eq } from 'drizzle-orm';
import { z } from 'zod';
import { db } from '../../../db/client.js';
import { playlistSongs, playlists, songs } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { sendOk } from '../../../utils/respond.js';

export const playlistsRouter = Router();
playlistsRouter.use(authGuard);

const createPlaylistSchema = z.object({
  title: z.string().min(1).max(100),
  description: z.string().max(500).optional(),
  isPublic: z.boolean().optional().default(false),
});

const addSongSchema = z.object({
  songId: z.string().uuid(),
});

// GET /api/v1/playlists — Get user's playlists
playlistsRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;

    const userPlaylists = await db
      .select()
      .from(playlists)
      .where(eq(playlists.ownerUserId, userId))
      .orderBy(desc(playlists.createdAt));

    sendOk(res, { playlists: userPlaylists });
  }),
);

// POST /api/v1/playlists — Create a new playlist
playlistsRouter.post(
  '/',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;
    const body = createPlaylistSchema.parse(req.body);

    const [created] = await db
      .insert(playlists)
      .values({
        ownerUserId: userId,
        title: body.title,
        description: body.description,
        isPublic: body.isPublic,
      })
      .returning();

    sendOk(res, created);
  }),
);

// GET /api/v1/playlists/:id — Get playlist details with song list
playlistsRouter.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const [playlist] = await db
      .select()
      .from(playlists)
      .where(eq(playlists.id, req.params.id!));

    if (!playlist) throw new ApiError(404, 'Playlist not found', 'NOT_FOUND');

    const rows = await db
      .select({
        position: playlistSongs.position,
        song: songs,
      })
      .from(playlistSongs)
      .innerJoin(songs, eq(playlistSongs.songId, songs.id))
      .where(eq(playlistSongs.playlistId, playlist.id))
      .orderBy(asc(playlistSongs.position));

    sendOk(res, {
      playlist,
      songs: rows.map((r) => r.song),
    });
  }),
);

// POST /api/v1/playlists/:id/songs — Add song to playlist
playlistsRouter.post(
  '/:id/songs',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;
    const playlistId = req.params.id!;
    const body = addSongSchema.parse(req.body);

    const [playlist] = await db
      .select()
      .from(playlists)
      .where(and(eq(playlists.id, playlistId), eq(playlists.ownerUserId, userId)));

    if (!playlist) throw new ApiError(404, 'Playlist not found or access denied', 'NOT_FOUND');

    const [song] = await db.select().from(songs).where(eq(songs.id, body.songId));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const existingSongs = await db
      .select()
      .from(playlistSongs)
      .where(eq(playlistSongs.playlistId, playlistId));

    const nextPosition = existingSongs.length + 1;

    await db
      .insert(playlistSongs)
      .values({
        playlistId,
        songId: body.songId,
        position: nextPosition,
      })
      .onConflictDoNothing();

    sendOk(res, { added: true });
  }),
);

// DELETE /api/v1/playlists/:id/songs/:songId — Remove song from playlist
playlistsRouter.delete(
  '/:id/songs/:songId',
  asyncHandler(async (req, res) => {
    const userId = req.user!.id;
    const playlistId = req.params.id!;
    const songId = req.params.songId!;

    const [playlist] = await db
      .select()
      .from(playlists)
      .where(and(eq(playlists.id, playlistId), eq(playlists.ownerUserId, userId)));

    if (!playlist) throw new ApiError(404, 'Playlist not found or access denied', 'NOT_FOUND');

    await db
      .delete(playlistSongs)
      .where(and(eq(playlistSongs.playlistId, playlistId), eq(playlistSongs.songId, songId)));

    sendOk(res, { removed: true });
  }),
);

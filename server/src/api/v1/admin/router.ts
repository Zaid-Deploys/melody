import { randomUUID } from 'node:crypto';
import path from 'node:path';
import { Router } from 'express';
import { eq } from 'drizzle-orm';
import { parseBuffer } from 'music-metadata';
import { db } from '../../../db/client.js';
import { albums, artists, songs, users } from '../../../db/schema.js';
import { authGuard, roleGuard } from '../../../middleware/auth.js';
import { imageUpload, songUpload } from '../../../middleware/upload.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { sendCreated, sendNoContent, sendOk } from '../../../utils/respond.js';
import { getStorageProvider } from '../../../storage/index.js';
import { env } from '../../../config/env.js';
import { createAlbumSchema, createArtistSchema, createSongMetadataSchema, updateSongMetadataSchema } from './schemas.js';

export const adminRouter = Router();

// Every admin route requires a valid token AND the ADMIN role. roleGuard
// checks the role embedded in the token; Section G notes that write routes
// specifically should also re-check against the DB to catch a role that was
// revoked after the token was issued — done here via a direct DB re-check
// rather than trusting the token alone for these destructive operations.
adminRouter.use(authGuard);
adminRouter.use(roleGuard('ADMIN'));

async function assertStillAdmin(userId: string): Promise<void> {
  const [user] = await db.select().from(users).where(eq(users.id, userId));
  if (!user || user.role !== 'ADMIN') {
    throw new ApiError(403, 'Admin privileges have been revoked', 'FORBIDDEN');
  }
}

// ---------------------------------------------------------------------------
// System Statistics
// ---------------------------------------------------------------------------

adminRouter.get(
  '/stats',
  asyncHandler(async (req, res) => {
    await assertStillAdmin(req.user!.id);

    const allSongs = await db.select().from(songs);
    const allArtists = await db.select().from(artists);
    const allAlbums = await db.select().from(albums);
    const allUsers = await db.select().from(users);

    const totalStorageBytes = allSongs.reduce((sum, s) => sum + (s.fileSizeBytes || 0), 0);

    sendOk(res, {
      totalSongs: allSongs.length,
      totalArtists: allArtists.length,
      totalAlbums: allAlbums.length,
      totalUsers: allUsers.length,
      totalStorageBytes,
      storageProvider: env.STORAGE_PROVIDER,
      awsBucket: env.AWS_S3_BUCKET,
      awsKeysPresent: !!(env.AWS_ACCESS_KEY_ID && env.AWS_SECRET_ACCESS_KEY),
    });
  }),
);

// ---------------------------------------------------------------------------
// Artists
// ---------------------------------------------------------------------------

adminRouter.post(
  '/artists',
  asyncHandler(async (req, res) => {
    await assertStillAdmin(req.user!.id);
    const body = createArtistSchema.parse(req.body);
    const [artist] = await db.insert(artists).values({ name: body.name }).returning();
    if (!artist) throw new ApiError(500, 'Failed to create artist', 'INTERNAL_ERROR');
    sendCreated(res, artist);
  }),
);

adminRouter.post(
  '/artists/:id/image',
  imageUpload,
  asyncHandler(async (req, res) => {
    await assertStillAdmin(req.user!.id);
    const file = req.file;
    if (!file) throw new ApiError(400, 'An "image" file is required', 'MISSING_IMAGE_FILE');

    const [artist] = await db.select().from(artists).where(eq(artists.id, req.params.id!));
    if (!artist) throw new ApiError(404, 'Artist not found', 'NOT_FOUND');

    const storage = getStorageProvider();
    const ext = path.extname(file.originalname) || '.jpg';
    const key = `artists/${artist.id}${ext}`;

    await storage.upload({
      key,
      data: file.buffer,
      contentType: file.mimetype,
    });

    const [updatedArtist] = await db
      .update(artists)
      .set({ imageKey: key })
      .where(eq(artists.id, artist.id))
      .returning();

    sendOk(res, updatedArtist);
  }),
);


// ---------------------------------------------------------------------------
// Albums
// ---------------------------------------------------------------------------

adminRouter.post(
  '/albums',
  asyncHandler(async (req, res) => {
    await assertStillAdmin(req.user!.id);
    const body = createAlbumSchema.parse(req.body);

    const [artist] = await db.select().from(artists).where(eq(artists.id, body.artistId));
    if (!artist) throw new ApiError(400, 'artistId does not reference a real artist', 'INVALID_ARTIST');

    const [album] = await db
      .insert(albums)
      .values({ title: body.title, artistId: body.artistId, releaseYear: body.releaseYear })
      .returning();
    if (!album) throw new ApiError(500, 'Failed to create album', 'INTERNAL_ERROR');
    sendCreated(res, album);
  }),
);

// ---------------------------------------------------------------------------
// Songs — the upload workflow from Section 35 of the spec
// ---------------------------------------------------------------------------

adminRouter.post(
  '/songs',
  songUpload,
  asyncHandler(async (req, res) => {
    await assertStillAdmin(req.user!.id);

    const files = req.files as { audio?: Express.Multer.File[]; artwork?: Express.Multer.File[]; lyrics?: Express.Multer.File[] } | undefined;
    const audioFile = files?.audio?.[0];
    if (!audioFile) throw new ApiError(400, 'An "audio" file is required', 'MISSING_AUDIO_FILE');

    const body = createSongMetadataSchema.parse(req.body);

    const [artist] = await db.select().from(artists).where(eq(artists.id, body.artistId));
    if (!artist) throw new ApiError(400, 'artistId does not reference a real artist', 'INVALID_ARTIST');

    if (body.albumId) {
      const [album] = await db.select().from(albums).where(eq(albums.id, body.albumId));
      if (!album) throw new ApiError(400, 'albumId does not reference a real album', 'INVALID_ALBUM');
    }

    // Real audio inspection, not a fake/assumed duration — Section 38: no
    // fake functionality. music-metadata reads the actual file structure.
    let durationMs: number;
    let bitrate: number | undefined;
    let sampleRate: number | undefined;
    try {
      const metadata = await parseBuffer(audioFile.buffer, audioFile.mimetype);
      if (!metadata.format.duration) {
        throw new Error('no duration in parsed metadata');
      }
      durationMs = Math.round(metadata.format.duration * 1000);
      bitrate = metadata.format.bitrate ? Math.round(metadata.format.bitrate) : undefined;
      sampleRate = metadata.format.sampleRate;
    } catch {
      throw new ApiError(400, 'Could not read audio metadata from the uploaded file — is it a valid audio file?', 'INVALID_AUDIO_FILE');
    }

    const storage = getStorageProvider();
    const songId = randomUUID();
    const audioExt = path.extname(audioFile.originalname) || '.mp3';

    const audioUpload = await storage.upload({
      key: `songs/${songId}${audioExt}`,
      data: audioFile.buffer,
      contentType: audioFile.mimetype,
    });

    let artworkKey: string | undefined;
    const artworkFile = files?.artwork?.[0];
    if (artworkFile) {
      const artworkExt = path.extname(artworkFile.originalname) || '.jpg';
      const result = await storage.upload({
        key: `artwork/${songId}${artworkExt}`,
        data: artworkFile.buffer,
        contentType: artworkFile.mimetype,
      });
      artworkKey = result.key;
    }

    let lyricsKey: string | undefined;
    let lyricsFormat: 'PLAIN' | 'LRC' | undefined;
    const lyricsFile = files?.lyrics?.[0];
    if (lyricsFile) {
      const lyricsExt = path.extname(lyricsFile.originalname);
      lyricsFormat = lyricsExt.toLowerCase() === '.lrc' ? 'LRC' : 'PLAIN';
      const result = await storage.upload({
        key: `lyrics/${songId}${lyricsExt || '.txt'}`,
        data: lyricsFile.buffer,
        contentType: 'text/plain',
      });
      lyricsKey = result.key;
    }

    const [song] = await db
      .insert(songs)
      .values({
        title: body.title,
        artistId: body.artistId,
        albumId: body.albumId,
        genre: body.genre,
        language: body.language,
        durationMs,
        fileKey: audioUpload.key,
        artworkKey,
        lyricsKey,
        lyricsFormat,
        fileFormat: audioExt.replace('.', ''),
        fileSizeBytes: audioUpload.sizeBytes,
        bitrate,
        sampleRate,
        trackNumber: body.trackNumber,
        discNumber: body.discNumber,
        releaseYear: body.releaseYear,
      })
      .returning();

    if (!song) throw new ApiError(500, 'Failed to create song record', 'INTERNAL_ERROR');
    sendCreated(res, song);
  }),
);

adminRouter.patch(
  '/songs/:id',
  asyncHandler(async (req, res) => {
    await assertStillAdmin(req.user!.id);
    const body = updateSongMetadataSchema.parse(req.body);

    const [song] = await db
      .update(songs)
      .set({ ...body, updatedAt: new Date() })
      .where(eq(songs.id, req.params.id!))
      .returning();

    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');
    sendOk(res, song);
  }),
);

adminRouter.delete(
  '/songs/:id',
  asyncHandler(async (req, res) => {
    await assertStillAdmin(req.user!.id);

    const [song] = await db.select().from(songs).where(eq(songs.id, req.params.id!));
    if (!song) throw new ApiError(404, 'Song not found', 'NOT_FOUND');

    const storage = getStorageProvider();
    await storage.delete(song.fileKey);
    if (song.artworkKey) await storage.delete(song.artworkKey);
    if (song.lyricsKey) await storage.delete(song.lyricsKey);

    await db.delete(songs).where(eq(songs.id, req.params.id!));
    sendNoContent(res);
  }),
);

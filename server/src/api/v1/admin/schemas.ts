import { z } from 'zod';

export const createArtistSchema = z.object({
  name: z.string().min(1).max(200),
});

export const createAlbumSchema = z.object({
  title: z.string().min(1).max(200),
  artistId: z.string().uuid(),
  releaseYear: z.coerce.number().int().min(1900).max(2100).optional(),
});

// Multipart fields arrive as strings — coerce numeric ones.
export const createSongMetadataSchema = z.object({
  title: z.string().min(1).max(300),
  artistId: z.string().uuid(),
  albumId: z.string().uuid().optional(),
  genre: z.string().max(100).optional(),
  language: z.string().max(50).optional(),
  trackNumber: z.coerce.number().int().positive().optional(),
  discNumber: z.coerce.number().int().positive().optional(),
  releaseYear: z.coerce.number().int().min(1900).max(2100).optional(),
});

export const updateSongMetadataSchema = z.object({
  title: z.string().min(1).max(300).optional(),
  artistId: z.string().uuid().optional(),
  albumId: z.string().uuid().nullable().optional(),
  genre: z.string().max(100).optional(),
  language: z.string().max(50).optional(),
  trackNumber: z.coerce.number().int().positive().optional(),
  discNumber: z.coerce.number().int().positive().optional(),
  releaseYear: z.coerce.number().int().min(1900).max(2100).optional(),
});

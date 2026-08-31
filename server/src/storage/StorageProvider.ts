/**
 * StorageProvider is the single abstraction the entire rest of the backend
 * depends on for reading/writing audio, artwork, and lyrics files.
 *
 * Section 10 & 30 of the spec: swapping `STORAGE_PROVIDER=aws` for
 * `STORAGE_PROVIDER=local` in env config (see config/env.ts) is meant to be
 * the *entire* change required to move AURA from AWS onto the Samsung J7
 * Prime. No route handler, service, or Android client should ever import
 * `AwsStorageProvider` or `LocalStorageProvider` directly — only this
 * interface, resolved once at startup via `getStorageProvider()`.
 *
 * Implementations (AwsStorageProvider, LocalStorageProvider) land in
 * Phase 5 (Music upload/library), once we have real files to move around.
 * This file exists now so every later phase is written against a stable
 * contract instead of us guessing the shape mid-implementation.
 */
export interface UploadResult {
  /** Opaque key stored in the DB (songs.file_key / artwork_key / lyrics_key). Never a raw filesystem path or URL. */
  key: string;
  sizeBytes: number;
}

export interface StorageProvider {
  /**
   * Upload a file's bytes and return the opaque key to persist in the DB.
   */
  upload(params: { key: string; data: Buffer | NodeJS.ReadableStream; contentType: string }): Promise<UploadResult>;

  /**
   * Resolve a stored key into something the client can stream/download from.
   * On AWS this returns a short-lived presigned URL. On the J7 (no S3 to
   * redirect to), this returns a local URL served directly by this same
   * Express app with Range support. Either way, the Android client just
   * gets back a URL — see Section H of the architecture doc.
   */
  getStreamUrl(key: string, expiresInSeconds?: number): Promise<string>;

  /**
   * Permanently delete a file (admin-only operation — see roleGuard middleware).
   */
  delete(key: string): Promise<void>;
}

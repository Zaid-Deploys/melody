import { mkdir, unlink, writeFile } from 'node:fs/promises';
import { createReadStream } from 'node:fs';
import path from 'node:path';
import type { StorageProvider, UploadResult } from './StorageProvider.js';
import { env } from '../config/env.js';

/**
 * Stores files directly on disk under LOCAL_STORAGE_ROOT. This is the
 * Samsung J7 Prime target (Section 30/10) — same interface as
 * AwsStorageProvider, just a plain filesystem instead of S3.
 *
 * getStreamUrl() returns a relative path under /local-media/ rather than an
 * absolute URL; the actual Range-capable static handler that serves it
 * lands in Phase 9 (Streaming). Upload/delete are fully real and tested now
 * since they don't depend on that route existing yet.
 */
export class LocalStorageProvider implements StorageProvider {
  private readonly root: string;

  constructor(root: string = env.LOCAL_STORAGE_ROOT) {
    this.root = root;
  }

  private resolvePath(key: string): string {
    // Reject any key that could escape the storage root via `..` traversal.
    const resolved = path.resolve(this.root, key);
    if (!resolved.startsWith(path.resolve(this.root))) {
      throw new Error(`Refusing to write outside storage root: ${key}`);
    }
    return resolved;
  }

  async upload(params: {
    key: string;
    data: Buffer | NodeJS.ReadableStream;
    contentType: string;
  }): Promise<UploadResult> {
    const filePath = this.resolvePath(params.key);
    await mkdir(path.dirname(filePath), { recursive: true });

    let buffer: Buffer;
    if (Buffer.isBuffer(params.data)) {
      buffer = params.data;
    } else {
      const chunks: Buffer[] = [];
      for await (const chunk of params.data) {
        chunks.push(Buffer.isBuffer(chunk) ? chunk : Buffer.from(chunk));
      }
      buffer = Buffer.concat(chunks);
    }

    await writeFile(filePath, buffer);
    return { key: params.key, sizeBytes: buffer.byteLength };
  }

  async getStreamUrl(key: string): Promise<string> {
    return `/local-media/${key}`;
  }

  async delete(key: string): Promise<void> {
    try {
      await unlink(this.resolvePath(key));
    } catch (err) {
      // Deleting something already gone is not an error worth surfacing —
      // the end state (file doesn't exist) is what the caller wanted.
      if ((err as NodeJS.ErrnoException).code !== 'ENOENT') throw err;
    }
  }

  /** Used by the Phase 9 stream route; exposed here so that route can stay a thin wrapper. */
  createReadStreamFor(key: string) {
    return createReadStream(this.resolvePath(key));
  }
}

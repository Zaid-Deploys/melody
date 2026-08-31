import { afterAll, describe, expect, it } from 'vitest';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { existsSync } from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { LocalStorageProvider } from '../src/storage/LocalStorageProvider.js';

describe('LocalStorageProvider', () => {
  let testRoot: string;

  async function freshProvider() {
    testRoot = await mkdtemp(path.join(os.tmpdir(), 'aura-storage-test-'));
    return new LocalStorageProvider(testRoot);
  }

  afterAll(async () => {
    if (testRoot) await rm(testRoot, { recursive: true, force: true });
  });

  it('writes a real file to disk and reports its exact size', async () => {
    const provider = await freshProvider();
    const data = Buffer.from('this is a fake audio file for testing');

    const result = await provider.upload({ key: 'songs/test.mp3', data, contentType: 'audio/mpeg' });

    expect(result.sizeBytes).toBe(data.byteLength);
    const written = await readFile(path.join(testRoot, 'songs/test.mp3'));
    expect(written.equals(data)).toBe(true);
  });

  it('creates nested directories automatically', async () => {
    const provider = await freshProvider();
    await provider.upload({
      key: 'artwork/deeply/nested/cover.jpg',
      data: Buffer.from('fake image bytes'),
      contentType: 'image/jpeg',
    });

    expect(existsSync(path.join(testRoot, 'artwork/deeply/nested/cover.jpg'))).toBe(true);
  });

  it('actually deletes the file, not just returns success', async () => {
    const provider = await freshProvider();
    await provider.upload({ key: 'songs/to-delete.mp3', data: Buffer.from('x'), contentType: 'audio/mpeg' });
    expect(existsSync(path.join(testRoot, 'songs/to-delete.mp3'))).toBe(true);

    await provider.delete('songs/to-delete.mp3');
    expect(existsSync(path.join(testRoot, 'songs/to-delete.mp3'))).toBe(false);
  });

  it('does not throw when deleting a key that was never uploaded', async () => {
    const provider = await freshProvider();
    await expect(provider.delete('songs/never-existed.mp3')).resolves.not.toThrow();
  });

  it('refuses to write outside the storage root via path traversal', async () => {
    const provider = await freshProvider();
    await expect(
      provider.upload({ key: '../../etc/passwd', data: Buffer.from('x'), contentType: 'text/plain' }),
    ).rejects.toThrow(/outside storage root/);
  });

  it('getStreamUrl returns a local-media path for the key', async () => {
    const provider = await freshProvider();
    const url = await provider.getStreamUrl('songs/test.mp3');
    expect(url).toBe('/local-media/songs/test.mp3');
  });
});

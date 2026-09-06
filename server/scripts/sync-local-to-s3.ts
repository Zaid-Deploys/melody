import fs from 'node:fs/promises';
import path from 'node:path';
import 'dotenv/config';
import { db } from '../src/db/client.js';
import { songs } from '../src/db/schema.js';
import { AwsStorageProvider } from '../src/storage/AwsStorageProvider.js';

async function runSync() {
  console.log('🔄 Starting local-to-S3 sync script...');

  const awsStorage = new AwsStorageProvider();
  const allSongs = await db.select().from(songs);

  console.log(`Found ${allSongs.length} songs in database.`);

  const localDirs = ['./local-music-storage', './storage', '/app/storage', '/app/local-music-storage'];

  async function findLocalFile(key: string): Promise<string | null> {
    for (const dir of localDirs) {
      const candidate = path.join(dir, key);
      try {
        await fs.access(candidate);
        return candidate;
      } catch {
        // file not found in this dir
      }
    }
    return null;
  }

  let uploadedCount = 0;
  let missingCount = 0;

  for (const song of allSongs) {
    console.log(`\n🎵 Processing track: "${song.title}" (${song.id})`);

    // 1. Audio file
    const localAudioPath = await findLocalFile(song.fileKey);
    if (localAudioPath) {
      const buffer = await fs.readFile(localAudioPath);
      const ext = path.extname(song.fileKey).replace('.', '') || 'mp3';
      const contentType = ext === 'flac' ? 'audio/flac' : 'audio/mpeg';
      console.log(`  Uploading audio file (${buffer.byteLength} bytes) from ${localAudioPath}...`);
      await awsStorage.upload({ key: song.fileKey, data: buffer, contentType });
      uploadedCount++;
    } else {
      console.log(`  ⚠️ Audio file not found locally for key: ${song.fileKey}`);
      missingCount++;
    }

    // 2. Artwork file
    if (song.artworkKey) {
      const localArtworkPath = await findLocalFile(song.artworkKey);
      if (localArtworkPath) {
        const buffer = await fs.readFile(localArtworkPath);
        console.log(`  Uploading artwork file (${buffer.byteLength} bytes) from ${localArtworkPath}...`);
        await awsStorage.upload({ key: song.artworkKey, data: buffer, contentType: 'image/jpeg' });
        uploadedCount++;
      }
    }

    // 3. Lyrics file
    if (song.lyricsKey) {
      const localLyricsPath = await findLocalFile(song.lyricsKey);
      if (localLyricsPath) {
        const buffer = await fs.readFile(localLyricsPath);
        console.log(`  Uploading lyrics file (${buffer.byteLength} bytes) from ${localLyricsPath}...`);
        await awsStorage.upload({ key: song.lyricsKey, data: buffer, contentType: 'text/plain' });
        uploadedCount++;
      }
    }
  }

  console.log('\n==========================================');
  console.log(`✅ Sync Completed: ${uploadedCount} files uploaded to S3, ${missingCount} audio files missing locally.`);
  console.log('==========================================');
  process.exit(0);
}

runSync().catch((err) => {
  console.error('❌ Sync failed:', err);
  process.exit(1);
});

import 'dotenv/config';
import fs from 'node:fs/promises';
import path from 'node:path';
import { randomUUID } from 'node:crypto';
import { db } from '../src/db/client.js';
import { artists } from '../src/db/schema.js';
import { AwsStorageProvider } from '../src/storage/AwsStorageProvider.js';

async function main() {
  const name = process.argv[2];
  const imagePathOrUrl = process.argv[3];

  if (!name) {
    console.log('\nUsage: DATABASE_URL="postgres://aura:aura@localhost:5432/aura" npx tsx scripts/add-artist.ts "Artist Name" [image_path_or_url]\n');
    process.exit(1);
  }

  const artistId = randomUUID();
  let s3Key: string | null = null;

  if (imagePathOrUrl) {
    let buffer: Buffer;
    let ext = '.jpg';

    if (imagePathOrUrl.startsWith('http://') || imagePathOrUrl.startsWith('https://')) {
      console.log(`Downloading image from URL: ${imagePathOrUrl}...`);
      const res = await fetch(imagePathOrUrl);
      if (!res.ok) throw new Error(`Failed to download image: ${res.statusText}`);
      buffer = Buffer.from(await res.arrayBuffer());
    } else {
      console.log(`Reading local image file from: ${imagePathOrUrl}...`);
      buffer = await fs.readFile(imagePathOrUrl);
      ext = path.extname(imagePathOrUrl) || '.jpg';
    }

    s3Key = `artists/${artistId}${ext}`;
    console.log(`Uploading image to S3 key: ${s3Key}...`);
    const storage = new AwsStorageProvider();
    await storage.upload({
      key: s3Key,
      data: buffer,
      contentType: ext.toLowerCase() === '.png' ? 'image/png' : 'image/jpeg',
    });
  }

  console.log(`Creating artist "${name}" in database...`);
  const [newArtist] = await db
    .insert(artists)
    .values({
      id: artistId,
      name,
      imageKey: s3Key,
    })
    .returning();

  console.log('\n==========================================');
  console.log('✅ Artist Created Successfully:');
  console.log(JSON.stringify(newArtist, null, 2));
  console.log('==========================================\n');

  process.exit(0);
}

main().catch((err) => {
  console.error('❌ Error adding artist:', err);
  process.exit(1);
});

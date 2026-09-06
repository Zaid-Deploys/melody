import 'dotenv/config';
import { S3Client, ListObjectsV2Command } from '@aws-sdk/client-s3';
import { eq } from 'drizzle-orm';
import { db } from '../src/db/client.js';
import { songs, artists } from '../src/db/schema.js';

async function main() {
  console.log('Fetching artists from database...');
  const allArtists = await db.select().from(artists);
  if (allArtists.length === 0) {
    console.error('No artists in database! Run add-artist script first.');
    process.exit(1);
  }

  const atifAslam = allArtists.find(a => a.name.toLowerCase().includes('atif')) || allArtists[0];
  console.log(`Assigning songs to artist: "${atifAslam.name}" (${atifAslam.id})`);

  const s3Client = new S3Client({
    region: process.env.AWS_REGION || 'us-east-1',
    credentials: {
      accessKeyId: (process.env.AWS_ACCESS_KEY_ID || '').trim(),
      secretAccessKey: (process.env.AWS_SECRET_ACCESS_KEY || '').trim(),
    },
  });

  console.log('Listing objects in S3 bucket...');
  const bucket = process.env.AWS_S3_BUCKET || 'aura-music-storage-zaid';
  const s3Res = await s3Client.send(new ListObjectsV2Command({ Bucket: bucket, Prefix: 'songs/' }));
  const objects = s3Res.Contents || [];

  console.log(`Found ${objects.length} song object(s) in S3.`);

  for (const obj of objects) {
    if (!obj.Key || !obj.Key.endsWith('.mp3')) continue;

    // extract song ID from key e.g. songs/7d227c2f-8bad-4f33-a62c-e00fc41ab381.mp3 -> 7d227c2f-8bad-4f33-a62c-e00fc41ab381
    const songId = obj.Key.replace('songs/', '').replace('.mp3', '');
    console.log(`Processing S3 song: ${obj.Key} (ID: ${songId})...`);

    const existing = await db.select().from(songs).where(eq(songs.id, songId));
    if (existing.length > 0) {
      console.log(`  Song ${songId} already exists in database.`);
      continue;
    }

    const inserted = await db.insert(songs).values({
      id: songId,
      title: 'Tera Hone Laga Hoon',
      artistId: atifAslam.id,
      genre: 'Romantic / Bollywood',
      language: 'Hindi',
      durationMs: 238000,
      fileKey: obj.Key,
      fileFormat: 'mp3',
      fileSizeBytes: obj.Size || 5419436,
      releaseYear: 2009,
    }).returning();

    console.log('  ✅ Seeded song into database:', inserted[0]);
  }

  process.exit(0);
}

main().catch((err) => {
  console.error('❌ Error seeding S3 songs:', err);
  process.exit(1);
});

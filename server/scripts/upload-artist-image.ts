import 'dotenv/config';
import { eq } from 'drizzle-orm';
import { db } from '../src/db/client.js';
import { artists } from '../src/db/schema.js';
import { getStorageProvider } from '../src/storage/index.js';

// Curated high quality music artist portrait photos (Unsplash)
const sampleArtistPhotos = [
  'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=800&auto=format&fit=crop&q=80',
  'https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=800&auto=format&fit=crop&q=80',
  'https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=800&auto=format&fit=crop&q=80',
];

async function main() {
  const allArtists = await db.select().from(artists);
  console.log(`Total artists in database: ${allArtists.length}`);

  if (allArtists.length === 0) {
    console.log('No artists found in database!');
    process.exit(0);
  }

  const storage = getStorageProvider();

  for (let i = 0; i < allArtists.length; i++) {
    const artist = allArtists[i]!;
    console.log(`Processing artist: "${artist.name}" (${artist.id})...`);

    const imageUrl = sampleArtistPhotos[i % sampleArtistPhotos.length]!;
    console.log(`Downloading artist photo from: ${imageUrl}...`);

    const res = await fetch(imageUrl);
    if (!res.ok) {
      console.error(`Failed to fetch image for ${artist.name}: ${res.statusText}`);
      continue;
    }

    const arrayBuffer = await res.arrayBuffer();
    const buffer = Buffer.from(arrayBuffer);
    const key = `artists/${artist.id}.jpg`;

    console.log(`Uploading to storage key: ${key}...`);
    await storage.upload({
      key,
      data: buffer,
      contentType: 'image/jpeg',
    });

    console.log(`Updating PostgreSQL database for artist ${artist.id}...`);
    const [updated] = await db
      .update(artists)
      .set({ imageKey: key })
      .where(eq(artists.id, artist.id))
      .returning();

    console.log(`✅ Updated artist "${artist.name}": imageKey = ${updated?.imageKey}`);
  }

  process.exit(0);
}

main().catch((err) => {
  console.error('❌ Error uploading artist images:', err);
  process.exit(1);
});


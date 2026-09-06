import { db } from './db/client.js';
import { artists, songs } from './db/schema.js';

async function main() {
  const allArtists = await db.select().from(artists);
  const allSongs = await db.select().from(songs);
  console.log('ARTISTS:', JSON.stringify(allArtists, null, 2));
  console.log('SONGS:', JSON.stringify(allSongs, null, 2));
  process.exit(0);
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});

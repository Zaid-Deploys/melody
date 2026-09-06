import 'dotenv/config';
import jwt from 'jsonwebtoken';
import { eq } from 'drizzle-orm';
import { db } from '../src/db/client.js';
import { users, artists } from '../src/db/schema.js';

async function test() {
  const [user] = await db.select().from(users);
  const [artist] = await db.select().from(artists);
  console.log(`Testing with artist: "${artist.name}" (${artist.id})`);
  console.log(`Database imageKey: "${artist.imageKey}"`);

  const secret = process.env.JWT_ACCESS_SECRET || 'super_secret_random_key_min_32_chars_long';
  const token = jwt.sign({ sub: user.id, email: user.email, role: user.role }, secret);

  const endpoint = `http://localhost:4000/api/v1/artists/${artist.id}/image`;
  console.log(`Sending GET request to ${endpoint}...`);

  const res = await fetch(endpoint, {
    headers: { Authorization: `Bearer ${token}` },
    redirect: 'manual',
  });

  console.log(`HTTP Status: ${res.status} ${res.statusText}`);
  const redirectUrl = res.headers.get('location');
  console.log(`Redirect Location Header (S3 Signed URL): ${redirectUrl}`);

  if (res.status === 302 && redirectUrl?.includes('aura-music-storage-zaid')) {
    console.log('✅ TEST PASSED: Successfully returned 302 Redirect to S3 signed image URL!');
  } else {
    console.error('❌ TEST FAILED: Endpoint did not return expected 302 S3 redirect!');
    process.exit(1);
  }

  process.exit(0);
}

test().catch((err) => {
  console.error('Test error:', err);
  process.exit(1);
});

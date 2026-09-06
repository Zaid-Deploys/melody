import 'dotenv/config';
import { z } from 'zod';

/**
 * Single source of truth for server configuration.
 *
 * Nothing else in the codebase should read `process.env` directly — every
 * other module imports `env` from here. This is also the one place that
 * decides which StorageProvider is active (Section 10/28 of the spec):
 * flipping STORAGE_PROVIDER from "aws" to "local" is the entire diff needed
 * to move AURA from AWS onto the Samsung J7 Prime.
 */
const envSchema = z.object({
  PORT: z.coerce.number().int().positive().default(4000),
  NODE_ENV: z.enum(['development', 'production', 'test']).default('development'),

  STORAGE_PROVIDER: z
    .enum(['aws', 's3', 'local'])
    .optional()
    .transform((val) => {
      console.log(`[Config] STORAGE_PROVIDER env value: "${val}"`);
      console.log(`[Config] AWS_S3_BUCKET present: ${!!process.env.AWS_S3_BUCKET}`);

      if (val === 's3' || val === 'aws') return 'aws';
      if (val === 'local') return 'local';

      if (process.env.AWS_S3_BUCKET || process.env.AWS_ACCESS_KEY_ID) {
        console.log('[Config] Auto-selecting "aws" provider due to AWS env vars');
        return 'aws';
      }
      return 'local';
    }),

  // Comma-separated list of origins the Android app (or a future web client)
  // is allowed to call this API from. Empty in development, since the
  // Android app talks over a raw base URL, not a browser origin.
  ALLOWED_ORIGINS: z
    .string()
    .default('')
    .transform((val) => val.split(',').map((s) => s.trim()).filter(Boolean)),

  AWS_REGION: z.string().optional(),
  AWS_S3_BUCKET: z.string().optional(),
  AWS_ACCESS_KEY_ID: z.string().optional(),
  AWS_SECRET_ACCESS_KEY: z.string().optional(),

  LOCAL_STORAGE_ROOT: z.string().default('./local-music-storage'),

  DATABASE_URL: z.string().min(1, 'DATABASE_URL is required'),

  JWT_ACCESS_SECRET: z.string().min(16, 'JWT_ACCESS_SECRET must be at least 16 characters'),
  JWT_ACCESS_TTL: z.string().default('15m'),
  JWT_REFRESH_TTL_DAYS: z.coerce.number().int().positive().default(30),
  GOOGLE_OAUTH_CLIENT_ID: z.string().optional(),
});

const parsed = envSchema.safeParse(process.env);

if (!parsed.success) {
  // Fail loudly and immediately at boot — a misconfigured server should
  // never start half-broken and fail mysteriously on the first real request.
  console.error('❌ Invalid environment configuration:');
  console.error(parsed.error.flatten().fieldErrors);
  process.exit(1);
}

if (parsed.data.STORAGE_PROVIDER === 'aws' && (!parsed.data.AWS_REGION || !parsed.data.AWS_S3_BUCKET)) {
  console.error('❌ STORAGE_PROVIDER=aws requires AWS_REGION and AWS_S3_BUCKET to be set.');
  process.exit(1);
}

export const env = parsed.data;
export type Env = typeof env;

import { migrate } from 'drizzle-orm/node-postgres/migrator';
import { drizzle } from 'drizzle-orm/node-postgres';
import { Pool } from 'pg';
import { env } from '../config/env.js';
import { logger } from '../utils/logger.js';

/**
 * Applies every migration in ./drizzle that hasn't run yet, tracked via
 * Drizzle's own migrations table. Run with `npm run db:migrate`. Safe to
 * run repeatedly — already-applied migrations are skipped.
 */
export async function runMigrations() {
  const pool = new Pool({ connectionString: env.DATABASE_URL });
  const db = drizzle(pool);

  logger.info('Running migrations...');
  await migrate(db, { migrationsFolder: './drizzle' });
  logger.info('Migrations complete.');

  await pool.end();
}

// Execute directly if run via CLI script
if (import.meta.url === `file://${process.argv[1]}`) {
  runMigrations().catch((err) => {
    logger.error('Migration failed', { error: err instanceof Error ? err.message : String(err) });
    process.exit(1);
  });
}


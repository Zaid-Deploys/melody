// Boots the server. Kept separate from app.ts so tests can import the
// Express app directly (via supertest) without opening a real network port.
import { env } from './config/env.js';
import { logger } from './utils/logger.js';
import { app } from './app.js';
import { runMigrations } from './db/migrate.js';

async function bootstrap() {
  try {
    await runMigrations();
  } catch (err) {
    logger.error('Failed to run database migrations', {
      error: err instanceof Error ? err.message : String(err),
    });
  }

  app.listen(env.PORT, () => {
    logger.info(`AURA server listening on port ${env.PORT}`, {
      storageProvider: env.STORAGE_PROVIDER,
      nodeEnv: env.NODE_ENV,
    });
  });
}

bootstrap();


import { drizzle } from 'drizzle-orm/node-postgres';
import { Pool } from 'pg';
import { env } from '../config/env.js';
import * as schema from './schema.js';

/**
 * The one Postgres connection pool for the whole app. Every repository/
 * route imports `db` from here rather than creating its own pool — this is
 * also the only file that changes if the connection string format ever
 * needs to differ between AWS RDS/local-Postgres-on-EC2 and a future
 * Postgres/SQLite instance on the J7 Prime.
 */
const pool = new Pool({ connectionString: env.DATABASE_URL });

export const db = drizzle(pool, { schema });
export type Database = typeof db;

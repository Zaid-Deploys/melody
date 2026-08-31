# AURA Server

Node.js + TypeScript backend for AURA. Designed to run identically on:
- an AWS EC2 instance (Phase 1 target), and later
- a Samsung J7 Prime running Termux (Phase 20 target)

with the only difference being one environment variable: `STORAGE_PROVIDER`.

## Setup

```bash
cp .env.example .env
npm install
docker compose up -d        # local Postgres for development
npm run dev                 # starts the API with hot reload on PORT (default 4000)
```

Verify it's alive:

```bash
curl http://localhost:4000/health
# { "status": "ok", "storageProvider": "local", "env": "development", ... }
```

## Database (Phase 3)

Schema lives in `src/db/schema.ts` as Drizzle table definitions — this is
the single source of truth for the DB shape, matching Section E of the
architecture doc.

```bash
docker compose up -d          # local Postgres (or use your own)
npm run db:generate           # regenerate SQL migrations after a schema.ts change
npm run db:migrate            # apply pending migrations
npm run db:studio             # optional: browse the DB in Drizzle Studio
```

Key design points enforced by the schema itself, not just convention:
- `songs.file_key` / `artwork_key` / `lyrics_key` are opaque strings, never
  raw paths or AWS URLs — resolved by `StorageProvider` at request time.
- `songs.artist_id` is `ON DELETE RESTRICT` — you cannot delete an artist
  out from under songs that reference it; delete the songs first.
- `likes`, `history`, and `playlists` all cascade from `users` and `songs`,
  and are scoped per-user by design (Section 6) — `tests/schema.test.ts`
  verifies a like never leaks across users.
- Every route/service imports the shared `db` client from
  `src/db/client.ts` rather than opening its own connection pool.

## Authentication (Phase 4)

- `POST /api/v1/auth/register`, `/login`, `/google`, `/refresh`, `/logout`
- `GET/PATCH/DELETE /api/v1/users/me` — all behind `authGuard`
- Passwords: argon2id (`src/utils/password.ts`)
- Access tokens: short-lived JWTs (`src/utils/tokens.ts`)
- Refresh tokens: opaque random values, only their SHA-256 hash is stored,
  **rotated on every use** — reusing an already-rotated token is rejected
  with `INVALID_REFRESH_TOKEN`, which is what catches token theft/replay
- Google Sign-In: verified server-side against Google's public keys via
  `google-auth-library` (`src/services/googleAuth.ts`); returns `501
  GOOGLE_NOT_CONFIGURED` until `GOOGLE_OAUTH_CLIENT_ID` is set in `.env`
- `roleGuard('ADMIN')` checks the role embedded in the access token — good
  enough for reads, but Phase 16's admin **write** routes will additionally
  re-check the role against the database, since a token from minutes ago
  could be stale if that admin's role was just revoked

## Music upload/library (Phase 5)

- `StorageProvider` now has two real implementations:
  - `LocalStorageProvider` (`src/storage/LocalStorageProvider.ts`) — writes
    to `LOCAL_STORAGE_ROOT` on disk. Fully tested (upload, nested dirs,
    delete, path-traversal rejection).
  - `AwsStorageProvider` (`src/storage/AwsStorageProvider.ts`) — S3-backed,
    presigned URLs via `@aws-sdk/s3-request-presigner`. Written against the
    documented SDK contract and typechecks cleanly, but **has not been run
    against a real AWS bucket** — there's no way to verify that without real
    credentials, so treat it as unverified until Phase 19 (AWS deployment).
  - `getStorageProvider()` (`src/storage/index.ts`) picks between them based
    on `STORAGE_PROVIDER` — this one function is the entire J7 migration switch.
- `POST /api/v1/admin/artists`, `/albums`, `/songs` (multipart: audio +
  optional artwork/lyrics + metadata), `PATCH/DELETE /api/v1/admin/songs/:id`
  — all behind `authGuard` + `roleGuard('ADMIN')`, **plus** a live DB
  re-check (`assertStillAdmin`) so a token from an admin whose role was just
  revoked stops working immediately rather than at next token expiry.
- Song upload reads **real audio metadata** via `music-metadata` — duration,
  bitrate, sample rate all come from actually parsing the uploaded file, not
  from a client-supplied or assumed value. An invalid/non-audio upload is
  rejected with `INVALID_AUDIO_FILE`.
- `GET /api/v1/songs` (public library browsing, still behind login since
  AURA is private, not a public API) uses real cursor pagination on
  `(createdAt, id)` — verified in tests to not skip or repeat rows across
  pages. `GET /api/v1/songs/:id`, `/artists`, `/albums` round out browsing.
- Streaming (`/songs/:id/stream`) and downloads (`/songs/:id/download`)
  are deliberately **not** built yet — those are Phase 9 and 10.

## Project layout

```
src/
  app.ts        the Express app itself (testable — no listen() call here)
  index.ts      boots app.ts and calls listen() — this is what `npm run dev` runs
  api/
    health.ts   unversioned health check
    v1/
      router.ts        the /api/v1 aggregator every route mounts onto
      auth/router.ts    register/login/google/refresh/logout
      users/router.ts   GET/PATCH/DELETE /me, behind authGuard
      songs/router.ts   public song list (cursor-paginated) + single fetch
      artists/router.ts public artist list + single fetch
      albums/router.ts  public album list + single fetch
      admin/router.ts   artist/album/song create, song edit/delete
  services/
    googleAuth.ts  verifies a Google ID token server-side
  storage/
    StorageProvider.ts     the interface everything else depends on
    LocalStorageProvider.ts  filesystem-backed, fully tested
    AwsStorageProvider.ts    S3-backed, unverified against a live bucket
    index.ts                 getStorageProvider() — the AWS/local switch
  db/
    schema.ts   Drizzle table definitions — the source of truth for the DB shape
    client.ts   the shared Postgres connection pool + Drizzle instance
    migrate.ts  applies pending migrations (npm run db:migrate)
  middleware/   requestLogger, authGuard/roleGuard, upload (multer), error handler, rate limiting
  config/       env.ts — the ONLY place that reads process.env
  utils/        asyncHandler, respond (response envelope), password, tokens, logger
drizzle/        generated SQL migrations (don't hand-edit; regenerate via db:generate)
tests/
  setup.ts         minimal env vars so tests don't need a real .env
  helpers/wav.ts    builds a real, valid WAV buffer for upload tests
  health.test.ts    exercises the real app via supertest
  schema.test.ts    exercises the real schema against a real Postgres instance
  auth.test.ts      full auth flow — register, login, refresh rotation, logout
  storage.test.ts   LocalStorageProvider against a real temp directory
  library.test.ts   full upload → browse → paginate → edit → delete flow
```

## Design rules this codebase enforces

- No route handler or service talks to S3, the filesystem, or Postgres
  directly. Everything goes through `StorageProvider` (storage) and the DB
  layer (Phase 3) — this is what lets `STORAGE_PROVIDER=aws` become
  `STORAGE_PROVIDER=local` later without touching route code.
- `app.ts` is imported directly in tests (via `supertest`) instead of
  spinning up a real server — keeps the test suite fast and avoids port
  conflicts.
- Every route handler from Phase 4 onward wraps its async logic in
  `asyncHandler()` (`src/utils/asyncHandler.ts`) instead of a manual
  try/catch, and responds via `sendOk`/`sendCreated` (`src/utils/respond.ts`)
  for a consistent JSON shape the Android client can rely on everywhere.
- Every request gets a unique `X-Request-Id` (see `middleware/requestLogger.ts`),
  logged alongside method/path/status/duration — useful for tracing a
  specific request through logs once this is running unattended.

## Running tests

```bash
npm test
```

No database or `.env` needed — `tests/setup.ts` provides just enough config
for the app to boot in-process.

## Status

- Phase 1 (project setup): app boots, health check responds, config is
  validated at startup, error handling and the storage contract are in place.
- Phase 2 (backend foundation): versioned routing (`/api/v1`), request
  logging with request IDs, a response-envelope convention, an
  `asyncHandler` for every future route, CORS driven by config, and a real
  test suite exercising the app directly.
- Phase 3 (database): full Postgres schema via Drizzle (users, artists,
  albums, songs, playlists, likes, history, refresh tokens), a generated and
  applied migration, and integration tests that insert/query real rows and
  verify cascade/restrict rules and per-user data isolation.
- Phase 4 (authentication): register/login/Google-signin/refresh/logout,
  argon2 password hashing, JWT access tokens + rotated opaque refresh
  tokens, `authGuard`/`roleGuard` middleware, and `/users/me`. 19 passing
  tests covering the full flow including refresh-token-reuse detection.
- Phase 5 (music upload/library): real `LocalStorageProvider` (tested) and
  `AwsStorageProvider` (written, unverified without live AWS credentials),
  admin upload/edit/delete for songs (with real audio-metadata extraction
  via `music-metadata`) and artists/albums, and public cursor-paginated
  browsing. 41 passing tests total, including a full upload → list →
  paginate → edit → delete round trip against a real (if silent) WAV file.

Phase 6 (Android UI foundation) is next — this is where the Android side of
the roadmap catches back up with the backend.

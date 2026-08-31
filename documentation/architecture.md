# AURA — Architecture & Design Document (v1)

This is the pre-implementation design pass. No production code yet — this establishes the contracts everything else will be built against. Once you approve/adjust this, we start **Phase 1**.

---

## A. System Architecture Diagram

```
                         ┌─────────────────────────┐
                         │      ANDROID APP         │
                         │  (Kotlin, Compose,       │
                         │   Media3, Room, Hilt)    │
                         └────────────┬─────────────┘
                                      │ HTTPS (JSON REST)
                                      │  AURA_API_BASE_URL (single config point)
                                      ▼
                         ┌─────────────────────────┐
                         │     AURA SERVER API      │
                         │  (stateless app layer)   │
                         │  auth / songs / playlists│
                         │  streaming / downloads   │
                         │  admin / search / history│
                         └───────┬─────────┬────────┘
                                 │         │
                    ┌────────────┘         └────────────┐
                    ▼                                     ▼
        ┌───────────────────────┐             ┌───────────────────────┐
        │   StorageProvider      │             │   Relational Database  │
        │   (interface)          │             │  (users, songs, likes, │
        │                        │             │   playlists, history…) │
        │  AwsStorageProvider    │             └───────────────────────┘
        │  LocalStorageProvider  │
        └──────────┬─────────────┘
                    │
         ┌──────────┴───────────┐
         ▼                      ▼
   AWS (S3 + RDS/Postgres)   Samsung J7 Prime
   — Phase-1 target          (local filesystem +
                               SQLite/Postgres)
                               — Phase-2 target, SAME API
```

The Android app talks only to `AURA_API_BASE_URL`. It never knows whether the response came from AWS or a phone in your room — that's the whole point of the `StorageProvider` abstraction on the backend.

---

## B. Technology Stack

**Android**
- Kotlin, Jetpack Compose + Material 3
- Media3/ExoPlayer for playback (streaming + local file playback through one player)
- Room (local cache: songs metadata, downloads, likes, history, queue, playback state)
- DataStore (lightweight settings: shuffle mode, theme, server URL override)
- Hilt (DI), Coroutines + Flow/StateFlow
- Navigation Compose, WorkManager (downloads)
- Coil (image loading/caching for artwork)

**Backend**
- Node.js + TypeScript with Express (or Fastify) — chosen for fast iteration, huge ecosystem, and because it runs fine on both an AWS micro instance *and* eventually on a J7 Prime via Termux/a lightweight runtime. (Alternative: Kotlin/Ktor, which would let you share models with Android — worth considering if you want stronger type-sharing; flagging this as a real decision point, not defaulting silently.)
- PostgreSQL as the metadata DB (works identically on RDS and later as a local Postgres/SQLite on J7)
- Prisma or Drizzle ORM — keeps schema portable across environments
- JWT for access tokens + refresh tokens in httpOnly rotation
- bcrypt/argon2 for password hashing
- S3 for audio/artwork/lyrics storage (Phase 1), swapped for filesystem storage on J7 (Phase 2) behind a `StorageProvider` interface

**Why not Firebase/Supabase-only?** They'd fight the "must run on a Samsung J7 Prime someday" requirement — you'd be locked to a vendor's runtime. Plain Postgres + Node is portable to almost anything with a CPU.

---

## C. AWS Architecture (cost-conscious)

| Service | Purpose | Why this one | Cost note |
|---|---|---|---|
| **EC2 (t3.micro / t4g.micro)** | Runs the Node API | Free-tier eligible, full control, easy to later mimic on J7 (same Node process) | Free tier: 750 hrs/mo for 12 months |
| **S3** | Audio, artwork, lyrics storage | Cheap, durable, presigned URLs for secure streaming/download without exposing credentials | Pennies/month at 500 songs (~a few GB) |
| **RDS Postgres (db.t3.micro) OR self-hosted Postgres on the same EC2 box** | Metadata DB | RDS is managed but costs more; running Postgres directly on the EC2 box is **free** and is what I'd actually recommend at this scale (500 songs, handful of users) | Recommend: Postgres on EC2, not RDS — avoids a second bill entirely |
| **CloudFront (optional, later)** | CDN in front of S3 for streaming | Only needed if you get remote users with bad latency to the S3 region | Skip initially |
| **Route 53 (optional)** | Custom domain | Nice-to-have, not required — you can hit the EC2 public IP or use a free dynamic DNS | Skip initially |

**Recommendation:** one t3.micro/t4g.micro running both Node API and Postgres, S3 for files, no RDS, no CloudFront, no load balancer. This is a personal server for ~5 users and 500 songs — anything more is money spent on headroom you don't need yet. I'll flag it clearly if usage ever justifies scaling up.

---

## D. Android Architecture

Clean Architecture, three layers, feature-modularized:

```
app/            → DI graph wiring, navigation host, application class
core/
  network/      → Retrofit/OkHttp client, AURA_API_BASE_URL config, interceptors (auth, refresh)
  database/     → Room DB, DAOs
  designsystem/ → Compose theme, tokens, shared components
  common/       → Result wrappers, dispatchers, utils
domain/         → Use cases, repository interfaces, domain models (no Android/Room/Retrofit types leak in)
data/           → Repository implementations, mappers (network DTO ↔ domain ↔ Room entity)
player/         → Media3 session, playback service, queue manager, shuffle engine
downloads/      → WorkManager download workers, download state store
feature/
  home/
  search/
  library/
  playlist/
  playerscreen/
  downloadsscreen/
  auth/
  profile/
  admin/         (only built into admin-capable builds/roles)
```

Each `feature/*` module depends only on `domain` + `core`, never on another feature module directly — keeps things testable and lets us build Phase 6 (UI) in parallel with later phases without circular deps.

---

## E. Database Schema (core tables)

```
users
  id (uuid, pk)
  email (unique)
  password_hash (nullable if google-only)
  google_id (nullable, unique)
  display_name
  role (enum: USER, ADMIN)
  created_at, updated_at

songs
  id (uuid, pk)
  title
  artist_id (fk -> artists)
  album_id (fk -> albums, nullable)
  genre
  language
  duration_ms
  file_key          -- storage-provider key, not a raw path
  artwork_key
  lyrics_key (nullable)
  lyrics_format (enum: PLAIN, LRC, nullable)
  file_format, file_size_bytes, bitrate, sample_rate
  release_year, track_number, disc_number
  created_at, updated_at

artists (id, name, image_key, created_at)
albums  (id, title, artist_id, artwork_key, release_year, created_at)

playlists
  id, owner_user_id (fk -> users), title, description, is_public (bool), created_at, updated_at
playlist_songs (playlist_id, song_id, position)

likes (user_id, song_id, created_at)  -- composite pk, per-user only
history (id, user_id, song_id, played_at, completion_pct, was_skipped)
downloads_meta (server-side just tracks entitlement, actual file lives on-device;
                 tracked here only for "download all liked songs" style bulk ops)
refresh_tokens (id, user_id, token_hash, expires_at, revoked_at)
```

`file_key` / `artwork_key` / `lyrics_key` are opaque strings resolved by whichever `StorageProvider` is active — this is the field that makes the J7 migration a config change, not a schema change.

---

## F. API Design

RESTful, JSON, versioned under `/api/v1`. Key shapes (abbreviated — full OpenAPI spec comes in Phase 2):

```
POST   /api/v1/auth/register
POST   /api/v1/auth/login
POST   /api/v1/auth/google
POST   /api/v1/auth/refresh
POST   /api/v1/auth/logout
POST   /api/v1/auth/password-reset

GET    /api/v1/users/me
PATCH  /api/v1/users/me
DELETE /api/v1/users/me

GET    /api/v1/songs?cursor=&limit=&genre=&language=
GET    /api/v1/songs/{id}
GET    /api/v1/songs/{id}/stream      -> 302 to presigned S3 URL (or local stream on J7), supports Range
GET    /api/v1/songs/{id}/download    -> presigned URL scoped + time-limited, distinct from stream URL

GET    /api/v1/artists /{id}
GET    /api/v1/albums  /{id}
GET    /api/v1/playlists, POST, GET/{id}, PATCH/{id}, DELETE/{id}

POST   /api/v1/songs/{id}/like
DELETE /api/v1/songs/{id}/like
GET    /api/v1/users/me/likes

POST   /api/v1/history
GET    /api/v1/history?cursor=

GET    /api/v1/search?q=

POST   /api/v1/admin/songs           (multipart: audio+artwork+lyrics+metadata)
PATCH  /api/v1/admin/songs/{id}
DELETE /api/v1/admin/songs/{id}
POST   /api/v1/admin/reindex
```

Pagination via cursor (not offset) so the library scales past 500 songs without slow `OFFSET` queries later.

---

## G. Authentication Design

- Access token: short-lived JWT (15 min), sent as `Authorization: Bearer`.
- Refresh token: long-lived, opaque, stored **hashed** in `refresh_tokens` table, rotated on every use (old one revoked) — this catches token theft/replay.
- Google Sign-In: Android gets an ID token from Google, sends it to `/auth/google`, backend verifies it against Google's public keys server-side (never trust a client-asserted email).
- Password reset: time-limited signed token emailed or shown via a backend-controlled flow (for a personal server, a simple emailed link is enough — no need for a full transactional email service at this scale; can use a free-tier SMTP relay).
- Role (`USER`/`ADMIN`) lives in the JWT claims but is **re-checked server-side on every admin route** — never trust the client's cached role.

---

## H. Streaming Architecture

- `/songs/{id}/stream` does **not** proxy bytes through the Node app for large files where avoidable — it issues a short-lived presigned S3 URL (Range-request capable) and 302-redirects. ExoPlayer follows the redirect and streams directly from S3, which is both cheaper (no bandwidth through your EC2 box) and faster.
- On the future J7, there's no S3 to redirect to — so the `StorageProvider` interface has two methods: `getStreamUrl(fileKey)` (AWS: presigned S3 URL) and `getStreamHandle(fileKey)` (local: the API serves the file directly with Range support via Express's static/range handling). The controller picks based on which provider is active — Android's contract (`GET /stream` → playable URL) never changes.
- ExoPlayer is configured with a `HttpDataSource` that respects `Range` headers automatically for seeking.

---

## I. Download / Offline Architecture

```
User taps Download
        │
        ▼
WorkManager DownloadWorker enqueued (network-constrained, one at a time or small pool)
        │
        ▼
GET /songs/{id}/download → presigned/direct URL
        │
        ▼
Stream to local file in app-scoped storage (Downloads/aura/{songId}.ext)
        │
        ▼
Verify size/checksum → mark DOWNLOADED in Room (downloads table: song_id, local_path, status, bytes, downloaded_at)
```

Playback resolution order (implemented once, used everywhere):
```
1. Room says DOWNLOADED and file exists on disk  → play local file
2. Else, network available                        → stream from server
3. Else                                            → show "Unavailable offline" state, no retry loop
```
"Remove download" only deletes the local file + Room row — never touches the server. This is enforced by there being no client-callable endpoint that deletes server songs except `/admin/songs/{id}`.

---

## J. Smart Shuffle Architecture

Two selectable engines behind a `ShuffleStrategy` interface:

**NormalShuffle** — Fisher-Yates shuffle of the queue, with a constraint pass that rejects/reshuffles if the same artist appears within a sliding window (e.g. no repeat artist within 3 tracks) unless the queue *is* a single-artist context.

**SmartShuffle** — weighted scoring, not randomness dressed up:
```
score(song) =
    + W_liked            if liked
    + W_playcount * normalized(play_count)
    + W_recencyDecay(last_played_at)      -- older = slightly favored, very recent = penalized
    - W_skipRate * normalized(skip_count)
    - W_artistRepeat      if same artist as last N played
    - W_albumRepeat       if same album as last N played
    + small random jitter (prevents identical ordering every session)
```
Selection is then weighted-random sampling (not pure top-N) from the scored pool, so it's *biased* toward what you'd want to hear but never fully deterministic. Both strategies implement the same interface so the player doesn't care which is active, and weights (`W_*`) live in one config object so they're tunable without touching selection logic.

---

## K. Security Architecture

- HTTPS only (Let's Encrypt on the EC2 box; self-signed + pinned cert acceptable for the J7-on-LAN phase since that's not public internet).
- Passwords: argon2id hashing.
- JWT access + rotated hashed refresh tokens (see G).
- Every admin route: middleware checks `role === ADMIN` server-side, independent of what the token *display* claims — role is re-fetched from DB on sensitive admin writes to prevent stale-token privilege issues.
- Presigned URLs for stream/download are short-lived and scoped to one song — can't be shared to bypass auth long-term.
- Input validation (zod/yup schemas) on every route.
- Rate limiting on `/auth/*` to blunt credential stuffing.
- No AWS keys or secrets ship in the APK — Android only ever holds the AURA API base URL and its own JWTs.
- Structured error responses to clients (no stack traces, no internal paths).

---

## L. Samsung J7 Prime Migration Architecture

The only things that change when moving from AWS → J7:

| Concern | AWS (Phase 1) | J7 Prime (Phase 2) |
|---|---|---|
| Compute | EC2 Node process | Same Node process, running under Termux (or a minimal Linux chroot) on the J7 |
| DB | Postgres on EC2 | SQLite or Postgres on the J7 (schema unchanged) |
| File storage | S3 (`AwsStorageProvider`) | Phone filesystem (`LocalStorageProvider`) |
| Stream URL | Presigned S3 URL, 302 redirect | Direct Range-capable file serve from Express |
| Network reach | Public internet / your domain | LAN (Wi-Fi), or Tailscale/VPN if you want it reachable outside your home |

Because the API contract (Section F) and DB schema (Section E) never reference AWS-specific concepts directly — only opaque `file_key`s and a `StorageProvider` interface — this migration is a **deployment change**, not a rewrite. This is the requirement I'm treating as non-negotiable throughout every phase.

---

## M. Development Roadmap

Phases 1–20 as you outlined, with one adjustment: I'll fold "Security hardening" checks into each phase as we build (auth checks land when auth lands, not bolted on in Phase 17) rather than doing it all at the end — safer, and Phase 17 becomes a final audit pass instead of first-time implementation. Otherwise following your phase order:

1. Project setup → 2. Backend foundation → 3. Database → 4. Auth → 5. Music upload/library → 6. Android UI foundation → 7. API integration → 8. Playback → 9. Streaming → 10. Downloads → 11. Offline playback → 12. Playlists/likes/history → 13. Smart Shuffle → 14. Search → 15. Lyrics/artwork → 16. Admin system → 17. Security audit pass → 18. Testing → 19. AWS deployment → 20. J7 migration prep.

---

## N. AWS Cost-Conscious Plan

- 1× EC2 t3.micro/t4g.micro (free tier 12mo, then ~$6–8/mo) running Node + Postgres together
- S3 for ~2–5GB of audio/artwork (well under $1/mo)
- No RDS, no CloudFront, no load balancer, no NAT gateway (these are the line items that quietly rack up $20–50/mo on personal projects)
- CloudWatch billing alarm set at a low threshold (e.g. $5) as a tripwire against runaway usage
- Total realistic cost after free tier expires: **single-digit dollars/month**

---

## O. Recommended Project Folder Structure

```
aura/
├── android/
│   ├── app/
│   ├── core/{network,database,designsystem,common}/
│   ├── domain/
│   ├── data/
│   ├── player/
│   ├── downloads/
│   └── feature/{home,search,library,playlist,playerscreen,downloadsscreen,auth,profile,admin}/
│
├── server/
│   ├── src/
│   │   ├── api/{auth,users,songs,artists,albums,playlists,likes,history,search,admin}/
│   │   ├── storage/{StorageProvider.ts, AwsStorageProvider.ts, LocalStorageProvider.ts}
│   │   ├── db/ (schema + migrations)
│   │   ├── middleware/ (auth, roleGuard, errorHandler, rateLimit)
│   │   └── config/ (single source for env-driven config, incl. active StorageProvider)
│   └── tests/
│
└── documentation/
    ├── api-spec.md
    ├── db-schema.md
    └── migration-guide.md
```

---

**Open decision I'd like your call on before Phase 1:** Node/TS vs Kotlin/Ktor for the backend (Section B). Node gets us moving faster and runs trivially on a J7 via Termux; Ktor would let you share Kotlin data classes between Android and server. Both satisfy every architectural requirement above — this is a preference call, not a correctness one. Let me know, or say "your call" and I'll proceed with Node/TS.

# AURA

A private, multi-user music streaming platform — own server, own library.

- `android/` — the Kotlin/Compose client
- `server/`  — the Node/TypeScript API (runs on AWS now, a Samsung J7 Prime later)
- `documentation/` — architecture, API spec, DB schema, migration guide

Start here: `documentation/architecture.md` for the full system design, then
`server/README.md` and `android/README.md` for how each half is set up.

## Roadmap Status (20 Phases)
- [x] Phase 1 — Project Setup & Multi-Module Architecture
- [x] Phase 2 — Backend Foundation (Express & TypeScript)
- [x] Phase 3 — Database (Drizzle ORM & Postgres Schema)
- [x] Phase 4 — Authentication (JWT Access/Refresh Flow)
- [x] Phase 5 — Music Upload & Catalog Management
- [x] Phase 6 — Android UI Foundation (Jetpack Compose & Design System)
- [x] Phase 7 — API Integration & Retrofit Client
- [x] Phase 8 — Music Playback (Media3 & ExoPlayer Engine)
- [x] Phase 9 — Streaming API & PlayerViewModel Integration
- [x] Phase 10 — Downloads Subsystem (WorkManager & Room Cache)
- [x] Phase 11 — Offline Playback Support
- [x] Phase 12 — Playlists, Likes & Play History
- [x] Phase 13 — Admin Panel & System Stats (`/admin/stats` & Upload Form)
- [x] Phase 14 — Global Search & Filtering (`/search` & SearchScreen)
- [ ] Phase 15 — Lyrics & Synchronized Text Display Subsystem
- [ ] Phase 16 — Smart Shuffle Recommendation Engine
- [ ] Phase 17 — Comprehensive Security Audit & Hardening Pass
- [ ] Phase 18 — Automated Unit & Integration Testing Suite
- [ ] Phase 19 — Production Docker & AWS Cloud Deployment Setup
- [ ] Phase 20 — Samsung J7 Low-Resource Migration & Optimization

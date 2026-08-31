# AURA Android

Clean-architecture, multi-module Android app (Kotlin + Jetpack Compose).
Talks to the AURA server (see ../server) through a single configured base
URL — see `core/network/NetworkModule.kt` and `app/build.gradle.kts`
(`AURA_API_BASE_URL`).

## Module map
- `app` — navigation host, DI root
- `core/network`, `core/database`, `core/designsystem`, `core/common` — shared infra
- `domain` — pure Kotlin models + repository interfaces (no Android/network/DB types)
- `data` — repository implementations, mapping network DTOs and Room entities to domain models
- `player` — Media3 playback service, queue, shuffle engine
- `downloads` — WorkManager-based download engine
- `feature/*` — one module per screen area, depends only on `domain` + `core`

## Status
Phase 1 (project setup): module graph, Gradle config, and empty/placeholder
screens are in place and structured per the roadmap. Open this folder in
Android Studio (Koala+) to sync — it needs the Android SDK, which isn't
available in the sandbox this was generated in, so a full Gradle build
hasn't been run yet; the Node server side of Phase 1 *was* verified booting
(see ../server/README.md).

<div align="center">

# 🤝 Qoshul.az

**A social platform for Azerbaijan: profiles, chat, people nearby, a map, events and an AI assistant.**

"Qoshul" means "join" in Azerbaijani. The app interface is in Azerbaijani.

Kotlin · Jetpack Compose · Supabase (self-hosted) · Rust

</div>

---

## What Qoshul is

Qoshul.az is a native Android application with its own server:

- The **app** is written in Kotlin with Jetpack Compose.
- The **data and the business rules** live in a self-hosted Supabase: a PostgreSQL
  database with row-level security and server-side functions.
- A small **Rust service** (called "M4" in the code) answers assistant requests,
  runs scheduled jobs and provides an admin API.
- A **Rust core** inside the app computes experience levels, streaks, distances,
  discounts and QR codes.

This README describes the repository as it is today. The current engineering state, the
list of known defects and the open questions are in
[`docs/AGENT_STATE.md`](docs/AGENT_STATE.md).

## Features

| Area | What the app offers |
|---|---|
| Profiles | Personality quiz, interests, photos, username, privacy setting for the map |
| Meeting people | People nearby, like or skip, mutual match opens a chat, history of skipped people |
| Chat | Direct, group and event conversations, message history, unread counters |
| Map | Map of nearby people and venues (MapLibre with OpenFreeMap; Google Maps optional) |
| Events | Create, join, waitlist, check-in; event chat |
| Groups | Create, search, join, leave; group chat |
| Venues | Venue pages, time slots, reviews, a separate experience balance per venue |
| Coupons and reservations | Coupons, reservations confirmed by a scanned QR code, no-show handling |
| Experience | Experience levels, daily streaks, an XP card with a renewable code, tasks |
| Tours | Tour companies, tour stages, joining and leaving a tour |
| Referrals | Referral links and claimable codes |
| Safety | Reporting, blocking and unblocking, restricted accounts, account deletion |
| Assistant | An AI assistant that suggests events, with a server-side fallback reply |
| Administration | Application to become a moderator or administrator, admin panel |

Signing in works with an e-mail address and password, with an e-mail one-time code, with
password reset, and with Google.

## Technology

| Part | Technology | Where |
|---|---|---|
| App | Kotlin 2.4.21, Jetpack Compose (BOM 2026.09.00), Material 3, Android Gradle Plugin 9.5.0, Gradle 9.8.2 | `android-app/app` |
| Shared domain code | Kotlin Multiplatform library (Android and iOS targets) | `android-app/shared` |
| App requirements | Android 7.0 or newer (`minSdk 24`), `targetSdk 36`, `compileSdk 37` | `android-app/app/build.gradle.kts` |
| Server client | supabase-kt 3.9.0 (Auth, PostgREST), Ktor 3.6.1 | `android-app/gradle/libs.versions.toml` |
| Maps | MapLibre Compose 0.20.0 by default; Google Maps (maps-compose 9.0.1) when configured | `android-app/app` |
| Database | Self-hosted Supabase: PostgreSQL 17.6, PostGIS 3.3.7, GoTrue, PostgREST, Storage | `supabase/`, `infra/selfhost/` |
| Service | Rust, axum 0.8.9 (`qoshul-service` 0.20.0) | `service/` |
| Core | Rust (`qoshul-core` 0.18.0) with a JNI bridge | `rust-core/` |
| CI | GitHub Actions: formatting, lint, tests, release APK | `.github/workflows/native.yml` |

## Repository layout

```
Qoshul.az/
├── android-app/          Android app (:app) and shared Kotlin Multiplatform library (:shared)
│   └── app/src/main/     core/ (backend, data, engine, model, rust, theme, ui, ...)
│                         features/ (one package per screen)
├── supabase/             Database migrations (25 files), rollback file, optional test data, database guide
├── service/              Rust service: assistant proxy, scheduled jobs, admin API
├── rust-core/            Rust core (rules, QR, geometry), JNI bridge, font audit tool
├── infra/selfhost/       Docker Compose files for the server and its deployment guide
├── scripts/              Migration, reset and check scripts, SQL structure check
├── docs/                 Agent state, decisions log, product and design specifications
└── .github/workflows/    native.yml
```

## Building and testing

You need JDK 21, the Android SDK (platform 37, build-tools 36.0.0), Rust stable and, for
the Rust library inside the APK, the Android NDK.

```bash
git clone https://github.com/Amin099015/Qoshul-app.git
cd Qoshul.az

# Rust core
cd rust-core
cargo fmt --all -- --check
cargo clippy --all-targets -- -D warnings
cargo test --release
cargo build --release -p qoshul-jni

# Service
cd ../service
cargo fmt --all -- --check
cargo clippy --all-targets -- -D warnings
cargo test

# Android app
cd ../android-app
./gradlew testDebugUnitTest :shared:testAndroid
./gradlew lintDebug
./gradlew assembleDebug
./gradlew assembleRelease

# Database file structure
cd ..
python3 scripts/lint_sql.py
```

The unit tests need no keys. A build without server settings starts and shows its
screens, but it has no server connection: signing in and every exchange of data with the
server are unavailable until the settings are provided.

### Optional build settings

Settings come from `android-app/local.properties` (not committed) or from environment
variables of the same name:

| Setting | Purpose |
|---|---|
| `SUPABASE_URL`, `SUPABASE_ANON_KEY` | Server address and public anonymous key. The app never contains the `service_role` key |
| `GOOGLE_WEB_CLIENT_ID` | Fallback Google web client ID; the app normally fetches it from the service |
| `MAP_BACKEND` | `maplibre` (default) or `google` |
| `MAPS_API_KEY` | Google Maps key; needed only for `google` |
| `MAP_STYLE_URL` | Map style address |
| `PHOTO_UPLOAD_ENABLED` | Switches photo upload on or off |

### Release APK

CI builds a signed release APK on every push to `main` that changes the app, the
backend, the service or the workflow. Pushing a tag that starts with `v` publishes the
APK on the [Releases page](https://github.com/Amin099015/Qoshul-app/releases) with its
size and SHA-256 checksum. The tag must be an annotated tag; its message becomes the
release notes.

## Backend

### Supabase

The server runs on one machine with Docker Compose: PostgreSQL, Auth, PostgREST, the API
gateway, Storage and TLS. The deployment guide is
[`infra/selfhost/README.md`](infra/selfhost/README.md), the database guide is
[`supabase/README.md`](supabase/README.md).

- Every schema change is a new numbered file in `supabase/migrations/`.
- `scripts/migrate_selfhost.sh` applies the files that are not applied yet and records
  them in the table `_qoshul_migrations`. It stops at the first error.
- Row-level security is enabled on every table. The app sends its changes by calling
  server functions, which enforce the rules. The app's database roles can read
  tables and call functions; they cannot write tables directly, call internal
  functions, or read private columns of a profile such as the precise position.
- Optional test data (100 demo users) is applied only with
  `scripts/migrate_selfhost.sh --with-testdata`.

### Service

The service is reachable through the same gateway under `/m4/`.

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/health` | Version and which parts are configured | public |
| GET | `/config` | Google web client ID for sign-in | public |
| POST | `/ai/chat` | Assistant reply from Gemini | user access token |
| POST | `/jobs/reminders/run` | Send event and reservation reminders | admin token |
| POST | `/jobs/moderation/run` | Close old reports, expire coupons, handle old reviews | admin token |
| POST | `/jobs/deletion/run` | Purge accounts scheduled for deletion | admin token |
| GET | `/admin/reports` | List reports | admin token |
| POST | `/admin/reports/{id}` | Resolve or dismiss a report | admin token |
| POST | `/admin/profiles/{id}` | Restrict or unrestrict a profile | admin token |
| POST | `/admin/reviews/{id}` | Approve or reject a review | admin token |
| GET | `/admin/actions` | Admin action log | admin token |

The jobs also run on their own, every `JOBS_INTERVAL_SECS` seconds. The service reads its
settings from environment variables; the names and defaults are listed in
[`service/.env.example`](service/.env.example). With placeholder values it starts and
answers `/health`, and the parts that need real values report an error.

"Public" in the table means that no user token is needed. Every request to the gateway
still carries the public anonymous key in the header `apikey`.

## Security rules

- Secrets (database password, JWT secret, `service_role` key, admin token, signing
  keystore, API keys) exist only in ignored `.env` files, in CI secrets or in the server
  environment. They are never committed.
- The app contains only the server address and the public anonymous key. The
  `service_role` key is used by the service alone.
- `.env.example` files list variable names, never values.

## Documentation

- [`docs/AGENT_STATE.md`](docs/AGENT_STATE.md): verified facts, architecture, environment
  steps, defect list, decisions and open questions
- [`docs/decisions.md`](docs/decisions.md): technical decisions with their reasons
- [`docs/product-spec.md`](docs/product-spec.md): product specification
- [`docs/design-spec.md`](docs/design-spec.md): design language and motion
- [`infra/selfhost/README.md`](infra/selfhost/README.md): server deployment
- [`supabase/README.md`](supabase/README.md): database

## License

Private startup project, built step by step.

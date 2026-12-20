# TechDaily

**Practice a little. Learn a little. Every day.**

TechDaily is a daily programming-practice and technology-learning native Android application for anyone interested in programming, software engineering, and technology.

It helps users keep their coding skills sharp, understand useful technical concepts, and build a consistent learning habit through short daily activities.

## Product Overview

TechDaily focuses on four daily activities:

- **Daily Coding Challenge** — one approachable programming problem that users solve manually.
- **Daily Tech Insight** — one concise lesson about software engineering, programming, AI, computer science, or other technology topics.
- **Daily Knowledge Quiz** — a short quiz based on the daily insight, with explanations after submission.
- **Learning Progress** — personal activity history, completed challenges, quiz results, bookmarks, and streaks.

TechDaily is not a course platform, coding competition, or certification application. It does not aim to replace independent thinking with AI-generated answers.

## Core Product Principles

- Short, manageable daily activities.
- Practical programming exercises instead of competitive coding puzzles.
- Clear explanations and real-world examples.
- Mixed technology topics to encourage discovery.
- AI-assisted content with validation and review.
- Personal progress without leaderboards or competitive pressure.

## Technology Stack

| Area | Technology |
|---|---|
| Mobile application | Native Android (Java) |
| Mobile tooling | Android Studio, Gradle, Android SDK, Android Emulator |
| Mobile language | Java |
| UI | XML layouts with ViewBinding, Material Components |
| Navigation | Jetpack Navigation component |
| Mobile architecture | MVVM (ViewModel + LiveData) |
| Networking | Retrofit + OkHttp + Gson |
| Secure token storage | EncryptedSharedPreferences (Android Keystore-backed) |
| Backend runtime | Node.js |
| Backend framework | Express.js |
| Backend language | TypeScript |
| ORM | Prisma |
| Local development database | MySQL |
| Production database | Neon PostgreSQL |
| Runtime validation | Zod |
| AI integration | OpenRouter behind a provider adapter |
| API style | REST |
| Testing | Jest or Vitest + Supertest (backend); JUnit, Mockito, Espresso (Android) |
| Version control | Git and GitHub |

## Repository Structure

```text
techdaily/
├── apps/
│   ├── android/                # Native Android (Java) application
│   └── api/                    # Express.js + TypeScript backend
├── docs/
│   ├── Architecture.md
│   ├── AGENTS.md
│   └── Skills.md
├── AGENTS.md
├── README.md
└── .gitignore
```

The exact structure may evolve during Phase 1. See `Architecture.md` for the detailed proposed structure and separation-of-concerns rules.

## Development Roadmap

Development is divided into ten phases:

1. **Project Foundation and Architecture** ✅ Complete — initialize Android app, backend, local MySQL, Prisma, configuration, and tooling.
2. **Authentication and User Preferences** ✅ Complete — registration, login, profile, and preferences.
3. **Daily Coding Challenges** ✅ Complete — challenge delivery, manual solution editor, saving, hints, and reference solutions.
4. **Daily Tech Insights** ✅ Complete — insight delivery, categories, history, bookmarks, Hacker News feed, and dynamic AI-generated daily insights.
5. **Daily Knowledge Quizzes** ✅ Complete — AI-generated quizzes, answer submission, scoring, and explanations.
6. **Learning Progress and Activity History** ✅ Complete — activity records, timezone-aware streaks, summaries, and progress screens.
7. **AI Content Generation** ✅ Complete — structured prompts, validation, duplicate checks, audited generation runs, bounded retries, and fallback content.
8. **Scheduling and Publishing** ✅ Complete — scheduled content worker and idempotent publishing. (Local daily reminders were part of this phase and were later removed.)
9. **Admin Content Management** ❌ Removed — TechDaily has no admin access.
10. **Quality Assurance and Deployment** 🚧 In progress — deployment configuration is prepared (PostgreSQL migration workflow, production API configuration, Dockerfile, Android release signing); Neon setup, backend deployment, and Google Play distribution are pending. See `Deployment.md`.

Read `Architecture.md` for detailed tasks and exit criteria for every phase. Complete and validate one phase before moving to the next.

## Prerequisites

Install the following before development:

- Node.js LTS.
- npm (or the package manager selected for the repository).
- Git.
- JDK 17 (the JDK bundled with Android Studio is sufficient).
- Android Studio with the Android SDK, an SDK platform, and an Android Emulator image (or a physical Android device with USB debugging enabled).
- MySQL Server for local development.
- A code editor such as Visual Studio Code.
- A Neon account for production database setup when deployment begins.

Verify the Android Gradle Plugin, Gradle, JDK, `compileSdk`, `targetSdk`, and `minSdk` versions selected during Phase 1 are mutually compatible.

## Local Development Setup

The commands below are the intended workflow. Exact package scripts will be added when the project is initialized in Phase 1.

### 1. Clone the repository

```bash
git clone <YOUR_REPOSITORY_URL>
cd techdaily
```

### 2. Configure local MySQL

Create a local database, for example:

```sql
CREATE DATABASE techdaily;
```

Create a dedicated development database user and grant it access to the TechDaily database. Avoid using the MySQL root account in the application.

### 3. Configure backend environment

Create `apps/api/.env` based on `apps/api/.env.example`.

Example:

```env
NODE_ENV=development
PORT=3000
DATABASE_URL="mysql://USER:PASSWORD@localhost:3306/techdaily"

JWT_ACCESS_SECRET=replace_with_a_long_random_secret
JWT_REFRESH_SECRET=replace_with_a_different_long_random_secret
ACCESS_TOKEN_TTL=15m
REFRESH_TOKEN_TTL=7d

AI_PROVIDER=openrouter
OPENROUTER_API_KEY=
OPENROUTER_BASE_URL=https://openrouter.ai/api/v1
OPENROUTER_MODEL=openrouter/auto
CONTENT_TIMEZONE=Asia/Manila
CONTENT_PUBLISH_TIME=06:00
```

Do not commit `.env` files. Use strong, unique secrets.

### 4. Configure Prisma

After the backend dependencies and Prisma schema have been initialized:

```bash
cd apps/api
npx prisma generate
```

Apply the local MySQL migration using the migration workflow documented in `Architecture.md` and the project scripts established in Phase 1.

Do not use MySQL-generated migration SQL against PostgreSQL. Production Neon migrations require a PostgreSQL-specific migration workflow.

### 5. Start the backend

Use the development script defined in `apps/api/package.json`, for example:

```bash
npm run dev
```

The API should expose a health endpoint, such as:

```text
GET http://localhost:3000/health
```

### 5b. Run the daily content worker

The worker prepares and publishes one day of content (challenge, insight, and the cached news snapshot) idempotently. It runs in `CONTENT_TIMEZONE` at `CONTENT_PUBLISH_TIME` when scheduled.

```bash
cd apps/api
npm run job:daily-content       # one-shot run (cron / platform scheduler)
npm run job:scheduler          # long-running scheduler without cron
```

Use `-- --date=YYYY-MM-DD` to publish a specific date deliberately.

### 6. Configure the Android application

Open `apps/android` in Android Studio and let Gradle sync.

Define the API base URL as a `BuildConfig` field per build type in `apps/android/app/build.gradle`, for example:

```groovy
android {
    buildFeatures { buildConfig = true }
    buildTypes {
        debug {
            buildConfigField "String", "API_BASE_URL", "\"http://10.0.2.2:3000/api/v1/\""
        }
        release {
            buildConfigField "String", "API_BASE_URL", "\"https://YOUR_PRODUCTION_API_HOST/api/v1/\""
        }
    }
}
```

Network addressing during development:

- **Android Emulator:** use `10.0.2.2`, which maps to the development computer's `localhost`. Plain `localhost` refers to the emulator itself.
- **Physical device:** use the development computer's LAN IP address (for example `http://192.168.x.x:3000/api/v1/`) and make sure both devices are on the same network. Alternatively run `adb reverse tcp:3000 tcp:3000` over USB or wireless debugging and build with `-PAPI_BASE_URL=http://localhost:3000/api/v1/`.
- Cleartext HTTP is blocked by default on modern Android. Allow it for the **debug** build only through a debug-scoped `network_security_config.xml`. Release builds must use HTTPS.

The debug API URL can be overridden without editing files:

```bash
adb reverse tcp:3000 tcp:3000
./gradlew installDebug -PAPI_BASE_URL=http://localhost:3000/api/v1/
```

### 7. Run the Android app

Select an emulator or connected device in Android Studio and press **Run**, or from `apps/android`:

```bash
./gradlew installDebug
```

Confirm the app can reach the backend health endpoint before building features.

## Database Environments

| Environment | Database |
|---|---|
| Local development | MySQL |
| Automated local/integration tests | MySQL test database, with PostgreSQL compatibility checks |
| Staging | Neon PostgreSQL or an equivalent PostgreSQL test environment |
| Production | Neon PostgreSQL |

Prisma migrations are database-provider-specific. Maintain separate provider migration histories/configurations or a deliberate schema deployment workflow. Test migrations against a staging Neon database before production.

Migration workflow (decided in Phase 2): MySQL migration history is maintained locally under `apps/api/prisma/migrations`. The PostgreSQL history is created separately when staging/Neon is configured, so MySQL-generated SQL is never applied to PostgreSQL.

Backend integration tests use a dedicated MySQL database:

```bash
# create the test database once, then apply migrations to it
cd apps/api
DATABASE_URL="mysql://USER:PASSWORD@localhost:3306/techdaily_test" npx prisma migrate deploy
npm test
```

Tests that need a database are skipped when `TEST_DATABASE_URL` is not set.

Never commit database connection strings or production credentials.

## Environment Variables

### Backend

| Variable | Purpose |
|---|---|
| `NODE_ENV` | Runtime environment |
| `PORT` | API port |
| `DATABASE_URL` | Current environment's database connection |
| `DIRECT_URL` | Neon direct (non-pooled) connection used only by Prisma migrations |
| `TEST_DATABASE_URL` | Dedicated MySQL database used by backend integration tests |
| `JWT_ACCESS_SECRET` | Access-token signing secret |
| `JWT_REFRESH_SECRET` | Refresh-token signing secret |
| `ACCESS_TOKEN_TTL` | Access-token lifetime |
| `REFRESH_TOKEN_TTL` | Refresh-token lifetime |
| `AI_PROVIDER` | Selected AI adapter (`openrouter` is integrated; `gemini` is reserved) |
| `OPENROUTER_API_KEY` | Server-side OpenRouter key used to generate daily content (insights, challenges, quizzes) |
| `OPENROUTER_BASE_URL` | OpenRouter API base URL (defaults to `https://openrouter.ai/api/v1`) |
| `OPENROUTER_MODEL` | OpenRouter model id (defaults to `openrouter/auto`) |
| `GEMINI_API_KEY` | Reserved for a future Gemini adapter |
| `CONTENT_TIMEZONE` | Daily publishing timezone |
| `CONTENT_PUBLISH_TIME` | Daily publishing time |
| `CODE_EXECUTION_PROVIDER` | Sandbox adapter: `judge0` (default) or `piston` |
| `JUDGE0_API_URL` | Judge0 sandbox base URL (defaults to the public CE instance) |
| `JUDGE0_API_KEY` | Optional Judge0 auth token for a hosted/self-hosted instance |
| `PISTON_API_URL` | Piston sandbox base URL when `CODE_EXECUTION_PROVIDER=piston` |
| `PISTON_API_KEY` | Optional Piston auth token |
| `CODE_EXECUTION_RUN_TIMEOUT_MS` | Per-run time limit enforced by the sandbox |
| `CODE_EXECUTION_COMPILE_TIMEOUT_MS` | Compile time limit enforced by the sandbox |
| `HACKER_NEWS_API` | Hacker News Firebase API base URL for the daily news feed |
| `ALGOLIA_HACKER_NEWS_API` | Algolia Hacker News search API base URL for the daily news feed |
| `CORS_ORIGINS` | Optional comma-separated browser origins (native Android does not use CORS) |
| `TRUST_PROXY` | Proxy hop count (`true` for one) so rate limiting sees real client IPs |

### Android

| Setting | Purpose |
|---|---|
| `API_BASE_URL` (`BuildConfig` field) | Backend API base URL per build type |

Only non-secret client configuration belongs in `BuildConfig` fields. Never put database credentials, JWT secrets, or AI provider keys in the Android app. Anything compiled into an APK can be extracted. Keep signing keystores and passwords out of source control (use `local.properties`, `~/.gradle/gradle.properties`, or CI secrets).

## Development Guidelines

Before implementing a feature:

1. Read `Architecture.md`.
2. Read `AGENTS.md`.
3. Read `Skills.md`.
4. Confirm the current development phase.
5. Inspect existing code and avoid overwriting unrelated work.
6. Implement one bounded feature at a time.
7. Add tests and update documentation.
8. Report the checks actually performed.

### Important rules

- Use TypeScript strict mode in the backend.
- Use Java with null-safety annotations (`@NonNull` / `@Nullable`) in the Android app.
- Keep UI (Activities/Fragments) separate from business logic (ViewModels/repositories).
- Keep Express controllers thin.
- Put business rules in services.
- Put Prisma queries in repositories.
- Validate request and AI-generated data at runtime.
- Enforce user ownership and admin authorization on the backend.
- Do not execute user-submitted code in the API process.
- Do not publish incomplete or unreviewed AI-generated content.
- Keep MySQL and PostgreSQL compatibility in mind.

## Product Scope: First Release

Included:
- Authentication and user preferences.
- Daily manual coding challenge.
- Saved coding attempts.
- Hints and reference solutions.
- Daily technology insight.
- Related daily quiz.
- Quiz feedback and explanations.
- Bookmarks and learning history.
- Progress and streak tracking.
- Sandboxed code execution for solutions (isolated external service).
- AI-assisted content generation and publishing workflow.

Not included initially:
- iOS or other cross-platform clients (the app is Android-only; the REST API stays platform-neutral so a client for another platform can be added later).
- Certificates.
- Long-form courses.
- Leaderboards.
- Coding competitions.
- Social networking.
- Paid learning marketplace.

## Documentation

| Document | Description |
|---|---|
| `Architecture.md` | System architecture, database design, API plan, security, and development phases |
| `Deployment.md` | Neon PostgreSQL, backend deployment, Android release, and operations runbook |
| `AGENTS.md` | Rules for AI coding agents and contributors |
| `Skills.md` | Project-specific technical knowledge and implementation guidelines |
| `README.md` | Product overview and setup instructions |

## Current Project Status

**Status:** Phases 1–8 complete (project foundation; authentication and user preferences; daily coding challenges; daily tech insights and bookmarks; daily knowledge quizzes; learning progress and activity history; AI content generation; scheduling and publishing). TechDaily has no admin access; admin content management was dropped. Phase 10 is in progress: deployment configuration is prepared, while Neon, backend deployment, and Play distribution await the deployment accounts and credentials.

Phase 2 includes:

- Registration, login, logout, refresh, and current-user endpoints.
- Argon2id password hashing and access/refresh token handling with rotation and revocation.
- EncryptedSharedPreferences token storage on Android.
- Profile and preference screens (experience level, difficulty, language, timezone).
- Backend integration tests for authentication, token reuse, validation, and per-user isolation.

Phase 3 includes:

- Challenge, hint, language-version, attempt, and daily-content data models.
- Challenge list/detail APIs, daily challenge retrieval, progressive hints, and reference-solution reveal.
- One editable saved attempt per user, challenge, and language, with completion and attempt history.
- Android challenge browser, manual solution editor, hints/solution reveal, and attempt history screens.
- Backend integration tests for publishing visibility, ownership isolation, completion, and daily content.

Phase 4 includes:

- Tech category, insight, and bookmark data models.
- Insight list/detail APIs with category filtering, category listing, and daily insight delivery.
- Idempotent bookmark add, listing, and removal with per-user ownership checks.
- Android insight browser with category filter, reader screen with bookmark toggle, bookmarks screen, and today's insight on Home.
- Backend integration tests for publishing visibility, category counts, bookmark isolation, and daily content.
- Daily tech news feed from Hacker News (Firebase + Algolia APIs), cached per day with article thumbnails and shown directly on Home.
- Dynamic daily insight generated by the AI provider: one validated lesson per content date, stored once and returned as today's insight.

Phase 5 includes:

- Quiz question, option, attempt, and response data models with AI-generated questions.
- Quiz delivery without answer keys, server-side scoring, explanations after submission, and attempt history.
- Android quiz screen that keeps in-progress selections across rotation.

Phase 6 includes:

- Daily activity records written in the same transaction as challenge completion or quiz submission.
- Timezone-aware streak calculation, lifetime totals, and week/month summaries.
- Progress overview, activity history, and streak APIs.
- Android progress screen and full activity history screen, reached from Home and Profile.

Phase 7 includes:

- Prompt-versioned AI generation for challenges, insights, and quizzes with Zod validation.
- Duplicate-title rejection after normalization and bounded (one) retries.
- `content_generation_runs` audit records for every generation attempt, including failures.
- Latest-published fallback for daily content when the provider is unavailable.
- Admin content management removed: TechDaily has no admin access.

Phase 8 includes:

- An idempotent publishing service that prepares a day's challenge, insight, and news snapshot once.
- A cron-friendly one-shot job and a long-running scheduler using `CONTENT_TIMEZONE` and `CONTENT_PUBLISH_TIME`.
- Structured JSON job logs, non-zero exit codes on failure, and no downgrade of an already published day.
- ~~Local WorkManager daily reminders with a notification channel and Android 13+ permission handling.~~ Removed on 2026-12-20: the daily reminder feature, its preferences, WorkManager dependency, and notification permission were dropped.
- Sandboxed code execution for the challenge editor through an isolated external service (Judge0 CE by default, Piston adapter available), with rate limiting and timeouts.

**Next milestone:** Phase 10 — Quality Assurance and Deployment. Deployment configuration is in place; completing it requires the Neon project, backend host, release keystore, and Play Console account described in `Deployment.md`.

## License

License to be decided before public distribution.

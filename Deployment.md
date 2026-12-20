# TechDaily — Deployment Runbook

This document covers the Phase 10 deployment configuration for the backend (Neon PostgreSQL + Node host) and the Android release build.

**Division of work:** the repository already contains the code-side configuration (PostgreSQL migration workflow, production environment validation, readiness endpoint, Dockerfile, signed-release build setup). The steps that need real accounts and credentials are yours: create the Neon project, deploy the backend, create the release keystore, and publish to Google Play.

> Never commit `.env` files, keystores, or credentials. The placeholders below are not real values.

---

## 1. Neon PostgreSQL project (your step)

1. Create a project at <https://console.neon.tech> in a region close to the backend host.
2. Open **Connect** and copy both connection strings:
   - **Pooled** (host contains `-pooler`): this is `DATABASE_URL` for the running API.
   - **Direct** (no `-pooler`): this is `DIRECT_URL`, used only by Prisma migrations.
3. Append `?sslmode=require` if the generated string does not already include an SSL mode.
4. Keep the production branch for production. Use a separate branch (or database) for staging and for the migration shadow database.
5. The pooled endpoint runs through PgBouncer. If the API logs prepared-statement errors, append `&pgbouncer=true&connect_timeout=15` to the pooled `DATABASE_URL` (never to `DIRECT_URL`).

Production environment variables for the API:

```env
NODE_ENV=production
PORT=3000
DATABASE_URL="postgresql://USER:PASSWORD@HOST-pooler.REGION.aws.neon.tech/techdaily?sslmode=require"
DIRECT_URL="postgresql://USER:PASSWORD@HOST.REGION.aws.neon.tech/techdaily?sslmode=require"
JWT_ACCESS_SECRET=<at-least-32-random-characters>
JWT_REFRESH_SECRET=<a-different-32+-character-secret>
ACCESS_TOKEN_TTL=15m
REFRESH_TOKEN_TTL=7d
AI_PROVIDER=openrouter
OPENROUTER_API_KEY=<from openrouter.ai>
OPENROUTER_BASE_URL=https://openrouter.ai/api/v1
OPENROUTER_MODEL=openrouter/auto
CONTENT_TIMEZONE=Asia/Manila
CONTENT_PUBLISH_TIME=06:00
CODE_EXECUTION_PROVIDER=judge0
JUDGE0_API_URL=https://ce.judge0.com
# Set when the host puts the API behind a proxy/load balancer.
TRUST_PROXY=true
# Only needed for a future browser client; native Android does not use CORS.
CORS_ORIGINS=
```

`NODE_ENV=production` makes the API refuse to start without `DATABASE_URL`, `JWT_ACCESS_SECRET`, and `JWT_REFRESH_SECRET` (secrets must be at least 32 characters).

## 2. PostgreSQL schema and migrations

The MySQL history under `apps/api/prisma/migrations` is for local development only. PostgreSQL keeps its own history under `apps/api/prisma/postgres/migrations`, with a baseline that was generated from the current schema.

`prisma/schema.prisma` remains the single source of truth. `scripts/postgres-schema.mjs` copies it and swaps only the datasource block (PostgreSQL + Neon `directUrl`). The generated `prisma/postgres/schema.prisma` is git-ignored; the migrations are committed.

Apply the schema to Neon (from `apps/api`, with `DATABASE_URL` and `DIRECT_URL` set):

```bash
npm ci
npm run prisma:generate:postgres   # generate the PostgreSQL Prisma client
npm run prisma:migrate:postgres    # prisma migrate deploy against DIRECT_URL
npm run prisma:seed               # reference languages and insight categories
```

The seed is required: without programming languages and insight categories, AI generation has nothing to build on and today's challenge/insight come back empty. After seeding, prepare the first day of content once:

```bash
npm run job:daily-content
```

Check the state at any time:

```bash
npm run prisma:status:postgres
```

For a **future schema change**, after editing `prisma/schema.prisma`:

```bash
cd apps/api
npm run prisma:generate:postgres
npx prisma migrate diff --from-migrations prisma/postgres/migrations --to-schema-datamodel prisma/postgres/schema.prisma --shadow-database-url "<SHADOW_DIRECT_URL>" --script --output prisma/postgres/migrations/<timestamp>_<change_name>/migration.sql
npm run prisma:migrate:postgres
```

`<SHADOW_DIRECT_URL>` must point to an empty PostgreSQL database (a throwaway Neon branch works). Review the generated SQL before applying it. Never apply the MySQL migrations to Neon.

## 3. Deploying the backend (your step)

The API is a standard Node 20 service. Any Node-compatible host works (Render, Railway, Fly.io, a VPS, etc.).

**Build:** either run `npm ci && npm run build:production` on the host, or build the included image from `apps/api`:

```bash
docker build -t techdaily-api apps/api
```

### 3.1 Render (Blueprint)

`render.yaml` at the repository root defines the API web service and the daily content cron job using Render's native Node runtime.

1. In the Render Dashboard choose **New → Blueprint** and select this GitHub repository (`main` branch).
2. Render reads `render.yaml` and prompts for the `sync: false` variables:
   - `DATABASE_URL`: Neon **pooled** connection string.
   - `DIRECT_URL`: Neon **direct** connection string.
   - `OPENROUTER_API_KEY`: from OpenRouter.
   `JWT_ACCESS_SECRET` and `JWT_REFRESH_SECRET` are generated by Render.
3. Before the first successful deploy, apply the database migrations from your machine (Neon is already migrated in this project, but a fresh environment needs it):
   ```bash
   cd apps/api
   npm run prisma:migrate:postgres
   npm run prisma:seed
   ```
4. After deploy, open `https://<your-service>.onrender.com/health` and `/health/ready`.
5. Point the Android release build at `https://<your-service>.onrender.com/api/v1/`.

Notes for Render:

- The web service uses the **free** plan, which spins down after inactivity, so the first request after a pause is slow. Upgrade the plan for an always-on API.
- The cron job runs at **22:00 UTC**, which is **06:00 Asia/Manila**. Render cron expressions are UTC; adjust if `CONTENT_TIMEZONE` changes. Cron jobs have no free plan, so this is a small paid service.
- Migrations are not run automatically: `preDeployCommand` requires a paid web service, and the runtime image does not ship the Prisma CLI. Run them deliberately as in step 3.
- Auto-deploy triggers on every commit to `main`.

The image's default command is the API (`node dist/server.js`). The same image runs the other processes by overriding the command:

| Process | Command | Purpose |
|---|---|---|
| API | `node dist/server.js` | HTTP API (always on) |
| Daily worker | `node dist/jobs/daily-content.job.js` | One-shot publish, for cron/platform scheduler |
| Scheduler | `node dist/jobs/scheduler.job.js` | Long-running scheduler for hosts without cron |

Run **either** the daily worker on a schedule **or** the scheduler process, not both.

**Release steps:**

1. Set the environment variables from section 1 in the host's secret manager.
2. Run the migrations from section 2 (a release/pre-deploy command or your machine).
3. Start the API and confirm `GET https://YOUR_HOST/health` and `GET https://YOUR_HOST/health/ready` return 200.
4. Schedule the daily content worker at `CONTENT_PUBLISH_TIME` in `CONTENT_TIMEZONE` (or start the scheduler process).
5. Run the worker once manually and check its JSON log line and the `content_generation_runs` table.

Notes:

- The API must stay reachable over HTTPS. The Android release build rejects cleartext traffic.
- The worker needs `OPENROUTER_API_KEY`. Without it, generation fails and the API serves the latest published content as fallback.
- Code execution goes to the external sandbox (`JUDGE0_API_URL`), never to the API process. The public Judge0 CE instance is for development; use a self-hosted or contracted instance before relying on it in production.

## 4. Android release build

### 4.1 Create the upload keystore (your step, once)

```bash
keytool -genkeypair -v -keystore apps/android/techdaily-release.jks -alias techdaily -keyalg RSA -keysize 2048 -validity 10000
```

Create `apps/android/keystore.properties` (git-ignored):

```properties
storeFile=techdaily-release.jks
storePassword=<keystore password>
keyAlias=techdaily
keyPassword=<key password>
```

`storeFile` is resolved relative to `apps/android`. Back up the keystore and passwords: losing them prevents future updates to the same Play listing.

### 4.2 Build the signed App Bundle

```bash
cd apps/android
./gradlew bundleRelease \
  -PRELEASE_API_BASE_URL=https://YOUR_API_HOST/api/v1/ \
  -PVERSION_CODE=1 \
  -PVERSION_NAME=0.1.0
```

Output: `apps/android/app/build/outputs/bundle/release/app-release.aab`.

- Without `keystore.properties` the release build is unsigned, which is fine for CI checks but cannot be uploaded.
- `RELEASE_API_BASE_URL` defaults to a placeholder host; always pass the deployed API URL.
- Release builds enable R8 shrinking. Gson wire DTO keep rules live in `app/proguard-rules.pro`.

### 4.3 Google Play (your step)

1. Create the app in Play Console with package `com.techdaily.app`.
2. Enroll in Play App Signing (Google holds the app-signing key; your keystore is the upload key).
3. Upload the AAB to an **internal testing** track first, add testers, and install from the Play link.
4. Verify login, daily content, quiz, progress, dark mode, and code execution on a physical device against the deployed API.
5. Promote to closed testing when the internal track is clean.

## 5. Monitoring, backups, and operations

- **Health checks:** the host should probe `/health` (liveness) and `/health/ready` (database readiness) and restart or drain accordingly.
- **Logs:** the jobs emit structured JSON lines; the API logs unexpected errors. Avoid logging tokens, passwords, or AI keys.
- **Content health:** inspect `content_generation_runs` for failed runs, and `daily_contents` for missing or failed days:
  ```sql
  SELECT content_date, content_type, status, error_message
  FROM content_generation_runs
  WHERE status = 'FAILED'
  ORDER BY created_at DESC
  LIMIT 20;
  ```
- **Backups:** Neon keeps automatic backups/branch history depending on plan. Confirm the restore window, and test restoring a branch before launch.
- **Secrets:** rotate JWT secrets and the OpenRouter key through the host's secret manager. Rotating JWT secrets invalidates existing sessions.
- **Rate limits:** authentication, AI, and code-execution endpoints are already limited. Set `TRUST_PROXY` correctly or rate limiting may see the proxy's IP.

## 6. Phase 10 acceptance checklist

- [ ] Neon project created; `DATABASE_URL` (pooled) and `DIRECT_URL` (direct) configured.
- [ ] `prisma:migrate:postgres` applied; `prisma:seed` ran.
- [ ] Backend deployed over HTTPS; `/health` and `/health/ready` return 200.
- [ ] Daily worker (or scheduler) publishes a day and is idempotent on a second run.
- [ ] Android release AAB signed and uploaded to internal testing.
- [ ] Core journeys pass on a physical device against production: register/login, challenge, insight, quiz, progress, dark mode, code execution.
- [ ] Backups/restore verified; monitoring in place.

Until the items above are done, Phase 10 stays **in progress**.

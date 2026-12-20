# TechDaily — Software Architecture

> **Product:** TechDaily  
> **Tagline:** Practice a little. Learn a little. Every day.  
> **Document status:** Initial architecture baseline  
> **Last updated:** 2026-12-19

## Contents

- [1. Product Overview](#1-product-overview)
- [2. Confirmed Product Decisions](#2-confirmed-product-decisions)
- [3. Scope](#3-scope)
  - [3.1 Initial release (MVP)](#31-initial-release-mvp)
  - [3.2 Explicitly out of scope for the first release](#32-explicitly-out-of-scope-for-the-first-release)
  - [3.3 Possible later enhancements](#33-possible-later-enhancements)
- [4. User Roles](#4-user-roles)
  - [4.1 User](#41-user)
  - [4.2 Administrator / Content Reviewer](#42-administrator--content-reviewer)
- [5. High-Level Architecture](#5-high-level-architecture)
- [6. Technology Stack](#6-technology-stack)
  - [Android platform considerations](#android-platform-considerations)
  - [UI color palette](#ui-color-palette)
  - [Typography](#typography)
  - [Theme mode](#theme-mode)
- [7. Application Structure](#7-application-structure)
  - [7.1 Suggested repository layout](#71-suggested-repository-layout)
  - [7.2 Separation of concerns](#72-separation-of-concerns)
- [8. Database Design](#8-database-design)
  - [8.1 Core entities](#81-core-entities)
  - [8.2 Relationship overview](#82-relationship-overview)
  - [8.3 Data modeling decisions](#83-data-modeling-decisions)
  - [8.4 MySQL and PostgreSQL compatibility](#84-mysql-and-postgresql-compatibility)
- [9. API Design](#9-api-design)
  - [9.1 Authentication](#91-authentication)
  - [9.2 Preferences and profile](#92-preferences-and-profile)
  - [9.3 Daily content and challenges](#93-daily-content-and-challenges)
  - [9.4 Insights and bookmarks](#94-insights-and-bookmarks)
  - [9.5 Quiz and progress](#95-quiz-and-progress)
  - [9.6 Admin](#96-admin)
- [10. Daily Content Lifecycle](#10-daily-content-lifecycle)
- [11. Security and Privacy](#11-security-and-privacy)
- [12. Testing Strategy](#12-testing-strategy)
- [13. Development Phases](#13-development-phases)
- [14. Environment Configuration](#14-environment-configuration)
- [15. Definition of Done](#15-definition-of-done)
- [16. Open Decisions to Resolve During Implementation](#16-open-decisions-to-resolve-during-implementation)

## 1. Product Overview

TechDaily is a daily programming-practice and technology-knowledge native Android application for anyone interested in programming, software engineering, and technology.

It is **not** a course platform, coding competition, or certification application. Its purpose is to help users maintain practical coding ability, understand useful technical concepts, and build a consistent learning habit through short daily activities.

### Product pillars

1. **Practice:** one approachable coding problem each day, solved manually by the user.
2. **Understand:** one concise technology or software-engineering insight each day.
3. **Review:** a short quiz associated with the daily insight.
4. **Reflect:** progress, activity history, bookmarks, and streaks.

### Product principles

- Keep daily activities short and approachable.
- Encourage independent reasoning rather than dependence on AI-generated answers.
- Explain concepts with practical examples and real-world context.
- Mix topics across technology categories.
- Avoid certificates, leaderboards, lengthy courses, and competitive rankings.
- Make content reliable, reviewed, and available even if an AI provider is unavailable.
- Preserve users' learning history.

## 2. Confirmed Product Decisions

| Area | Decision |
|---|---|
| Product name | TechDaily |
| Audience | Everyone interested in programming and technology |
| Knowledge topics | Mixed topics across technology categories |
| Coding practice | Manual solution writing; no code execution in the initial release |
| Content cadence | One daily set of content |
| Mobile client | Native Android application |
| Mobile language | Java |
| Target platform | Android only (iOS is out of scope; the REST API stays platform-neutral) |
| Backend | Node.js + Express.js |
| Backend language | TypeScript |
| Development database | Local MySQL |
| Production database | Neon PostgreSQL |
| ORM | Prisma |
| API style | REST |
| AI content provider | Provider integration behind a service interface; OpenRouter is the integrated provider |
| Hosting direction | Node-compatible backend host; Neon for production PostgreSQL |

**Database compatibility rule:** The application must work with both local MySQL and production PostgreSQL. Use Prisma features and data types supported by both providers. Do not introduce provider-specific SQL, unsupported native types, or database-specific behavior into shared application logic without an explicit adapter/migration plan. Prisma migrations are provider-specific; maintain and test separate migration histories or a deliberate schema deployment strategy for each database provider. Never point a MySQL migration history at PostgreSQL or vice versa.

## 3. Scope

### 3.1 Initial release (MVP)

- Account registration, login, logout, and authenticated sessions.
- User profile and preferences.
- Daily coding challenge delivery.
- Manual code/solution editor with save and update.
- Sandboxed code execution through an isolated external service.
- Optional hints and reference solution reveal.
- Daily technology insight.
- Daily insight quiz with 3–5 multiple-choice questions.
- Immediate answer feedback and explanations.
- Challenge and insight history.
- Bookmarks.
- Daily activity and streak tracking.
- AI-assisted content generation, validation, and scheduled publishing.
- Basic admin content review and publishing workflow.
- Device-local dark mode.

### 3.2 Explicitly out of scope for the first release

- LeetCode-style competitions or timed contests.
- Certificates, course enrollment, and course completion.
- Public leaderboards or competitive ranking.
- iOS, web, or other non-Android clients.
- Social networking, chat, and user-generated public feeds.
- Paid courses or a marketplace.
- Complex gamification.
- AI writing a user's solution automatically as the default workflow.

### 3.3 Possible later enhancements

- Optional AI code review that explains quality and edge cases without replacing the user's work.
- Spaced repetition for previously learned concepts.
- Weekly practical challenge.
- More question formats beyond multiple choice.
- Admin analytics and content-quality dashboards.
- Additional AI providers.
- In-app code execution only if a secure isolated execution service is designed and justified.

## 4. User Roles

### 4.1 User

A normal TechDaily user can:
- Manage their account and preferences.
- View today's published content.
- Write, save, and update coding attempts.
- Request hints and reveal reference solutions.
- Read and bookmark insights.
- Take quizzes and review results.
- View personal activity and learning history.

### 4.2 Administrator / Content Reviewer (out of scope)

TechDaily has no admin access. Content is generated by the AI pipeline, validated automatically, and published without manual review. There is no administrator role, dashboard, or protected admin API in the product.

## 5. High-Level Architecture

```mermaid
flowchart TB
    U[User] --> APP[Native Android Client - Java]
    APP -->|HTTPS REST + JSON| API[Express.js API - TypeScript]

    API --> AUTH[Authentication / Authorization]
    API --> SERVICES[Application Services]
    SERVICES --> REPOS[Repository Layer]
    REPOS --> PRISMA[Prisma ORM]
    PRISMA --> DB[(MySQL local / Neon PostgreSQL production)]

    SERVICES --> CONTENT[Daily Content Service]
    SERVICES --> PROGRESS[Progress & Activity Service]
    SERVICES --> QUIZ[Quiz Service]
    SERVICES --> BOOKMARK[Bookmark Service]

    WORKER[Scheduled Content Worker] --> AI[AI Provider Adapter]
    AI --> VALIDATE[Content Validation]
    VALIDATE --> PUBLISH[Scheduled Publishing]
    PUBLISH --> DB

    WORKER --> DB
    API --> DB
```

### Architecture rules

- The Android application communicates with the backend through REST endpoints.
- The Android client never connects directly to MySQL or Neon.
- Database access is performed through Prisma repositories.
- Controllers handle HTTP concerns only; business rules belong in services.
- AI-provider calls belong in an AI integration layer, not controllers.
- Scheduled generation and publishing run in a worker/scheduled process, not as a side effect of a user opening the app.
- User-specific data must always be scoped to the authenticated user.
- Validate all client input on the server.
- Store secrets only in environment variables or the deployment platform's secret manager.

## 6. Technology Stack

| Layer | Technology | Responsibility |
|---|---|---|
| Mobile | Native Android (Java) | Android UI and app logic |
| Mobile tooling | Android Studio, Gradle, Android SDK, Android Emulator | Build, run, and debug |
| Mobile language | Java | Application language |
| UI toolkit | XML layouts, ViewBinding, Material Components | Screens and widgets |
| Navigation | Jetpack Navigation component | Fragment navigation |
| Mobile architecture | MVVM (ViewModel + LiveData) | Separation of UI and logic |
| Networking | Retrofit + OkHttp + Gson | REST client and JSON mapping |
| Secure storage | EncryptedSharedPreferences (Android Keystore) | Token persistence |
| Server | Node.js | JavaScript runtime |
| Backend framework | Express.js | REST API |
| Backend language | TypeScript | Type-safe backend |
| ORM | Prisma | Database access and schema management |
| Local database | MySQL | Local development |
| Production database | Neon PostgreSQL | Hosted production database |
| Validation | Zod | Request and AI-output validation |
| Authentication | JWT access tokens + secure password hashing | Authentication |
| Password hashing | Argon2id or bcrypt | Password storage |
| API documentation | OpenAPI / Swagger | API contract |
| Testing | Jest or Vitest + Supertest | Unit and API tests |
| Mobile testing | JUnit, Mockito, MockWebServer, Espresso | Unit, API-client, and UI tests |
| AI | OpenRouter behind an adapter | Draft daily content |
| Code execution | Isolated external sandbox behind an adapter (Judge0 CE by default; Piston for self-hosting) | Run submitted solutions outside the API process |
| Scheduling | Dedicated scheduled worker / platform cron | Generation and publishing |
| Version control | Git + GitHub | Source control |

### Android platform considerations

- Choose `minSdk`, `targetSdk`, and `compileSdk` in Phase 1. Check current Google Play target-API requirements before release, and make sure the chosen Android Gradle Plugin, Gradle, and JDK versions are compatible.
- Java is the project language. Jetpack libraries used must support Java (avoid APIs that are Kotlin-only, such as coroutine-based or Jetpack Compose APIs). Use Java-friendly alternatives (LiveData, executors, Retrofit callbacks).
- Cleartext HTTP is blocked by default. Allow it only in the debug build (via a debug network security config) for talking to the local API; release builds use HTTPS only.
- Android is the only supported client. Because the backend is a platform-neutral REST API, a client for another platform could be added later without changing the backend contract.

### UI color palette

TechDaily uses a four-color brand palette, mapped to Material 3 roles in `res/values/colors.xml` and the app theme:

| Color | Hex | Material 3 role |
|---|---|---|
| Red | `#D91B24` | Primary — main actions, emphasis, selected states |
| Maroon | `#761F21` | Primary container / secondary — headers, filled containers |
| Light gray | `#C4C4C4` | Secondary/tertiary container, surface variant |
| Charcoal | `#504141` | Tertiary, outline, on-surface-variant text |

Usage rules:
- Use white text/icons on red and maroon backgrounds; use charcoal text on light gray.
- Keep the palette in resource files; do not hardcode hex values in layouts or Java code.
- Dark theme reuses the same palette with adjusted role assignments (`values-night/themes.xml`) so contrast stays readable.
- Every screen must remain readable with TalkBack and at large font sizes; check contrast when combining palette colors.

### Typography

The app uses **Inter** (`res/font/inter.ttf`, SIL Open Font License, see `apps/android/licenses/Inter-OFL.txt`) as its primary typeface. It is applied through the Material 3 type scale overrides in `res/values/type.xml`, wired into the theme in `res/values/themes.xml`. Add new text styles by extending the `TextAppearance.TechDaily.*` family rather than setting fonts per widget.

### Theme mode

The app supports **light and dark themes**. `values/themes.xml` maps the brand palette to Material 3 roles for light mode and `values-night/themes.xml` remaps them for dark surfaces; both inherit typography from `Base.Theme.TechDaily` (`Theme.Material3.DayNight.NoActionBar`). A device-local **Dark mode** switch in the preferences section stores the choice in `SharedPreferences` (`ThemePreferences`) and applies it with `AppCompatDelegate`. It is not synced to the backend. "Off" keeps the app light even when the device is dark, preserving the original light-only default.

## 7. Application Structure

Use a feature-oriented structure while keeping presentation, application logic, domain rules, and infrastructure separate.

### 7.1 Suggested repository layout

```text
techdaily/
├── apps/
│   ├── android/
│   │   ├── app/
│   │   │   ├── src/
│   │   │   │   ├── main/
│   │   │   │   │   ├── java/com/techdaily/app/
│   │   │   │   │   │   ├── ui/                   # Activities, Fragments, adapters
│   │   │   │   │   │   │   ├── auth/
│   │   │   │   │   │   │   ├── home/
│   │   │   │   │   │   │   ├── challenges/
│   │   │   │   │   │   │   ├── insights/
│   │   │   │   │   │   │   ├── quizzes/
│   │   │   │   │   │   │   ├── progress/
│   │   │   │   │   │   │   ├── bookmarks/
│   │   │   │   │   │   │   └── profile/
│   │   │   │   │   │   ├── viewmodel/            # ViewModels exposing LiveData state
│   │   │   │   │   │   ├── data/
│   │   │   │   │   │   │   ├── remote/           # Retrofit interfaces, DTOs, OkHttp setup
│   │   │   │   │   │   │   ├── local/            # Secure token storage, optional cache
│   │   │   │   │   │   │   └── repository/       # Repositories coordinating data sources
│   │   │   │   │   │   ├── model/                # Domain / UI models
│   │   │   │   │   │   ├── di/                   # Dependency wiring
│   │   │   │   │   │   └── util/                 # Small pure utilities
│   │   │   │   │   ├── res/                      # layouts, navigation graph, strings, themes
│   │   │   │   │   └── AndroidManifest.xml
│   │   │   │   ├── test/                         # JVM unit tests (JUnit, Mockito)
│   │   │   │   └── androidTest/                  # Instrumented / Espresso tests
│   │   │   └── build.gradle
│   │   ├── build.gradle
│   │   ├── settings.gradle
│   │   └── gradle.properties
│   │
│   └── api/
│       ├── src/
│       │   ├── config/                   # Environment and app configuration
│       │   ├── routes/                   # Route registration
│       │   ├── modules/
│       │   │   ├── auth/
│       │   │   │   ├── auth.routes.ts
│       │   │   │   ├── auth.controller.ts
│       │   │   │   ├── auth.service.ts
│       │   │   │   ├── auth.repository.ts
│       │   │   │   ├── auth.schema.ts
│       │   │   │   └── auth.types.ts
│       │   │   ├── users/
│       │   │   ├── preferences/
│       │   │   ├── challenges/
│       │   │   ├── insights/
│       │   │   ├── quizzes/
│       │   │   ├── progress/
│       │   │   ├── bookmarks/
│       │   │   └── admin/
│       │   ├── integrations/
│       │   │   └── ai/
│       │   │       ├── ai-provider.interface.ts
│       │   │       ├── gemini.provider.ts
│       │   │       └── ai-content.service.ts
│       │   ├── jobs/                     # Scheduled worker entry points
│       │   ├── middleware/               # Auth, validation, error handling
│       │   ├── database/
│       │   │   └── prisma.ts
│       │   ├── shared/
│       │   │   ├── errors/
│       │   │   ├── types/
│       │   │   └── utils/
│       │   ├── app.ts
│       │   └── server.ts
│       ├── prisma/
│       │   └── schema.prisma
│       ├── tests/
│       └── package.json
│
├── docs/
│   ├── Architecture.md
│   ├── AGENTS.md
│   └── Skills.md
├── AGENTS.md
├── README.md
└── .gitignore
```

Do not create empty layers or folders just to follow the diagram. Introduce them when a feature needs them. Keep each feature's files cohesive.

### 7.2 Separation of concerns

**Android**
- `ui/`: Activities, Fragments, adapters, and feature screens. They render state and forward user events only.
- `viewmodel/`: presentation logic; exposes UI state via LiveData; holds no `Context`/`View` references.
- `data/remote/`: Retrofit service interfaces, DTOs, and OkHttp configuration (auth interceptor, timeouts).
- `data/local/`: secure token storage and any local cache.
- `data/repository/`: single source of truth per feature; maps DTOs to models and coordinates remote and local data.
- `model/`: domain and UI models.
- `util/`: pure helper classes.

**Backend**
- `routes`: maps HTTP paths to controllers.
- `controllers`: parses request context, calls services, returns HTTP responses.
- `services`: business rules and use-case orchestration.
- `repositories`: database queries through Prisma.
- `schemas`: request and response validation.
- `types`: feature-specific TypeScript types.
- `integrations`: external provider adapters such as AI.
- `jobs`: scheduled/background tasks.
- `middleware`: cross-cutting HTTP concerns.

Rules:
- Activities, Fragments, and adapters must not contain API calls or business logic.
- Controllers must not contain database queries or substantial business rules.
- Services must not depend on Express request/response objects.
- Repositories must not decide product behavior.
- Interfaces belong in an interfaces/contracts file or folder; do not create an `interfaces` folder for ordinary implementation code.
- Avoid giant files, circular imports, duplicate helpers, and unnecessary abstractions.

## 8. Database Design

The following is the logical data model. Exact Prisma fields, indexes, constraints, and relation actions must be finalized during Phase 1 and verified against both database providers.

### 8.1 Core entities

| Table | Important fields | Purpose |
|---|---|---|
| users | id, email, password_hash, display_name, role, preferred_language_id, created_at, updated_at | Accounts |
| user_preferences | id, user_id, experience_level, preferred_language_id, challenge_difficulty, timezone | User preferences |
| programming_languages | id, name, slug, is_active | Supported languages |
| tech_categories | id, name, slug, description | Insight categories |
| daily_contents | id, content_date, timezone_policy, challenge_id, insight_id, status, published_at | Groups the daily set |
| coding_challenges | id, title, description, difficulty, category, requirements, examples, hints, reference_solution, status | Language-neutral challenge definition |
| challenge_language_versions | id, challenge_id, language_id, starter_code, reference_solution | Language-specific code examples |
| user_challenge_attempts | id, user_id, challenge_id, language_id, solution_text, status, started_at, completed_at, updated_at | User's manual solution |
| tech_insights | id, title, category_id, introduction, body, practical_example, real_world_application, key_takeaway, estimated_read_minutes, status | Daily lesson |
| quiz_questions | id, insight_id, question_text, explanation, sort_order | Quiz questions |
| quiz_options | id, question_id, option_text, is_correct, sort_order | Answer choices |
| quiz_attempts | id, user_id, insight_id, score, total_questions, started_at, submitted_at | Quiz session |
| quiz_responses | id, quiz_attempt_id, question_id, selected_option_id, is_correct | Submitted answers |
| bookmarks | id, user_id, target_type, target_id, created_at | Saved content |
| daily_activities | id, user_id, activity_date, activity_type, reference_id, completed_at | Daily activity history |
| content_generation_runs | id, content_date, content_type, provider, status, prompt_version, error_message, created_at, completed_at | Generation audit trail |

### 8.2 Relationship overview

```mermaid
erDiagram
    USERS ||--|| USER_PREFERENCES : has
    USERS ||--o{ USER_CHALLENGE_ATTEMPTS : writes
    USERS ||--o{ QUIZ_ATTEMPTS : takes
    USERS ||--o{ BOOKMARKS : saves
    USERS ||--o{ DAILY_ACTIVITIES : records

    PROGRAMMING_LANGUAGES ||--o{ USER_PREFERENCES : selected
    PROGRAMMING_LANGUAGES ||--o{ CHALLENGE_LANGUAGE_VERSIONS : supports

    DAILY_CONTENTS ||--o| CODING_CHALLENGES : includes
    DAILY_CONTENTS ||--o| TECH_INSIGHTS : includes

    CODING_CHALLENGES ||--o{ CHALLENGE_LANGUAGE_VERSIONS : has
    CODING_CHALLENGES ||--o{ USER_CHALLENGE_ATTEMPTS : receives

    TECH_CATEGORIES ||--o{ TECH_INSIGHTS : classifies
    TECH_INSIGHTS ||--o{ QUIZ_QUESTIONS : contains
    TECH_INSIGHTS ||--o{ QUIZ_ATTEMPTS : reviewed_in

    QUIZ_QUESTIONS ||--o{ QUIZ_OPTIONS : offers
    QUIZ_ATTEMPTS ||--o{ QUIZ_RESPONSES : contains
    QUIZ_QUESTIONS ||--o{ QUIZ_RESPONSES : answered_by
```

### 8.3 Data modeling decisions

- Use UUIDs or another consistent opaque identifier strategy across both databases.
- Store timestamps in UTC; store the user's IANA timezone separately.
- Define the daily content date using an explicit publishing timezone policy. Do not assume every user shares the same calendar date.
- Keep challenge definitions separate from user attempts.
- Keep insight content separate from quiz questions and quiz attempts.
- A user may have multiple attempts; define whether the MVP permits one active saved solution per challenge and language or multiple submissions.
- A quiz attempt should preserve the selected answers and score at submission time.
- Do not expose `is_correct` for every option in the quiz-delivery API before submission. Validate answers on the server.
- For `bookmarks`, either use a polymorphic target with application-level validation or separate bookmark tables. Prefer referential integrity if the schema can support it cleanly.
- Add unique constraints for user email, user preference ownership, daily content date, and one response per question per quiz attempt.
- Add indexes for common queries: content date/status, user ID/date, challenge ID, insight ID, and quiz attempt ID.
- Store only necessary user data. Never store plaintext passwords or API keys.

### 8.4 MySQL and PostgreSQL compatibility

- Use Prisma's supported cross-provider scalar types and avoid raw database-specific SQL where possible.
- Test schema behavior on local MySQL and production-like PostgreSQL.
- Keep separate migration directories or a clearly documented provider-specific migration process. Prisma migration SQL generated for MySQL is not interchangeable with PostgreSQL.
- Use environment-specific `DATABASE_URL` values; never commit credentials.
- Before production deployment, apply migrations against a staging Neon database and verify data types, unique constraints, indexes, and transaction behavior.
- Do not switch the Prisma datasource provider without planning a migration strategy and validating data transfer.

## 9. API Design

Use versioned REST endpoints under `/api/v1`.

### 9.1 Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/auth/register` | Create account |
| POST | `/api/v1/auth/login` | Authenticate |
| POST | `/api/v1/auth/refresh` | Refresh session, if refresh tokens are implemented |
| POST | `/api/v1/auth/logout` | Revoke/clear session |
| GET | `/api/v1/auth/me` | Get current user |

### 9.2 Preferences and profile

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/users/me` | Get profile |
| PATCH | `/api/v1/users/me` | Update profile |
| GET | `/api/v1/users/me/preferences` | Get preferences |
| PUT | `/api/v1/users/me/preferences` | Update preferences |
| GET | `/api/v1/programming-languages` | List supported languages |

### 9.3 Daily content and challenges

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/daily-content/today` | Get today's published content |
| GET | `/api/v1/challenges` | Browse previous challenges |
| GET | `/api/v1/challenges/:challengeId` | Get challenge details |
| GET | `/api/v1/challenges/:challengeId/solution` | Reveal reference solution, with explicit user action |
| GET | `/api/v1/challenges/:challengeId/hints` | Retrieve hints |
| PUT | `/api/v1/challenges/:challengeId/attempt` | Save/update a manual attempt |
| POST | `/api/v1/challenges/:challengeId/complete` | Mark attempt completed |
| POST | `/api/v1/code-execution` | Run code in the isolated sandbox (authenticated, rate limited) |

### 9.4 Insights and bookmarks

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/insights` | Browse insights |
| GET | `/api/v1/insights/categories` | List insight categories with published counts |
| GET | `/api/v1/insights/:insightId` | Get insight details |
| GET | `/api/v1/news/today` | Get the cached daily Hacker News stories |
| GET | `/api/v1/insights/:insightId/quiz` | Get quiz questions without answer keys |
| GET | `/api/v1/bookmarks` | List current user's bookmarks |
| POST | `/api/v1/bookmarks` | Add bookmark |
| DELETE | `/api/v1/bookmarks/:bookmarkId` | Remove bookmark |

### 9.5 Quiz and progress

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/insights/:insightId/quiz-attempts` | Start/submit quiz attempt according to chosen flow |
| POST | `/api/v1/quiz-attempts/:attemptId/submit` | Submit quiz responses |
| GET | `/api/v1/quiz-attempts/:attemptId` | Get result and explanations |
| GET | `/api/v1/progress/overview` | Get progress summary |
| GET | `/api/v1/progress/history` | Get activity history |
| GET | `/api/v1/progress/streak` | Get streak information |

### 9.6 Admin

Out of scope: TechDaily has no admin access, so no admin endpoints exist. Content generation is audited in the database instead.

## 10. Daily Content Lifecycle

Content should be generated ahead of its publication date.

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Validating
    Validating --> NeedsReview
    Validating --> Failed
    NeedsReview --> Approved
    NeedsReview --> Rejected
    Rejected --> Draft
    Approved --> Scheduled
    Scheduled --> Published
    Published --> Archived
    Failed --> Draft
```

### Recommended workflow

1. A scheduled worker identifies a future date without a complete content set.
2. The content service selects a topic/category and challenge specification.
3. The AI adapter generates structured draft content.
4. Zod validates the generated structure.
5. Additional checks verify required fields, quiz count, answer-key consistency, language versions, and duplicate candidates.
6. Valid content is written with its lifecycle status. TechDaily has no administrator, so no manual review step exists.
7. The scheduled worker publishes the day at the configured publishing time and records the result.
8. The Android app retrieves published content from the API.
9. Published content remains immutable for users' historical records, except controlled corrections.

### Reliability rules

- Use idempotency so retries do not create duplicate daily content.
- Keep generation runs and failures in an audit table.
- Retry transient provider errors with bounded backoff.
- Do not publish incomplete or invalid content.
- Prepare fallback content in advance so a provider outage does not leave a day empty.
- Do not generate content separately for every user.
- Track prompt/template versions for reproducibility.
- Review technical accuracy before publication.

## 11. Security and Privacy

- Hash passwords using Argon2id or bcrypt with appropriate parameters.
- Use short-lived access tokens and a considered refresh-token strategy.
- Store tokens securely on device using EncryptedSharedPreferences (Android Keystore-backed).
- Use HTTPS only in release builds; allow cleartext only in the debug build. Enable R8 shrinking for release and keep signing keys out of source control.
- Validate all request bodies, params, and query strings.
- Apply rate limits to authentication and AI-triggering admin endpoints.
- Use Helmet and restrictive CORS configuration.
- Avoid logging passwords, access tokens, refresh tokens, or AI secrets.
- Enforce ownership checks for attempts, quiz results, bookmarks, and preferences.
- Enforce admin role checks on the backend.
- Keep AI provider keys on the server only.
- Use HTTPS in production.
- Do not execute submitted code in the API process.
- Code execution is delegated to an isolated, rate-limited sandbox service behind an adapter; the API only validates and forwards the request.
- Provide account deletion/data-retention behavior before public launch.

## 12. Testing Strategy

### Backend
- Unit tests for services and domain rules.
- Repository/integration tests against local MySQL.
- API tests using Supertest.
- Validation tests for malformed input and invalid AI output.
- Authorization tests for user ownership and admin access.
- Database compatibility tests against PostgreSQL before production.

### Android
- JUnit and Mockito unit tests for ViewModels and repositories.
- API-client tests with MockWebServer.
- Espresso tests for key screens and for loading, empty, error, and success states.
- Manual testing on the Android Emulator (minimum and latest supported API levels) and on a physical Android device.
- Verify navigation, session persistence, rotation/process-death restoration, and offline/error behavior.
- Run Android Lint.

### Critical acceptance tests
- A user cannot access another user's saved solution or quiz attempt.
- Quiz answer keys are not returned before submission.
- Daily content is not duplicated when the worker retries.
- A failed AI generation does not remove already published content.
- User timezone does not cause duplicate daily activity records.
- MySQL and PostgreSQL behave consistently for supported features.

## 13. Development Phases

Each phase should be implemented, tested, documented, and reviewed before starting the next phase. Do not build every feature at once.

### Phase 1 — Project Foundation and Architecture ✅ Complete
- Create repository and workspace structure.
- Initialize the native Android (Java) project in Android Studio with Gradle, ViewBinding, Navigation, Retrofit, and the chosen `minSdk`/`targetSdk`.
- Initialize Express TypeScript API.
- Configure local MySQL and Prisma.
- Establish provider-specific migration workflow for MySQL and PostgreSQL.
- Configure environment validation, linting, formatting, and tests.
- Set up API health check and Android-to-backend connectivity (emulator `10.0.2.2` and physical-device setup).
- Document architecture and coding conventions.

**Exit criteria:** Android app builds and runs on an emulator or device; API starts; local MySQL connects; Prisma schema/migration workflow is tested; health endpoint works.

### Phase 2 — Authentication and User Preferences ✅ Complete
- Registration, login, logout, and current-user endpoint.
- Password hashing and token handling.
- Secure token persistence in the Android app (EncryptedSharedPreferences).
- Profile and preference screens.
- Preferred language, difficulty, experience level, timezone.
- Route protection and ownership tests.

**Exit criteria:** A user can create an account, sign in, persist a session securely, update preferences, and sign out.

### Phase 3 — Daily Coding Challenges ✅ Complete
- Challenge and language data models.
- Challenge list and detail APIs.
- Daily challenge retrieval.
- Challenge details, examples, requirements, and difficulty.
- Manual solution editor.
- Save/update attempt.
- Hints and reference-solution reveal.
- Mark as completed and view history.

**Exit criteria:** A user can retrieve a challenge, write and save a solution, revisit it, and reveal help intentionally. No code execution is included.

### Phase 4 — Daily Tech Insights ✅ Complete
- Category and insight data models.
- Daily insight retrieval.
- Insight detail UI and API.
- Category browsing and previous insights.
- Bookmark/unbookmark functionality.

**Exit criteria:** A user can read today's insight, browse older insights, and manage bookmarks.

### Phase 5 — Daily Knowledge Quizzes ✅ Complete
- Question and option models.
- Quiz delivery without answer keys.
- Quiz attempt lifecycle.
- Server-side answer evaluation.
- Score and explanation response.
- Quiz history and retry policy.

**Exit criteria:** A user can answer a quiz, submit it, and see accurate explanations without receiving correct answers prematurely.

**Status:** Implemented with AI-generated questions (OpenRouter), server-side scoring, attempt history, and an Android quiz screen. Backend and Android automated checks pass.

### Phase 6 — Learning Progress and Activity History ✅ Complete
- Daily activity records.
- Challenge and quiz activity integration.
- Streak calculation with timezone rules.
- Progress overview and history screens.
- Weekly/monthly summaries.

**Exit criteria:** Progress figures are derived from persisted activity and remain correct across date boundaries and repeated requests.

**Status:** Implemented with idempotent activity records, timezone-aware streaks, overview/history/streak APIs, and Android progress and history screens. Backend and Android automated checks pass.

### Phase 7 — AI Content Generation ✅ Complete
- AI provider interface and OpenRouter adapter (implemented in Phase 5).
- Structured prompts for challenges, insights, and quizzes.
- Zod schemas for AI responses.
- Content validation and duplicate checks.
- Generation run records and bounded retries.
- Admin review/edit/approve/reject flow: removed, because TechDaily has no admin access.
- Fallback content: when generation fails, daily content serves the latest published challenge/insight.

**Exit criteria:** AI generates, validates, and publishes content without admin involvement; every run is audited; invalid or duplicate content is never published; a provider outage still leaves usable daily content.

**Status:** Implemented with prompt versioning, normalized duplicate-title rejection, `content_generation_runs` audit records, one bounded retry, and latest-published fallback. Backend automated checks pass; no Android changes were required.

### Phase 8 — Scheduling, Publishing, and Reminders ✅ Complete
- Scheduled content-generation worker.
- Idempotent daily content creation.
- Publishing workflow and timezone policy.
- Fallback content handling.
- Daily reminder preferences and delivery implementation.
- Monitoring and error logging.

**Exit criteria:** Content is prepared and published reliably without a user opening the app or triggering AI generation.

**Status:** Implemented with an idempotent publishing service, a one-shot cron-friendly job and a long-running scheduler, and structured job logs. The Android reminder feature from this phase was removed on 2026-12-20 (see the Phase 8 decisions). Backend and Android automated checks pass.

### Phase 9 — Admin Content Management (removed)

TechDaily has no admin access, so this phase is dropped. Content is generated and validated automatically (Phase 7), and its audit trail lives in `content_generation_runs`.

### Phase 10 — Quality Assurance and Deployment 🚧 In progress
- Full regression testing.
- Security and authorization review.
- Performance and error-state review.
- PostgreSQL staging database on Neon.
- Validate PostgreSQL schema and data behavior.
- Production environment configuration and migrations.
- Deploy API and scheduled worker.
- Configure the signed release build (Android App Bundle), R8 shrinking, and Google Play distribution (internal/closed testing track first).
- Add monitoring, backups, and operational documentation.

**Exit criteria:** The production app uses Neon PostgreSQL, the backend is deployed securely, scheduled jobs work, and core user journeys pass acceptance tests.

**Status:** Deployment configuration is implemented: a PostgreSQL schema/migration workflow with a committed baseline, production environment validation, database readiness endpoint, proxy/CORS settings, a multi-stage Dockerfile, Android release signing/R8 rules, and `Deployment.md`. The phase is not complete until the Neon project, hosted backend, signed AAB, and device acceptance tests are done with real credentials.

## 14. Environment Configuration

Example backend `.env.example`:

```env
NODE_ENV=development
PORT=3000
API_BASE_URL=http://localhost:3000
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

# Isolated code execution. Code never runs inside the API process.
CODE_EXECUTION_PROVIDER=judge0
JUDGE0_API_URL=https://ce.judge0.com
JUDGE0_API_KEY=
PISTON_API_URL=https://emkc.org/api/v2/piston
PISTON_API_KEY=
CODE_EXECUTION_RUN_TIMEOUT_MS=3000
CODE_EXECUTION_COMPILE_TIMEOUT_MS=10000
```

For production, `DATABASE_URL` must be the Neon PostgreSQL connection string supplied by Neon. Configure secrets through the hosting platform, not in source control.

The daily content worker reads `CONTENT_TIMEZONE` and `CONTENT_PUBLISH_TIME`:

```bash
cd apps/api
npm run job:daily-content            # one-shot, for cron or a platform scheduler
npm run job:daily-content -- --date=2026-12-20   # deliberate backfill
npm run job:scheduler               # long-running scheduler for hosts without cron
```

Android client configuration (in `apps/android/app/build.gradle`, as `BuildConfig` fields):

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

In the Android Emulator, `10.0.2.2` maps to the development computer's `localhost`; plain `localhost` refers to the emulator itself. For a physical device, use the computer's reachable LAN IP address or `adb reverse tcp:3000 tcp:3000`. Cleartext HTTP is permitted for the debug build only through a debug network security config. Use HTTPS in production. Never place secrets in `BuildConfig`; anything in the APK can be extracted.

## 15. Definition of Done

A feature is not complete merely because its screen exists.

Every feature must:
- Meet its stated acceptance criteria.
- Follow the separation-of-concerns rules.
- Include loading, empty, success, and error states where relevant.
- Validate user input.
- Enforce authentication and ownership where required.
- Include appropriate tests.
- Avoid hardcoded secrets and unexplained magic values.
- Be reviewed for accessibility (TalkBack, touch-target size, contrast) and Android usability.
- Have relevant documentation updated.
- Pass linting, type checking, and tests.

---

## 16. Open Decisions to Resolve During Implementation

These decisions should be documented when the relevant phase begins:

1. ~~Whether users can maintain multiple saved attempts per challenge or one editable attempt per language.~~
   **Resolved (Phase 3):** the MVP keeps one editable attempt per user, challenge, and language
   (unique constraint). Reopening a challenge restores the saved solution; completing marks the
   same attempt done. Multiple submissions can be reconsidered later.
2. ~~Whether the daily content publishing date is global (`Asia/Manila` initially) or based on each user's timezone.~~
   **Resolved (Phase 3):** the daily content date is global and evaluated in `CONTENT_TIMEZONE`
   (`Asia/Manila` initially). Per-user timezones are used for preferences and daily activity dates.
3. ~~Whether account verification and password reset are required for the first public release.~~
   **Resolved (Phase 2):** deferred. Phase 2 implements registration, login, logout, refresh,
   and preferences. Email verification and password reset require an email provider and will
   be decided before public launch.
4. ~~Whether reminders use local notifications (WorkManager) or push notifications (Firebase Cloud Messaging).~~
   **Resolved (Phase 8):** local notifications via WorkManager. **Removed (2026-12-20):** the reminder feature was dropped entirely; no notifications are scheduled.
5. Whether the admin interface is a protected web dashboard or a minimal internal tool.
6. Whether AI-generated content requires human approval for every item or only after quality checks and sampling.
7. ~~Whether PostgreSQL production migration uses a separate Prisma schema/configuration and migration history or a controlled schema synchronization workflow.~~
   **Resolved (Phase 2):** a separate PostgreSQL migration history is created when staging/Neon
   is configured. Local development maintains only the MySQL history. The shared
   `schema.prisma` stays provider-neutral; the datasource provider is switched deliberately
   for PostgreSQL migration generation, and MySQL SQL is never applied to PostgreSQL.

Additional Phase 2 decisions:

- Password hashing: Argon2id.
- Tokens: short-lived access JWT plus a rotating, revocable refresh token stored hashed in the database.
- Access tokens are not stored server-side; logout revokes the refresh token, and the access token expires on its own short TTL.

Additional Phase 3 decisions:

- Hints are stored in a `challenge_hints` table (ordered) instead of a JSON column, so they can be
  revealed progressively and remain portable across MySQL and PostgreSQL.
- Challenge detail responses never include hints or the reference solution; both have dedicated
  endpoints reached only through explicit user action.
- `daily_contents.content_date` is a `DATE` stored at UTC midnight and evaluated in
  `CONTENT_TIMEZONE`. `timezone_policy` records the timezone used for each row.
- Attempts require an active programming language; the challenge itself stays language-neutral.

Additional Phase 4 decisions:

- `daily_contents` now groups both the challenge and the insight. `GET /daily-content/today`
  returns each part only when it is published, so a missing insight or challenge never hides the
  other.
- Bookmarks keep a real foreign key (`bookmarks.insight_id`) instead of a polymorphic
  `target_type`/`target_id` pair. The API still exposes `targetType`/`targetId` (currently only
  `INSIGHT`), and another bookmarkable content type would add its own column or table rather than
  lose referential integrity.
- Only published insights can be bookmarked. Adding the same bookmark twice is idempotent: the
  existing row is returned instead of failing on the unique constraint.
- Insight detail responses include both `isBookmarked` and `bookmarkId` so the client can remove a
  bookmark without an extra lookup. Insight lists stay bookmark-free and the bookmarks screen
  covers saved-content management.
- Insight browsing filters by category slug, and `GET /insights/categories` returns published
  insight counts per category. Draft and archived insights are never exposed to users.
- The Android bottom navigation has five destinations (Home, Challenges, Insights, Attempts,
  Profile); bookmarks are reached from Insights and Home.
- The daily tech news feed is a read-through snapshot. The Firebase Hacker News API supplies
  top-story ids and item details, and the Algolia Hacker News API supplies front-page ranking and
  metadata. Stories are deduplicated by HN id, ranked by score, capped at 10, and cached per
  content date in `tech_news_items`. Article thumbnails are best-effort Open Graph/Twitter image
  URLs read from each story's page (direct image links are used as is) and stored with the
  snapshot; a missing image is not an error. One failing source is tolerated; with no cache and
  both sources down the endpoint returns `502 NEWS_UNAVAILABLE`. A Phase 8 scheduled worker can
  pre-warm the same rows. The feed is rendered inline on the Home screen; there is no separate
  news destination.
- Tech insights are generated from GitHub rather than seeded: the GitHub REST API supplies a
  rotating popular repository (stable per content date) and its README, and a pure builder turns
  the metadata plus cleaned README text into the lesson fields. Generated insights use
  `source_key = github-daily:YYYY-MM-DD` (unique), are published once per content date, and are
  returned as today's insight when `daily_contents` has no explicit insight. GitHub failures
  leave the daily challenge intact and the insight empty. This read-through generation can move
  to the Phase 8 scheduled worker later. **Superseded:** daily insights are now AI-generated (see
  the last item under Phase 6 decisions).

Additional Phase 6 decisions:

- `daily_activities` stores one row per completed source record: `reference_id` is the challenge
  attempt id or the quiz attempt id, and `activity_type` distinguishes them. The unique
  `(user_id, activity_type, reference_id)` constraint makes recording idempotent, so retries and
  repeated completion requests never inflate streaks or totals.
- Activity rows are written in the same transaction as the challenge completion or quiz
  submission. Progress cannot silently miss an activity that was actually completed.
- `activity_date` is the user's calendar date in their preferences timezone at completion time,
  stored as a `DATE` at UTC midnight. `completed_at` remains a UTC timestamp. Streak "today" is
  evaluated in the user's timezone when read, so a completion near midnight lands on the right day.
- A day without activity does not break the current streak until it ends: if there is no activity
  today yet, the streak is computed ending yesterday. Weeks start on Monday. Longest streak is
  the maximum run of consecutive distinct activity dates.
- Progress endpoints (`/progress/overview`, `/progress/history`, `/progress/streak`) require
  authentication and are scoped to the authenticated user. Overview includes lifetime totals,
  a quiz average percentage, and week/month summaries; history is paginated and resolves the
  challenge or insight title from the referenced attempt.
- Daily insights are now generated by the AI provider instead of GitHub: the OpenRouter adapter
  drafts one lesson per content date using a strict Zod schema, a fixed set of category slugs, and
  the recent insight titles to avoid repeats. Generated insights use
  `source_key = ai-daily:YYYY-MM-DD`, reading time is derived from the text rather than trusted to
  the model, and `source_url` stays null unless a source is supplied. The GitHub client, the
  README-based builder, and their `GITHUB_API_URL`/`GITHUB_TOKEN` configuration were removed.

Additional Phase 7 decisions:

- Admin content management is out of scope: TechDaily has no admin access. AI content is
  validated and published automatically, and Phase 9 (Admin Content Management) was dropped.
- Every AI generation attempt is recorded in `content_generation_runs` with provider, prompt
  version, status, optional content date/reference, and the error message. This replaces the
  admin dashboard as the way to inspect generation health.
- Generation is retried at most once before failing. A retry covers transient provider errors
  and invalid or duplicate output, since a second completion may be valid.
- Titles are compared after normalization (case and punctuation), so a near-identical topic is
  rejected instead of published.
- Instead of a seeded fallback library, daily content serves the most recently published
  challenge/insight when generation fails, so a provider outage never leaves an empty day.
- The Android bottom navigation keeps its five destinations; progress is reached from Home and
  Profile, and the full activity history from the progress screen.

Additional Phase 8 decisions:

- Reminders are local (WorkManager + a notification channel) rather than push notifications. This
  resolves open decision 4 for the MVP: FCM would require a Firebase project, device-token
  registration, and push credentials for no benefit when the reminder is a fixed daily nudge. The
  backend stays the source of truth for reminder preferences; the Android client mirrors them into
  `SharedPreferences` and a chained one-time WorkManager request that recomputes the next instant
  from the user's timezone (so DST and clock changes are handled). Push can be added later without
  changing the stored preferences.
- `CONTENT_PUBLISH_TIME` is the time the scheduled worker runs, in `CONTENT_TIMEZONE`. The API
  keeps calendar-date semantics: content for a date is served as soon as it is published, and
  lazy generation in `GET /daily-content/today` remains a safety net. Running the job before the
  publish time is harmless because publishing is idempotent.
- The publishing worker is both a one-shot entry point (`npm run job:daily-content`, for cron or a
  platform scheduler) and a long-running scheduler (`npm run job:scheduler`, for hosts without
  cron). `--date=YYYY-MM-DD` allows a deliberate backfill.
- A day is published only when both the challenge and the insight exist. The `daily_contents` row
  is upserted on its unique `content_date`, and an already published day is never downgraded when a
  later retry fails. Failed days are recorded with status `FAILED` and the job exits non-zero.
- The worker also pre-warms the Hacker News snapshot for the same content date. News failures are
  logged and never block the daily challenge or insight.
- Monitoring uses structured JSON log lines from the jobs plus the existing
  `content_generation_runs` audit rows; there is no admin dashboard to inspect.
- Reminders were removed on 2026-12-20 (product decision). The Android WorkManager chain, the
  notification channel and permission handling, the `reminderEnabled`/`reminderTime` preferences
  (API fields and both database schemas), and the WorkManager dependency were deleted. Content
  scheduling and progress tracking are unaffected.

Post-Phase 8 enhancement: sandboxed code execution (product decision, 2026-12-19):

- The product owner decided to include code execution, reversing the earlier first-release
  exclusion. The rule that submitted code never runs inside the Express process still holds.
- Execution goes through a `CodeExecutionProvider` adapter. Judge0 CE is the default because
  Piston's public API became whitelist-only in 2026; the Piston adapter remains for self-hosted
  deployments. The provider is selected with `CODE_EXECUTION_PROVIDER`.
- `POST /api/v1/code-execution` requires authentication, validates `{ languageId, code, stdin? }`
  with Zod (code capped at 20 KB, stdin at 2 KB), and is rate limited. Languages are resolved from
  the database, and SQL (or any language without a sandbox runtime) returns
  `LANGUAGE_NOT_EXECUTABLE`.
- Timeouts come from `CODE_EXECUTION_RUN_TIMEOUT_MS` and `CODE_EXECUTION_COMPILE_TIMEOUT_MS`; the
  sandbox enforces them, and the HTTP client aborts if it waits too long. Provider failures map to
  a retryable `503 CODE_EXECUTION_UNAVAILABLE`.
- The Android challenge screen has a "Run code" action. Its Output container shows stdout,
  stderr, compiler output, exit code, sandbox status, and timeout state. The AI review remains a
  separate flow (verdict dialog, attempt status, green editor border).
- Sending code to a hosted sandbox is a third-party data flow. The public Judge0 CE instance is
  intended for development and evaluation; production should use a self-hosted or contracted
  sandbox before relying on it.

Additional Phase 10 decisions:

- `prisma/schema.prisma` stays the single source of truth for the data model with the MySQL
  provider for local development. `scripts/postgres-schema.mjs` generates the PostgreSQL variant
  (datasource only, including Neon's `directUrl`), and the PostgreSQL migration history lives in
  `prisma/postgres/migrations` with a committed baseline. The generated schema is git-ignored so
  the two model definitions cannot drift.
- `DATABASE_URL` is the pooled Neon connection used by the API; `DIRECT_URL` is the direct
  connection used only by Prisma migrations. Production builds generate the Prisma client from
  the PostgreSQL schema, because the generated client embeds the datasource provider.
- `NODE_ENV=production` validates required configuration at startup (`DATABASE_URL`, both JWT
  secrets, each at least 32 characters) instead of failing later at the first request.
- `GET /health/ready` pings the database and returns 503 when it is unavailable; `GET /health`
  stays a pure liveness check.
- CORS is only enabled for explicit `CORS_ORIGINS`. Native Android clients send no Origin, so
  production sends no CORS headers unless a browser client is added. `TRUST_PROXY` configures
  the proxy hop count so rate limiting sees the real client IP.
- One Docker image serves the API, the daily worker, and the scheduler by overriding the
  command. The worker and the scheduler are alternatives, not both.
- Android release signing reads `apps/android/keystore.properties` (git-ignored); without it the
  release build is unsigned. The release API URL and version come from Gradle properties so a
  build never ships a localhost URL by accident.
- Phase 10 is not marked complete until deployment and device acceptance tests are done; the
  repository configuration alone does not satisfy its exit criteria.

Do not silently make major product or data-model decisions. Record the decision and its rationale in this document.

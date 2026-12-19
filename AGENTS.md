# AGENTS.md — TechDaily Development Instructions

These instructions apply to AI coding agents and human contributors working on TechDaily.

## 1. Project Context

TechDaily is a daily programming-practice and technology-knowledge native Android application.

Its four product pillars are:
1. Daily manual coding challenge.
2. Daily technology/software-engineering insight.
3. Short quiz related to the daily insight.
4. Personal learning progress and history.

The product is not a course platform, certification system, coding competition, or social network.

## 2. Confirmed Technology Stack

### Android
- Native Android, written in Java (no Kotlin, no cross-platform frameworks)
- Android Studio, Gradle, Android SDK
- XML layouts with ViewBinding and Material Components
- Jetpack Navigation component
- MVVM with Jetpack ViewModel and LiveData
- Retrofit + OkHttp + Gson for networking
- EncryptedSharedPreferences for token storage
- JUnit, Mockito, and Espresso for testing
- iOS is out of scope; the backend API remains platform-neutral

### Backend
- Node.js
- Express.js
- TypeScript
- Prisma ORM
- Zod validation

### Databases
- Local development: MySQL
- Production: Neon PostgreSQL

### AI
- AI provider integration behind an interface.
- Gemini may be used as the initial provider.
- AI-generated content must be validated and reviewed before publication.

Do not silently replace these technologies. If a change is necessary, explain the trade-offs and request approval before making a broad architectural change.

## 3. General Working Rules

- Read `README.md`, `Architecture.md`, and `Skills.md` before implementing a new feature.
- Inspect the existing codebase before editing files.
- Follow the existing architecture and naming conventions.
- Implement one feature or a clearly bounded task at a time.
- Prefer small, reviewable changes over large rewrites.
- Do not replace working code merely to impose a personal preference.
- Do not invent requirements that are not in the product documents.
- If a requirement is ambiguous and materially affects architecture or data, ask one focused question before proceeding.
- Explain assumptions when a small decision can safely be made.
- Update relevant documentation when architecture, behavior, environment variables, or setup steps change.
- Do not mark a phase complete until its exit criteria and tests pass.

## 4. Code Quality

- Backend: use TypeScript strict mode. Avoid `any`; use `unknown` and narrow types when necessary.
- Android: use Java with `@NonNull`/`@Nullable` annotations, avoid raw types, and prefer immutable models. Do not swallow exceptions.
- Prefer clear names over clever abbreviations.
- Keep functions focused and reasonably small.
- Avoid duplicated business rules.
- Avoid unnecessary abstractions, generic frameworks, and premature optimization.
- Handle errors explicitly.
- Avoid deeply nested conditionals when guard clauses improve clarity.
- Do not suppress compiler, Android Lint, or ESLint/TypeScript errors without a clear reason.
- Do not leave placeholder implementations, fake success responses, or TODOs presented as finished functionality.
- Do not add dependencies without explaining why they are needed.

## 5. Separation of Concerns

### Android application

Use a package-by-feature layout under the application package (for example `com.techdaily.app`):

- `ui/` contains Activities, Fragments, adapters, and feature-specific UI (grouped by feature: `auth`, `home`, `challenges`, `insights`, `quizzes`, `progress`, `bookmarks`, `profile`).
- `viewmodel/` (or the feature package) contains ViewModels that expose UI state through LiveData.
- `data/repository/` contains repositories that coordinate remote and local data sources.
- `data/remote/` contains Retrofit interfaces, DTOs, and the OkHttp client configuration.
- `data/local/` contains secure token storage and, if needed later, a local cache.
- `model/` contains domain/UI models.
- `di/` contains dependency wiring (manual or a DI library, if one is justified).
- `util/` contains small pure utility classes.
- `res/` contains layouts, strings, colors, themes, dimensions, and drawables.

Android rules:
- Activities and Fragments only render UI and forward user events; they do not contain business logic or raw HTTP calls.
- ViewModels must not hold references to `Context`, `Activity`, `Fragment`, or `View` objects.
- Network and disk work must never run on the main thread.
- Do not hardcode user-visible strings, colors, or dimensions; use resources so the UI is localizable and themeable.
- Do not put business rules in adapters or custom views.

### Backend application

- `routes/` registers endpoint paths and middleware.
- `controllers/` handles HTTP request/response concerns.
- `services/` contains application use cases and business rules.
- `repositories/` contains Prisma database access.
- `schemas/` validates incoming and outgoing data.
- `types/` contains feature-specific types.
- `integrations/` contains external provider adapters.
- `jobs/` contains scheduled/background processes.
- `middleware/` contains cross-cutting HTTP concerns.

Backend rules:
- Controllers must not contain Prisma queries.
- Services must not depend on Express `Request` or `Response`.
- Repositories must not make product decisions.
- AI provider calls must not be made directly from controllers.
- Keep each module cohesive.
- Do not create folders that contain unrelated files.
- An `interfaces` or `contracts` folder is only for actual interfaces/contracts, never implementation logic.

## 6. Database Rules

- Use Prisma for application database access.
- Local development uses MySQL.
- Production uses Neon PostgreSQL.
- Keep the schema compatible with both providers where possible.
- Prisma migration SQL is provider-specific. Never assume a MySQL migration can be applied to PostgreSQL.
- Maintain a deliberate and documented migration workflow for each provider.
- Test important schema changes against both database engines before production release.
- Never commit `.env` files or database credentials.
- Use transactions for multi-step writes that must succeed or fail together.
- Add indexes and constraints based on real query patterns and data integrity requirements.
- Scope user-owned queries by the authenticated user's ID.
- Store timestamps in UTC and handle daily activity dates with an explicit timezone policy.
- Do not use raw SQL unless Prisma cannot express the requirement cleanly; document and test provider-specific SQL separately.

## 7. API Rules

- Use `/api/v1` as the API prefix.
- Use REST conventions and consistent response structures.
- Validate body, params, and query input with Zod.
- Use appropriate HTTP status codes.
- Never trust user IDs supplied by the client for ownership checks.
- Use authenticated identity from verified server-side middleware.
- Do not return password hashes, secrets, internal stack traces, or quiz answer keys before submission.
- Add pagination to endpoints that can return growing histories or collections.
- Keep API contracts and OpenAPI documentation aligned with implementation.

## 8. Authentication and Security

- Hash passwords using a suitable password-hashing algorithm such as Argon2id or bcrypt.
- Never store plaintext passwords.
- Keep access tokens short-lived and implement refresh/revocation behavior deliberately.
- Store tokens on Android using EncryptedSharedPreferences (Android Keystore-backed) or an equivalent secure mechanism; never in plain `SharedPreferences`, logs, or files.
- Disable cleartext traffic in release builds; use HTTPS only. Enable code shrinking/obfuscation (R8) for release builds.
- Never commit signing keystores or their passwords.
- Keep AI keys and JWT secrets on the backend only.
- Use server-side role checks for admin endpoints.
- Apply rate limiting to authentication and sensitive operations.
- Configure CORS for known client origins.
- Use Helmet and production HTTPS.
- Avoid logging credentials, tokens, or private user content.
- Do not execute user-submitted code in the Express process.

## 9. AI Content Rules

- AI output is untrusted input.
- Define typed output schemas and validate all generated content with Zod.
- Keep prompts versioned and maintainable.
- Separate prompt construction, provider communication, parsing, validation, and persistence.
- Use an AI-provider interface so the application is not tightly coupled to one vendor.
- Handle provider timeouts, rate limits, malformed output, and transient failures.
- Use bounded retries and record generation status.
- Make scheduled generation idempotent.
- Never publish incomplete or invalid content.
- Do not generate content independently for every app user.
- Preserve a reviewed fallback content set.
- Do not claim a coding solution is correct unless it has actually been executed or otherwise validated.
- Human review is required according to the content approval policy in `Architecture.md`.

## 10. Manual Coding Challenge Rules

Submitted code is executed only in the isolated sandbox service described in `Architecture.md`, never inside the API process.

- Users write and save their own solutions.
- Hints are optional and should not immediately reveal the full solution.
- Reference solutions require an intentional reveal action.
- Keep challenge descriptions, examples, requirements, and reference solutions consistent.
- Support language-specific starter/reference code where appropriate.
- Do not add unsafe `eval` behavior or run submitted code in the Express process.
- Completion is a user-declared state, not proof that code passed tests.

## 11. Quiz Rules

- Quiz questions must relate to the corresponding daily insight.
- Use 3–5 questions for the initial product.
- Do not send `isCorrect` flags in the quiz-delivery response.
- Evaluate answers on the backend.
- Return explanations after submission.
- Prevent duplicate responses for the same question within one attempt.
- Preserve submitted results for progress history.

## 12. UI and UX Rules

- Keep the interface focused and Android-first, following Material Design guidelines.
- Prioritize readability and clear hierarchy.
- Provide loading, empty, error, and success states.
- Keep daily activities easy to discover.
- Avoid excessive gamification, badges, confetti, and competitive UI.
- Use accessible touch targets (at least 48dp), content descriptions, and readable contrast.
- Handle configuration changes (rotation, dark mode) and process death without losing in-progress user input such as a coding solution draft.
- Reuse design tokens and shared components.
- Avoid creating a new component for a one-off element unless it improves clarity or reuse.
- Do not make a screen depend on hardcoded sample data after its API integration is complete.

## 13. Testing Requirements

Before declaring work complete:
- Backend: run TypeScript type checking, linting, formatting checks, unit tests, and API/integration tests.
- Android: run `./gradlew lint`, `./gradlew testDebugUnitTest`, and relevant instrumented/Espresso tests (`./gradlew connectedDebugAndroidTest`) on an emulator or device.
- Confirm the Android app builds (`./gradlew assembleDebug`).
- Test authorization and ownership boundaries.
- Test loading, empty, and error UI states in the Android app.
- Test database changes against the intended provider.
- Report exactly which checks passed and which were not run.

Never claim tests passed if they were not executed.

## 14. Git and File Editing

- Do not overwrite unrelated user changes.
- Inspect `git status` before broad edits.
- Keep changes scoped to the requested feature.
- Do not delete files or rewrite project configuration without understanding their purpose.
- Do not commit secrets, generated build artifacts, or local database files.
- Use descriptive commit messages if asked to commit.
- Preserve existing file naming conventions unless there is a clear migration plan.

## 15. Phase-Based Development

Follow the phases in `Architecture.md`:

1. Project Foundation and Architecture
2. Authentication and User Preferences
3. Daily Coding Challenges
4. Daily Tech Insights
5. Daily Knowledge Quizzes
6. Learning Progress and Activity History
7. AI Content Generation
8. Scheduling, Publishing, and Reminders
9. Admin Content Management
10. Quality Assurance and Deployment

At the beginning of a phase:
- Read its scope and exit criteria.
- Inspect what has already been implemented.
- Identify dependencies and affected modules.
- Propose a short implementation plan.

At the end of a phase:
- Run relevant checks.
- Fix regressions introduced by the work.
- Update documentation.
- Mark the phase complete in `README.md` and `Architecture.md` as soon as its tasks and checks are done; never leave a completed phase marked as pending.
- Summarize files changed, behavior delivered, tests run, and remaining issues.
- Do not start the next phase unless requested or explicitly included in the task.

## 16. Required Response Format for Coding Tasks

When reporting implementation work, include:

1. **Implemented:** what changed.
2. **Files changed:** important paths.
3. **How it works:** concise implementation explanation.
4. **Validation:** type checks, Gradle build, lint, tests, and manual checks (emulator/device) actually performed.
5. **Remaining work:** known limitations or next step.
6. **External provider setup (user handoff):** integrating an external API or service into the codebase remains the agent's responsibility. The user's responsibility is only what the agent cannot do: create the provider project/account, generate the API key or credential, and put the real values into `.env` or another local credential file. After implementing the feature, explain:
   - which provider/API is required and what it is used for;
   - where to obtain the credentials (provider console/dashboard URL);
   - which credential values are needed and the exact environment variable names to add to `.env` (keep placeholders only in `.env.example`, never real values);
   - any client-side configuration file or build field (for example `google-services.json` or a `BuildConfig` value) and where it belongs;
   - a short step-by-step guide for wiring everything in.

   The agent still does all the code-side work: the provider adapter/client, reading configuration from the environment, validation with a clear startup or runtime error when a credential is missing, wiring into the feature, error/timeout handling, and tests with mocked responses. Only the account creation, key generation, and secret entry are left to the user.

   Example: after implementing notifications with FCM, the agent integrates the FCM client and server code and documents the setup; the user creates the Firebase project, registers the Android app, downloads `google-services.json` into the app module, and adds the server-side FCM credentials to `.env`.

   Never ask the user to paste secrets into chat, never commit credentials, and never fabricate real keys. Make the code work once the credentials are supplied, and state clearly what remains blocked until then.

Be direct. Do not claim a feature is production-ready without evidence.

## 17. Device Workflow and Manual Testing

- Always target the physical Android device over **wireless debugging** (`adb pair <ip>:<port> <code>`, then `adb connect <ip>:<port>`). Do not require a USB cable or an emulator unless the user explicitly asks for one.
- Reconnect with `adb connect` when the device drops, and re-run `adb reverse tcp:3000 tcp:3000` whenever the app must reach the local API.
- The **user performs manual testing** on the device. Do not drive the UI with adb input automation (taps, text entry, navigation) for feature verification unless the user explicitly asks.
- After installing a build, hand the device over, state briefly what to test, and wait for the user's findings before making further device changes.
- Automated checks (Gradle build, lint, unit/instrumented tests) remain the agent's responsibility and must be reported honestly, separately from the user's manual testing.

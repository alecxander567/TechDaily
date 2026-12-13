# Skills.md — TechDaily Project Knowledge and Implementation Skills

This document describes the project-specific skills, conventions, and technical knowledge expected when building TechDaily. It is a practical reference, not a course syllabus.

## 1. Project Engineering Principles

### 1.1 Feature-oriented development
Build one vertical feature at a time: data model, API, UI, tests, and documentation. Avoid implementing disconnected layers that cannot be exercised.

### 1.2 Separation of concerns
Keep presentation, business rules, persistence, and external integrations independent. Prefer clear module boundaries over giant files or overly abstract frameworks.

### 1.3 Type safety
Use TypeScript strict mode in the backend and Java null-safety annotations in the Android app. Validate data at runtime because static types do not validate network responses or AI-generated JSON.

### 1.4 Provider independence
Keep AI provider-specific code behind an adapter. Keep database access behind repositories and Prisma.

### 1.5 Reliability first
Daily content is a core product dependency. Use scheduled generation, validation, review, idempotency, fallback content, and observable failures.

## 2. Android Development Skills

### Native Android with Java
Expected knowledge:
- Java fundamentals (generics, collections, lambdas, interfaces, concurrency, immutability).
- Android app components: Activities, Fragments, and their lifecycles.
- XML layouts, ConstraintLayout, RecyclerView, and Material Components.
- ViewBinding.
- Jetpack Navigation component (nav graph, Safe Args).
- MVVM with ViewModel and LiveData.
- Configuration changes, saved instance state, and process death.
- Threading: keeping network and disk work off the main thread (executors, Retrofit async calls).
- Retrofit, OkHttp interceptors, and Gson serialization.
- Secure token storage with EncryptedSharedPreferences / Android Keystore.
- Runtime permissions (for example `POST_NOTIFICATIONS` on Android 13+).
- Gradle build configuration, build types, and product flavors.
- Android Emulator and `adb` workflow.
- Network security configuration (cleartext allowed only in debug builds).
- Release signing, R8 shrinking, and Google Play App Bundle (AAB) publishing.

Implementation guidance:
- Keep Activities and Fragments thin; put presentation logic in ViewModels.
- Use a single-activity architecture with Fragments and the Navigation component unless there is a clear reason not to.
- Use reusable layouts and custom views for repeated UI patterns.
- Separate feature screens from API/repository code.
- Handle loading, empty, error, and success states through an explicit UI state model exposed by the ViewModel.
- Never block the main thread; avoid leaking `Context` or `View` references into ViewModels or long-lived objects.
- Use string, color, and dimension resources instead of hardcoded values.
- Handle offline and slow-network conditions with clear error states and retry actions.
- Choose `minSdk` deliberately in Phase 1 and verify AndroidX/Jetpack library compatibility before adding dependencies.
- Test on a physical Android device and on at least two emulator API levels (the `minSdk` and the latest stable).
- Persist in-progress coding solutions so they survive rotation, backgrounding, and process death.

### Java in the Android client
- Model API responses and request payloads as DTO classes; map them to domain/UI models in the repository layer.
- Annotate with `@NonNull` / `@Nullable` and avoid returning `null` collections.
- Prefer immutable models (final fields) where practical.
- Treat API data as untrusted: handle missing fields and unexpected values safely.
- Keep model classes organized by feature.
- Avoid static references to Android context objects.

## 3. Backend Development Skills

### Node.js + Express.js
Expected knowledge:
- Express routing and middleware.
- Async request handling.
- Centralized error handling.
- Authentication middleware.
- Request validation.
- REST API design.
- Environment configuration.
- Logging and graceful shutdown.

Implementation guidance:
- Keep `app.ts` responsible for configuring middleware and routes.
- Keep `server.ts` responsible for starting and stopping the HTTP server.
- Use a centralized error handler.
- Avoid business logic inside route definitions.
- Do not expose internal exception details in production responses.
- Configure health and readiness endpoints.

### Backend TypeScript
- Use strict compiler options.
- Type service inputs and outputs.
- Use `unknown` for untrusted values.
- Avoid broad type assertions.
- Keep domain types separate from Express request types.
- Validate runtime data with Zod.

### REST API design
- Use nouns for resources and standard HTTP methods.
- Version endpoints under `/api/v1`.
- Use consistent error response shapes.
- Apply pagination to history endpoints.
- Use appropriate status codes.
- Keep OpenAPI documentation synchronized.
- Enforce ownership on every user-specific resource.

Suggested error shape:

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "The submitted data is invalid",
    "details": []
  }
}
```

Do not expose stack traces or internal database messages to clients.

## 4. Database and Prisma Skills

### MySQL local development
- Install and run a local MySQL server.
- Create a dedicated development database and user.
- Configure a local `DATABASE_URL`.
- Use Prisma Client for data access.
- Test migrations and constraints locally.

### Neon PostgreSQL production
- Configure a Neon PostgreSQL database.
- Use the production connection string only in deployment secrets.
- Test schema and query behavior against PostgreSQL before release.
- Understand pooled versus direct connection strings and use the appropriate connection string for the application and migration workflow.

### Cross-provider Prisma discipline
Prisma supports MySQL and PostgreSQL, but migration SQL is provider-specific.

- Do not apply MySQL-generated migration SQL to PostgreSQL.
- Maintain separate migration histories/configurations or use a carefully documented schema deployment process.
- Keep model fields and constraints portable.
- Test unique constraints, relations, JSON usage, date/time behavior, and transactions on both providers.
- Avoid provider-specific raw SQL unless isolated and tested.
- Document any unavoidable difference.

### Data modeling
Important concepts:
- Primary and foreign keys.
- One-to-one and one-to-many relationships.
- Unique constraints.
- Composite indexes.
- Transactions.
- Referential actions.
- UTC timestamps and timezone-aware business dates.
- Pagination and query performance.

TechDaily-specific rules:
- Separate challenge definitions from user attempts.
- Separate insights from quiz attempts.
- Store quiz responses for review.
- Do not expose answer keys before submission.
- Use user ownership checks for private records.
- Make daily content creation idempotent.

## 5. Authentication and Application Security

Expected knowledge:
- Password hashing with Argon2id or bcrypt.
- Access-token and refresh-token lifecycle.
- JWT verification.
- Secure Android token storage (EncryptedSharedPreferences / Keystore).
- Role-based authorization.
- Rate limiting.
- CORS and Helmet.
- Input validation.
- Secret management.
- HTTPS and safe logging.

Important distinction:
Authentication answers **who is the user?** Authorization answers **what is the user allowed to access?** Both must be implemented on the server.

Never:
- Store plaintext passwords.
- Put AI provider keys in the Android app.
- Trust a client-supplied user ID for ownership.
- Return private records without ownership checks.
- Execute arbitrary user code in the API server.

## 6. AI Engineering Skills

### Provider adapter
Use an interface so content-generation logic does not depend directly on a vendor SDK.

Example conceptual contract:

```ts
export interface AIContentProvider {
  generateStructuredContent<T>(
    prompt: string,
    schemaDescription: string
  ): Promise<T>;
}
```

The concrete provider must still parse and validate the returned value. A generic TypeScript type does not guarantee that the AI returned valid JSON.

### Prompt design
Prompts should specify:
- Audience and assumed knowledge.
- Topic and category.
- Learning objective.
- Required content structure.
- Difficulty.
- Tone and length.
- Prohibited or out-of-scope content.
- Output schema requirements.

### Structured output validation
Use Zod to validate:
- Required fields.
- String length limits.
- Valid difficulty/category values.
- Number of quiz questions.
- Number of answer options.
- Exactly one correct answer per multiple-choice question.
- Non-empty explanations.
- Challenge example and reference-solution consistency.
- Supported programming language identifiers.

### Content quality
AI-generated content must be checked for:
- Technical correctness.
- Clear and age-appropriate language.
- Duplicate or near-duplicate topics.
- Ambiguous quiz questions.
- Incorrect answer keys.
- Broken or misleading code examples.
- Inconsistent difficulty.
- Unsupported claims.

AI output should enter a draft/review workflow. Do not publish unvalidated content.

### Reliability and cost
- Generate content ahead of time.
- Avoid one generation call per user.
- Use bounded retries with backoff.
- Handle timeouts and rate limits.
- Store provider/model/prompt version and generation status.
- Keep reviewed fallback content.
- Track token usage and cost where the provider exposes it.
- Never log API keys or private user data.

## 7. Scheduling and Daily Content Skills

Expected knowledge:
- Cron or platform scheduled jobs.
- Idempotent background work.
- Retry behavior.
- Timezone handling.
- Job status tracking.
- Safe publication transitions.

TechDaily requirements:
- Generate content ahead of publication.
- Publish only complete and approved content.
- Prevent duplicate daily content.
- Use a clearly defined content timezone.
- Do not let a failed job remove already published content.
- Keep a fallback content set.
- Ensure the worker can be safely restarted.

A scheduled job should be safe to run more than once for the same target date.

## 8. Testing Skills

### Backend
- Unit test service rules.
- Test controllers and endpoints with Supertest.
- Test validation failures.
- Test authentication and role checks.
- Test user ownership boundaries.
- Test repository behavior against MySQL.
- Run compatibility checks against PostgreSQL before production.

### Android
- Unit test ViewModels and repositories with JUnit and Mockito (use `InstantTaskExecutorRule` for LiveData).
- Mock API responses with MockWebServer or mocked Retrofit services.
- Test UI flows, navigation, and screen states with Espresso (and Fragment testing APIs).
- Test form validation.
- Test token/session behavior, including expired access tokens and refresh handling.
- Test offline and server-error states.
- Test rotation and process-death restoration for the solution editor.
- Run Android Lint and fix relevant warnings.

### Critical TechDaily test cases
- Users cannot read another user's coding attempt.
- Users cannot read another user's quiz history.
- Quiz answer keys are hidden before submission.
- Repeated content-generation job runs do not duplicate content.
- Invalid AI output cannot be published.
- A provider outage does not break today's published content.
- Streak calculations handle timezone/date boundaries.
- A saved solution remains available after app restart, rotation, and process death.

## 9. Product-Specific Content Skills

### Coding challenge authoring
A good daily problem should include:
1. Clear title.
2. Difficulty.
3. Problem statement.
4. Input and output expectations.
5. Examples.
6. Constraints or requirements.
7. Optional progressive hints.
8. Reference solution per supported language where practical.
9. Explanation of the approach.
10. Common mistakes or edge cases.

Keep the initial challenge set practical and approachable. Avoid turning every problem into a data-structures competition.

### Technology insight authoring
A good insight should include:
1. Topic title.
2. Category.
3. Short introduction.
4. Main explanation.
5. Practical example.
6. Real-world application.
7. Key takeaway.
8. Estimated reading time.
9. References/sources when factual claims need verification.

Avoid unexplained jargon. Define important terms and distinguish established facts from emerging or uncertain claims.

### Quiz authoring
- Create 3–5 questions for the initial experience.
- Test understanding, not just memorization.
- Use plausible distractors.
- Avoid ambiguous wording.
- Include one correct answer per multiple-choice question.
- Explain why the correct answer is correct.
- Where useful, explain why common distractors are wrong.

## 10. Documentation and Collaboration

Keep these documents current:
- `Architecture.md`: system design, data model, API, phases, decisions.
- `AGENTS.md`: contributor and AI-agent behavior rules.
- `Skills.md`: project-specific technical guidance.
- `README.md`: setup, scripts, environment, and product overview.

When a decision changes:
1. Explain the reason.
2. Identify affected modules and documents.
3. Update the relevant documentation.
4. Update tests and implementation.
5. Record migration or rollout implications.

## 11. Definition of Done

A task is complete when:
- It satisfies the requested behavior.
- It follows the architecture and code conventions.
- It validates external/client input.
- It handles expected failures.
- It includes relevant tests.
- Type checking and linting pass.
- Documentation is updated where needed.
- The implementation summary accurately reports what was and was not tested.

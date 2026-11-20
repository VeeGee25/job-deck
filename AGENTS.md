# Job Deck development guide

These instructions apply to the entire repository.

## Product and security rules

- Job Deck is a personal job-application productivity tool. Keep user data local unless a feature explicitly and transparently requires a backend.
- Never hardcode personal information, API keys, tokens, credentials, or private service endpoints.
- AI requests must use an authenticated secure boundary. The approved Sign in with ChatGPT public-client flow may call the official OpenAI Responses API directly with user-delegated OAuth; all other provider integrations require a secure backend. The Android app must never contain a model-provider secret.
- Store OAuth credentials with Android Keystore encryption, exclude them from backup, and never log authorization URLs, tokens, prompts, generated content, or clipboard text.
- Do not add Retrofit, OkHttp, ML Kit, or another library until implemented behavior needs it.
- Preserve clipboard contents only through the Android clipboard; do not log copied text.

## Architecture

- Use MVVM with unidirectional data flow: immutable UI state down, user events up.
- Compose functions render state and report events. Business logic and persistence belong outside composables.
- ViewModels may depend on repository interfaces, not Room DAOs or Android UI objects.
- Repository implementations own data-source coordination. Room DAOs expose suspend writes and `Flow` reads.
- Keep Android framework side effects at appropriate boundaries. Clipboard actions currently belong to the route-level UI.
- Use Hilt constructor injection by default and module providers only for objects that cannot be constructor-injected.
- Continue the current feature-oriented package layout. Extract Gradle feature modules only when build isolation or team ownership provides a clear benefit.

## Kotlin and Compose conventions

- Follow official Kotlin formatting and prefer immutable `val`, data classes, sealed types, and expression bodies when they improve clarity.
- Use coroutines for asynchronous work and expose observable state as `StateFlow` or `Flow`.
- Collect flows with lifecycle-aware Compose APIs.
- Keep screens stateless where practical; route composables may obtain ViewModels and perform platform side effects.
- Use Material 3 and tokens from `ui/theme`. Do not scatter feature-specific hardcoded colors, shapes, or typography.
- Reuse or extend `ui/components` before creating duplicate controls.
- Provide content descriptions for actionable icons. Decorative icons may use `null`.
- Support light and dark themes, system insets, keyboard insets, and reasonably sized touch targets.

## Data and migrations

- Treat persisted Room schemas as an API. Increment the database version for schema changes and provide explicit migrations.
- Keep generated Room schemas under `app/schemas` and add migration tests for every version transition.
- Avoid destructive migration fallback in production.
- DataStore is for small preferences, not relational or large user content.

## Testing and delivery

- Add unit tests for ViewModels and repositories when behavior changes.
- Add DAO tests for queries/migrations and Compose tests for critical user journeys.
- Run `./gradlew build` (or `.\\gradlew.bat build` on Windows) before handoff and resolve lint failures rather than introducing a baseline for new code.
- Keep dependency versions in the version catalog and use stable, mutually compatible releases.
- Do not commit `local.properties`, credentials, generated build output, or IDE-specific user state.

## Completed scope

- Compose/Material 3 foundation and reusable design system
- Official Job Deck launcher icon and wordmark assets under `branding/`
- Light/dark theme persistence
- Navigation shell with three persistent bottom destinations
- Hilt, Room, DataStore, coroutines, and Flow foundation
- Full local Links CRUD, search, favorites, clipboard copy, and visual feedback
- Premium minimalist AI Agent, Links, and Profile screens
- Multiple local résumé versions, default selection, manual editing, and CRUD
- On-device PDF/image OCR and plain-text résumé import
- Room schema 1→2 migration plus migration and DAO instrumentation tests
- Sign in with ChatGPT public OAuth client using PKCE, loopback callback, ID-token verification, encrypted token storage, refresh, and revocation
- Account-specific model discovery and streamed Responses API cover-letter generation
- Per-model reasoning-level selection for Responses API generation
- Per-letter company context, editable résumé-suggested closing names, and opt-in portfolio selection from Links
- Automatic default-résumé grounding and local cover-letter history
- Room schema 2→3 migration plus generated-content DAO and migration tests

## Remaining roadmap

- Additional AI workflows such as application-question answers and interview preparation
- Multi-account ChatGPT account picker and richer session recovery UX
- Richer structured résumé parsing and application-specific defaults
- Network/cache error models and observability without sensitive-data logging
- Automated test coverage, accessibility/localization review, adaptive layouts, and release configuration

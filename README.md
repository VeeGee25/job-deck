# Job Deck

Job Deck is a local-first Android job-application assistant built with Kotlin and Jetpack Compose. It keeps résumé, saved-link, and generated-content data on the device while providing an optional, user-authorized ChatGPT workflow.

## Current features

- Material 3 Compose interface with persistent AI Agent, Links, and Profile navigation
- Official Job Deck adaptive launcher icon, monochrome icon, and in-app wordmark
- Light/dark theme preference through DataStore
- Local Links CRUD, search, favorites, one-tap clipboard copy, and snackbar feedback
- Multiple local résumé versions with import, editing, and default selection
- PDF/image OCR with on-device Google ML Kit plus plain-text import
- Automatic use of the local default résumé as the factual basis for cover letters
- Per-letter company context, editable résumé-suggested closing name, and optional portfolio selection from Links
- “Continue with ChatGPT” OAuth public-client flow—no API key or client secret in the app
- PKCE, per-attempt state/nonce, loopback callback, signed ID-token validation, refresh, and revocation
- Android Keystore-encrypted session storage excluded from backup
- Account-specific model discovery and streamed cover-letter generation
- Per-model reasoning-level selection with Automatic, Low, Medium, and High options
- Local, searchable, favorite-able generated-content history with clipboard copy
- Room schema migrations 1→2→3→4 and DAO/migration instrumentation tests

Job Deck does not read ChatGPT conversations. When the user creates a cover letter, the job posting and local default résumé are sent as the request context. Responses requests use `store: false`.

## Architecture

The app uses a single Gradle application module with feature-oriented packages and MVVM/unidirectional data flow.

```text
com.jobdeck.app/
|-- core/
|   |-- ai/           OAuth, encrypted session, model catalog, Responses streaming
|   |-- data/         Repository interfaces/implementations and DataStore settings
|   |-- database/     Room entities, DAOs, and database
|   `-- document/     Local résumé extraction
|-- di/               Hilt repository, database, and network providers
|-- feature/
|   |-- agent/        Résumé-grounded cover-letter workflow
|   |-- history/      Generated-content history
|   |-- profile/      ChatGPT account, résumé access, and preferences
|   |-- quickcopy/    Saved Links
|   `-- resume/       Résumé library/import
`-- ui/               App navigation, reusable components, and theme
```

Compose routes own browser and clipboard side effects. ViewModels depend on repository interfaces. Room is the source of truth for user content, while protected OAuth credentials are encrypted with an Android Keystore AES-GCM key.

## Technology baseline

- AGP 9.4.1, Gradle 9.6, Kotlin 2.2.10, Java 17
- compileSdk/targetSdk 37; minSdk 26
- Compose BOM 2026.09.00, Material 3, Navigation Compose 2.10.2
- Room 2.8.5, DataStore 1.2.0, Hilt 2.59.2, KSP 2.3.6
- Retrofit 2.11.0 and OkHttp 4.12.0
- Google ML Kit Text Recognition 16.0.1

Versions are centralized in `gradle/libs.versions.toml`. Room schemas are exported under `app/schemas`.

## Run

1. Open this repository root in Android Studio.
2. Let Gradle sync finish and select the `app` run configuration.
3. Start an API 26+ emulator or connect an Android device with USB debugging enabled.
4. Click Run, or build from PowerShell with Android Studio’s bundled JDK:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat build
```

Internet access and a browser are required only for ChatGPT sign-in and AI generation. The first sign-in opens the system browser and returns through a temporary `127.0.0.1` callback listener in the app.

## Phase 3 notes

Sign in with ChatGPT plan usage is a preview capability. Model availability and eligibility come from the connected account. A ChatGPT Plus allowance is shared with other eligible apps, so Job Deck surfaces usage-limit errors without guessing a reset time.

Live OAuth/inference requires the user to complete browser consent on a device and therefore is not exercised by the automated Gradle build. The app itself contains no provider credential.

## Remaining roadmap

- Application-question answer generation and interview preparation
- Multi-account ChatGPT account picker and enhanced recovery UX
- Structured résumé parsing and application-specific résumé variants
- Broader ViewModel/repository and Compose journey tests
- Accessibility/localization review, adaptive layouts, observability, and release hardening

See `AGENTS.md` for contributor rules.

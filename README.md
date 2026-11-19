# Job Deck

Job Deck is a personal, local-first job application assistant for Android. Phases 1 and 2 establish the application architecture, Quick Copy workflow, professional profile, and on-device résumé library.

## Current features

- Material 3 interface built entirely with Jetpack Compose
- Persistent bottom navigation for Home, AI Agent, Quick Copy, and Profile
- Light and dark themes with the user's choice persisted through DataStore
- Reusable buttons, cards, text fields, dialogs, and modal bottom sheets
- Room-backed Quick Copy entries with create, read, update, delete, favorite, and search operations
- One-tap Android clipboard copy with snackbar confirmation
- Structured professional profile with contact details, summary, skills, experience, education, and links
- Multiple editable résumé versions with default selection and local persistence
- PDF and image résumé text extraction with bundled on-device Google ML Kit OCR
- Plain-text résumé import and manual résumé creation
- Explicit, independently revocable permissions for future AI use of profile and résumé data
- Profile-to-Quick-Copy contact shortcut and curated Quick Copy categories
- Hilt dependency injection and coroutine/Flow-based state management
- Room 1→2 migration, migration validation test, and profile/résumé DAO tests
- Placeholder AI Agent surface ready for secure backend integration

No AI provider, API key, personal information, or network endpoint is included in this phase.

## Technology and build baseline

- Kotlin through AGP 9.4.1 built-in Kotlin support (Kotlin 2.2.10)
- Gradle 9.6 and Java 17
- compileSdk/targetSdk 37; minSdk 26
- Compose BOM 2026.09.00 and Material 3
- Navigation Compose 2.10.2
- Room 2.8.5 with KSP 2.3.6
- Hilt 2.59.2 and AndroidX Hilt 1.4.0
- DataStore Preferences 1.2.0
- Google ML Kit Text Recognition 16.0.1 (bundled model)

Versions are centralized in `gradle/libs.versions.toml`. Retrofit and OkHttp remain deferred until the secure backend contract exists. ML Kit is included because Phase 2 performs on-device résumé OCR.

## Architecture

The app currently uses a single Gradle module with feature-oriented source packages. This avoids premature module overhead while keeping boundaries suitable for extraction as the product grows.

```text
com.jobdeck.app/
|-- core/
|   |-- data/         Repositories and DataStore preferences
|   |-- database/     Room database, entities, and DAOs
|   `-- document/     Local résumé text extraction
|-- di/               Hilt bindings and providers
|-- feature/
|   |-- profile/      Profile, privacy controls, and ViewModel
|   |-- quickcopy/    Quick Copy UI and ViewModel
|   `-- resume/       Résumé library, import, and ViewModel
`-- ui/
    |-- components/   Reusable Compose components
    `-- theme/        Color, typography, shape, light/dark themes
```

Data flows in one direction: Compose UI events call a ViewModel, the ViewModel operates through a repository, Room emits updated data as `Flow`, and lifecycle-aware Compose state redraws the screen. Clipboard access remains an Android UI-side effect and is not stored in the ViewModel.

Room schemas are exported to `app/schemas`. The schema-1-to-2 migration preserves Quick Copy entries while adding profile and résumé tables.

## Build

Open the project in the matching Android Studio version and use its bundled JDK 17, then run:

```powershell
.\gradlew.bat build
```

The Android SDK must include API 37 and Build Tools 36.0.0, as required by AGP 9.4.

## Planned work

- Secure backend contract and authentication for AI requests; never call a model provider directly with embedded credentials
- AI job-post analysis and personalized cover-letter generation
- Generated-content history and export
- Retrofit/OkHttp network layer once the backend contract exists
- More structured experience/education parsing and additional OCR scripts
- Repository unit tests and Compose UI tests
- Accessibility audit, localization, adaptive layouts, and polished launcher branding

See `AGENTS.md` for coding conventions and contributor guidance.

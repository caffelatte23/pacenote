<h1 align="center">Pacenote</h1>

<p align="center">
  <strong>Track weekly and monthly routines by pace, not fragile daily streaks.</strong><br>
  An offline-first Android routine tracker built with Kotlin and Jetpack Compose.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/platform-Android%2015%2B-3DDC84.svg" alt="Platform: Android 15+">
  <img src="https://img.shields.io/badge/language-Kotlin-7F52FF.svg" alt="Language: Kotlin">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg" alt="UI: Jetpack Compose">
</p>

---

Daily streak apps often break down when a single missed day resets your progress. Pacenote focuses on period-based goals (e.g., *3 times a week* or *8 times a month*) and evaluates whether you are ahead, on track, or slightly behind pace as of today.

All data is stored locally on-device in SQLite with no account or cloud dependency.

## Features

- **Flexible routine targets** — Set daily, weekly (1–7x), or monthly (1–31x) count goals with custom colors and preferred days of the week.
- **Pace evaluation** — Calculates current period progress against expected pace (*Slightly behind*, *On track*, *Completed*) with configurable tolerance (`strict`, `normal`, `loose`).
- **One-tap logging & calendar backfill** — Log `+1` directly from home cards with instant undo, or record/remove past completions from the detail calendar.
- **Pause & archive** — Pause routines for a defined period (excluding them from stats and notifications) or archive them while preserving history.
- **Review & trends** — Switch between weekly and monthly summaries, inspect past periods, and track per-routine completion streaks.
- **Smart local notifications** — Receive gentle morning nudges only when falling behind pace on preferred days, or schedule fixed-time reminders.
- **Themes** — 5 built-in themes (`peach`, `mint`, `lavender`, `night`, `simple`) with automatic dark mode switching.
- **Backup & portability** — Supports Android Auto Backup plus manual JSON export and full-restore import.

## Architecture

Pacenote is a multi-module Gradle project with strict separation between pure domain logic and Android framework code:

| Module | Description |
| --- | --- |
| `:core` | Pure JVM domain models, pacing calculations, and business rules (no Android API dependencies; enforces ≥ 98% line coverage) |
| `:data` | SQLite persistence, repositories, backup serialization, and Android-facing data layer |
| `:app` | Jetpack Compose UI, Navigation Compose, themes, and notification integration |

## Getting Started

### Prerequisites

- **Android 15+ (API 35+)** device
- **Android SDK** (`ANDROID_HOME` configured)
- **[mise](https://mise.jdx.dev/)** for managing the pinned toolchain (JDK, etc.)

### Setup

```sh
git clone https://github.com/caffelatte23/pacenote.git
cd pacenote
mise install
```

### Build & Install

Connect an Android device with USB debugging enabled:

```sh
mise run install   # Build and install debug APK, then launch
```

To build and install a signed release APK:

1. Create a keystore at `~/.pacenote/release.jks` and signing config at `~/.pacenote/signing.properties`:
   ```properties
   storePassword=<keystore-password>
   keyAlias=<key-alias>
   keyPassword=<key-password>
   ```
2. Run:
   ```sh
   mise run release
   ```

> [!WARNING]
> Keep `~/.pacenote/release.jks` safe and outside the repository. Losing the signing key prevents overwriting existing release installs without uninstalling first.

## Development & Testing

```sh
mise run check            # Format check (ktlint/Spotless), detekt, Android Lint, unit tests, and coverage
mise run format           # Auto-format code with ktlint
./gradlew :koverHtmlReport # Generate combined HTML coverage report in build/reports/kover/html/
```

### Test Layers

| Layer | Location | Command |
| --- | --- | --- |
| Pure domain logic (JVM) | `core/src/test` | `./gradlew :core:test` |
| Data & Android unit tests (Robolectric) | `data/src/test` | `./gradlew :data:testDebugUnitTest` |
| Compose UI tests (Robolectric) | `app/src/test` | `./gradlew :app:testDebugUnitTest` |
| End-to-end tests (Device + UI Automator) | `app/src/androidTest` | `mise run e2e` |

Git hooks are managed with `hk` (`hk install`).

## Documentation

- [docs/basic-design.md](docs/basic-design.md) — Functional specification, data schema, pacing logic, and architecture
- [docs/design/README.md](docs/design/README.md) — Screen mockups and design tokens
- [AGENTS.md](AGENTS.md) — Development workflow and project conventions

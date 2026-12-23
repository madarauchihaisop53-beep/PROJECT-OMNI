# Contributing

## Prerequisites

- JDK 17
- Android SDK with platform `android-34` and build-tools `34.0.0`
  (Android Studio Ladybug+ includes these; for command-line-only setups:
  `sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"`)
- No emulator is required for the current test suite.

## Build & test

```bash
# Debug APK → app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleDebug

# All JVM unit tests (pure-Kotlin modules + Android library unit tests,
# including Robolectric-backed Room tests)
./gradlew testDebugUnitTest test

# Lint report (non-blocking in Phase 1; see CI notes)
./gradlew :app:lintDebug
```

CI (`.github/workflows/android.yml`) runs exactly the first two commands
on every push/PR and uploads the debug APK, Room schemas and test reports
as workflow artifacts.

## Toolchain

Pinned in `gradle/libs.versions.toml` (single source of truth) and the
Gradle wrapper (8.7). The matrix — AGP 8.5.2 / Kotlin 1.9.24 / KSP
1.9.24-1.0.20 / Compose BOM 2024.06.00 (compiler 1.5.14) / Room 2.6.1 /
Hilt 2.51.1 / compile+target SDK 34 / JDK 17 — is mutually compatible by
construction. **Do not bump one component in isolation**; verify the full
AGP × Gradle × Kotlin × Compose-compiler × KSP matrix before changing any
row, and treat `compileSdk` bumps as AGP-level decisions.

## Conventions that keep the architecture honest

1. **Interfaces in `domain`, implementations in `data:*`.** UI code must
   never import `android.*` system services, Room, or `data:*` classes.
2. **New measurements are `TelemetryValue`s.** Carry unit, timestamp,
   source and a real availability state. `UNKNOWN ≠ 0`. If an API can't
   provide something to a normal app, model it `UNAVAILABLE` and say so in
   the UI — never estimate it silently.
3. **Validation before persistence.** Anything collected flows through
   `TelemetryValidator`/`TelemetrySanitizer` (see `SnapshotRepositoryImpl`).
4. **Mappers stay pure.** Android collectors extract primitives; mapping
   and calculation logic lives in pure Kotlin so it is JVM-unit-testable.
   Every mapper/calculator change needs tests, including invalid-input
   cases that must come back `UNKNOWN`, not plausible numbers.
5. **Schema changes are explicit.** Bump the Room version, derive the
   migration from the exported schema JSONs in `core/database/schemas/`,
   add it to `OmniMigrations.ALL`, and commit the new schema JSON. Never
   add a destructive fallback.
6. **Permissions are guilty until proven innocent.** A new permission
   requires updating `docs/PERMISSIONS.md` in the same commit.
7. **No manufacturer branching.** Use standard `Build` fields only.

## Module map (quick reference)

See `docs/ARCHITECTURE.md` for the full graph and data flow.

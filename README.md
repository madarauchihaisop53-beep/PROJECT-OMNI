# OMNI — Intelligent Android Companion

OMNI is a native Android application (Kotlin + Jetpack Compose) that
understands a device using only legitimate, permission-free Android APIs,
validates what it collects, stores snapshots locally, and presents them in
a premium dashboard. It is built to become a manufacturer-independent
intelligence platform — the codebase contains **no** manufacturer-specific
behaviour, so it runs identically on any Android device (API 29+).

> **Phase 1 scope (this repository state):** native foundation, device
> identification, RAM / storage / battery telemetry, validated local
> persistence (Room), and five navigable destinations. Cloud AI,
> Shizuku/privileged access, accounts and networking are **not** in Phase 1
> and are not claimed anywhere in the app. See `docs/ROADMAP.md`.

## Highlights

- **Real data only.** Every number shown comes from a documented Android
  API at collection time (`Build`, `Settings.Global`,
  `ActivityManager`, `StatFs`, sticky `ACTION_BATTERY_CHANGED`). Missing
  data is shown as "—" / *Unknown*, never as a fabricated zero.
- **Validation before storage.** Measurements carry value + unit +
  timestamp + source + availability (`AVAILABLE / UNKNOWN / UNAVAILABLE /
  FAILED`). Out-of-range readings are downgraded to `FAILED`, never stored
  as plausible numbers.
- **Privacy-first.** Phase 1 declares **zero permissions** — not even
  `INTERNET`. No analytics, no ads, no uploads, no background polling.
  Battery updates are event-driven; snapshots are collected on demand.
- **Modular Clean Architecture.** `app`, `core:*`, `domain`, `data:*`,
  `feature:*`, plus an empty optional `privileged:shizuku` boundary module
  that the app does not depend on.
- **Midnight Blue + Silver Glassmorphism** design system (`core:designsystem`)
  with glass surfaces, telemetry rings/bars and a Canvas history chart.

## Screens

| Destination | What it shows |
|---|---|
| **Home** | Device identity, Android version, RAM & storage overviews, battery % + charging state, last-refresh time, manual refresh |
| **Device** | Manufacturer, brand, model, codenames, device name, Android/API/build/security-patch info, hardware, CPU ABIs, display |
| **Performance** | System-wide RAM (total/available/in-use + pressure indicator), OMNI's own PSS kept separate, snapshot history chart |
| **Battery** | Live battery % (broadcast-driven), status, power source, temperature/voltage/technology when exposed, system-reported health state (labelled as such — no invented health %) |
| **Storage** | Internal data partition capacity via `StatFs`, plus OMNI's own cache size (the only "own files" figure it claims) |
| **Assistant** | Phase 1 placeholder: composer visual foundation, clearly marked *Not connected yet* — no AI provider, no fake answers |

## Build

Requirements: JDK 17, Android SDK platform 34 + build-tools 34.0.0
(Android Studio Ladybug or newer works out of the box).

```bash
git clone https://github.com/madarauchihaisop53-beep/PROJECT-OMNI.git
cd PROJECT-OMNI
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Run all unit tests:

```bash
./gradlew testDebugUnitTest test
```

Exact commands and the pinned toolchain live in `docs/CONTRIBUTING.md`.
CI (`.github/workflows/android.yml`) runs the same two commands on every
push and uploads the debug APK as a workflow artifact.

## Toolchain (pinned, verified-compatible)

| Component | Version |
|---|---|
| Gradle | 8.7 (wrapper committed) |
| Android Gradle Plugin | 8.5.2 |
| Kotlin | 1.9.24 |
| KSP | 1.9.24-1.0.20 |
| Compose BOM / compiler | 2024.06.00 / 1.5.14 |
| Room | 2.6.1 |
| Hilt | 2.51.1 |
| Navigation Compose | 2.7.7 |
| Lifecycle | 2.8.3 |
| Coroutines | 1.8.1 |
| compileSdk / targetSdk / minSdk | 34 / 34 / 29 |
| JDK | 17 |

This is a mutually compatible stable set: AGP 8.5.2 requires Gradle 8.7+
and JDK 17; Kotlin 1.9.24 pairs with Compose compiler 1.5.14; Room 2.6.1
and Hilt 2.51.1 are built for KSP 1.9.24; SDK 34 is the newest level AGP
8.5.2 supports without an unsupported-SDK suppression flag.

## Documentation

- `docs/ARCHITECTURE.md` — module graph, layering rules, data flow
- `docs/ROADMAP.md` — what Phase 1 is/isn't, and the direction afterwards
- `docs/PERMISSIONS.md` — every API/data item collected, why, and the
  (empty) permission list
- `docs/CONTRIBUTING.md` — setup, build/test commands, conventions

## Status

Phase 1 implementation is in this branch. CI builds the debug APK and runs
the unit-test suite on every push; see the repository's **Actions** tab
for the latest run, test reports and the `omni-debug-apk` artifact.

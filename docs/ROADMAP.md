# OMNI Roadmap

This document describes *actual* Phase 1 contents first, then direction.
Nothing listed under "Later" exists in the code today, and the app never
claims otherwise.

## Phase 1 — Native Android Foundation & Device Intelligence (this build)

- [x] Modular Clean Architecture project (Kotlin, Compose, Material 3)
- [x] Device identification from standard `Build` fields (any manufacturer)
- [x] System-wide RAM telemetry (`ActivityManager`), clearly separated
      from OMNI's own-process PSS, with a calculated pressure indicator
- [x] Storage intelligence foundation (`StatFs` internal partition +
      OMNI's own cache size only — no invented per-app breakdown)
- [x] Battery telemetry (percent, status, source, temperature, voltage,
      technology, system-reported health state) via broadcast — no polling
- [x] Normalised telemetry model: value + unit + timestamp + source +
      availability state; validation before store/display
- [x] Room persistence of snapshots: schema v1, exported schemas, bounded
      retention (≤200 rows, ≤90 days), explicit-migration policy
- [x] Five navigable destinations + Storage detail screen
- [x] Midnight Blue + Silver design system, loading/error/unavailable states
- [x] Zero permissions, no INTERNET, no analytics/ads, no background work
- [x] `privileged:shizuku` present only as an empty, unused boundary module

## Explicitly NOT in Phase 1

- Cloud/on-device AI and the Assistant's intelligence (screen is a labelled
  placeholder; composer text never leaves the device)
- Shizuku or any privileged/root data (per-app RAM/storage attribution,
  battery cycle counts, measured health % — none are honestly available to
  normal apps, so none are faked)
- Networking of any kind, accounts, sync, notifications
- WorkManager/background collection (snapshots are on-demand only)
- Widgets, OEM skins, manufacturer-specific behaviour of any kind

## Later phases (direction, not commitments)

1. **Emulator/instrumented test job** in CI (currently JVM + Robolectric
   unit tests only), plus a lint baseline made blocking.
2. **Richer honest telemetry** where normal APIs allow it (e.g. more
   `StatFs` volumes presented with explicit scope labels), and trend
   insight over the existing snapshot history.
3. **Optional privileged provider** (`privileged:shizuku`) behind the same
   domain interfaces, strictly opt-in, with the non-privileged path
   remaining the default and fully functional without Shizuku.
4. **Assistant Phase 2:** an on-device-first conversational layer grounded
   in collected telemetry, with clear provenance ("based on your last
   snapshot at …") and an explicit unknown state — designed before any
   provider is chosen, with the privacy model (what leaves the device, if
   anything ever does) documented in `PERMISSIONS.md` first.
5. **Release readiness:** signed release builds, R8 configuration review,
   Play Console listing assets.

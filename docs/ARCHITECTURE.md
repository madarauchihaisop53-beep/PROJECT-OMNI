# OMNI Architecture

## Principles

1. **UI never touches Android system services or the database directly.**
   Screens talk to ViewModels; ViewModels talk to domain repository
   interfaces; data modules implement those interfaces.
2. **Repository interfaces live in `domain`; implementations live in
   `data:*`** (plain `@Inject` constructors). Interface bindings are
   declared once in the `:app` composition root (`app/di/DataBindingModules.kt`).
3. **Domain entities are separated from persistence entities.**
   `core:model` types (`TelemetryValue<T>`, `TelemetrySnapshot`, …) are the
   only types UI/domain code sees. Room entities (`SnapshotEntity`) and
   their mapper live in `core:database` / `data:telemetry`.
4. **No fake data, ever.** Every measurement is a `TelemetryValue` with
   value, unit, timestamp, source and an availability state
   (`AVAILABLE / UNKNOWN / UNAVAILABLE / FAILED`). Validation runs before
   persistence; invalid readings are downgraded to `FAILED`.
5. **No manufacturer branching.** Collectors read standard `Build` fields;
   nothing in the codebase branches on manufacturer/brand.
6. **No unnecessary background work.** No WorkManager, no polling, no
   services in Phase 1. Battery updates arrive via system broadcast;
   snapshots are collected on first launch (if no history) and on explicit
   user refresh only.

## Module graph

```
                        ┌──────────── app ────────────┐
                        │  MainActivity, NavHost, DI  │
                        └──────┬───────────────┬──────┘
                               │               │
        ┌──────────────────────┘               └──────────────────────┐
        ▼                                                             ▼
 feature:dashboard/device/performance/battery/storage/assistant   (ui: NavHost)
        │  (Compose screens + @HiltViewModel, UiState flows)
        ▼
     domain ──────────────── core:model (pure Kotlin)
        │  repository interfaces,          ▲
        │  calculators, sanitizer     core:common (pure Kotlin:
        │                              formatting, validation, clock)
        ▼
 data:device ──► DeviceRepository
 data:telemetry ─► MemoryRepository, SnapshotRepository ──► core:database (Room)
 data:battery ──► BatteryRepository
 data:storage ──► StorageRepository
        │
        ▼
 Android APIs (Build, ActivityManager, StatFs, sticky broadcast)

 core:designsystem ─┐  (consumed by features + app; depends only on core:model)
 privileged:shizuku │  (empty future boundary; NOT depended on by :app)
```

Dependency rules (enforced by the Gradle module graph):

- `core:model`, `core:common`, `domain` are pure JVM modules — fast to
  test, no Android classes, no Hilt.
- `domain` depends only on `core:model`, `core:common`, coroutines-core.
- `data:*` modules depend on `domain` + AndroidX + Hilt; they never depend
  on each other (cross-collector composition happens in
  `data:telemetry`'s snapshot repository via domain interfaces).
- `core:designsystem` depends only on `core:model` internally (for `TelemetryValue` helpers).
- `core:database` depends on Room + Hilt only; it knows nothing about
  domain models (mapping lives in `data:telemetry`).
- `feature:*` modules depend on `domain`, `core:model`, `core:common`,
  `core:designsystem`. Screens receive their ViewModel from the app's
  NavHost, so features stay navigation-agnostic.
- No cycles anywhere.

## Data flow (one refresh)

```
User taps Refresh (Home)
  → DashboardViewModel.refresh()
  → SnapshotRepository.collectAndPersistSnapshot()     [data:telemetry, IO]
      → DeviceRepository.getDeviceInfo()               [Build/Settings/display]
      → MemoryRepository.getMemoryTelemetry()          [ActivityManager]
      → StorageRepository.getStorageTelemetry()        [StatFs + own cache walk]
      → BatteryRepository.getBatteryTelemetry()        [sticky intent]
      → TelemetrySanitizer (validator downgrades bad readings to FAILED)
      → SnapshotMapper.toEntity → SnapshotDao.insert   [Room]
      → prune: deleteOlderThan(now − 90d), trimToLatest(200)
  → Room Flow emits new latest snapshot
  → DashboardViewModel republishes UiState.Loaded
```

Live battery on Home/Battery uses `BatteryRepository.observeBatteryTelemetry()`,
a `callbackFlow` over `ACTION_BATTERY_CHANGED`. The receiver is registered
only while collecting and unregistered in `awaitClose`; UI collection is
lifecycle-aware (`collectAsStateWithLifecycle`).

## Telemetry model

`TelemetryValue<T>` invariant (enforced in the constructor):

- `AVAILABLE` ⇒ value is non-null.
- `UNKNOWN / UNAVAILABLE / FAILED` ⇒ value is null.

So "unknown" can never render as a numeric 0, and a validator failure can
never look like a reading. Mappers in each `data:*` module are pure
functions from raw primitives to domain models — that is what makes the
Android-facing collectors unit-testable without an emulator.

Calculators (`BatteryCalculator`, `MemoryCalculator`,
`StorageCalculator` in `domain`) return `null` for unusable inputs; callers
surface `UNKNOWN`, never 0.

## Persistence

- Room DB `omni.db`, schema v1, `exportSchema = true`.
  Exported schema JSON is committed under `core/database/schemas/`.
- Migrations: `OmniMigrations.ALL` (currently empty — v1 is the first
  schema). There is deliberately **no destructive fallback**: a future v2
  must add a real migration derived from the exported schemas.
- Bounded retention, enforced on every persist: keep ≤ 200 snapshots and
  nothing older than 90 days.
- Only AVAILABLE measurements store values; availability names are stored
  alongside so restores preserve the unknown-vs-zero distinction
  (secondary fields that were individually unknown restore as `UNKNOWN`).

## Design system

`core:designsystem` implements the Midnight Blue + Silver identity
(background `#080F1C`, glass `#172538`, silver `#C5D0DE`, accent `#78BCEB`,
secondary text `#8E9DB0`) with cheap layered surfaces (translucent fills +
1dp hairline borders) instead of backdrop blur, keeping frame times and
battery sane on mid-range hardware. Shared components: `GlassCard`,
`OmniProgressRing`, `OmniTelemetryBar`, `OmniLineChart` (Canvas),
`InfoRow`, `StatusChip`, `NoteCard`, and honest
`LoadingState` / `ErrorState` / `UnavailableState` screens.

## Navigation

Five bottom-bar destinations exactly as specified — Home, Device,
Performance, Battery, Assistant — plus a Storage detail route reached from
Home cards (it is a detail screen, not a sixth tab).

## Dependency injection

Hilt (Gradle plugin + KSP compiler, per the documented KSP setup). The
plugin is applied in `:app` (the composition root, which also hosts all
`@Module`/`@Binds` repository bindings in `app/di/`) and in `feature:*`
modules (for `@HiltViewModel` factories). `data:*` and `core:database`
modules expose plain `@Inject` constructors and carry no Hilt processing,
keeping exactly one aggregating Hilt point.
`TimeProvider` (injectable clock) is provided in `:app` so collectors and
repositories are deterministically testable.

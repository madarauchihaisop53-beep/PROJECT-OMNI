# Permissions & Privacy

## Declared Android permissions: **none**

The Phase 1 manifest (`app/src/main/AndroidManifest.xml`) declares no
`<uses-permission>` elements at all. In particular:

- **No `INTERNET`** — Phase 1 has no networking code.
- **No `ACCESS_NETWORK_STATE`, no location, no storage, no phone state.**
- **No Shizuku permission/dependency** — privileged access is not used.

Everything OMNI Phase 1 displays is readable by a normal app with zero
permissions, as itemised below. If a future phase adds a permission, this
document must be updated in the same commit, with the reason and the exact
API it unlocks.

## Data collected, source API, and why

| Data | Android source | Permission needed | Why / retention |
|---|---|---|---|
| Manufacturer, brand, model, device/product codenames, hardware, board | `android.os.Build` fields | None | Device identity screen + snapshot history |
| User-visible device name | `Settings.Global.DEVICE_NAME` | None | Shown as "Device name"; originates from the user's own Settings entry |
| Android release, API level, build ID/incremental/codename, security patch | `Build.VERSION.*` | None | Software section; helps interpret telemetry availability |
| Supported CPU ABIs | `Build.SUPPORTED_ABIS` | None | Hardware section |
| Screen size/density | `Resources.getSystem().displayMetrics` | None | Hardware section |
| System total/available memory, low-memory flag | `ActivityManager.getMemoryInfo` | None | Performance screen; "used" is derived as total − available and labelled as including reclaimable cache |
| OMNI's own process PSS | `ActivityManager.getProcessMemoryInfo(myPid)` | None (own process only) | Shown separately, explicitly not attributed to other apps |
| Internal partition total/available bytes | `StatFs(Environment.getDataDirectory())` | None | Storage screen; scope labelled "Internal data partition" |
| OMNI's own cache size | Walking `context.cacheDir` (own files only, capped at 5,000 entries) | None | Storage screen; the only file-size figure OMNI claims |
| Battery level/scale, status, plugged source, temperature, voltage, technology, health state | Sticky `ACTION_BATTERY_CHANGED` intent extras | None | Battery/Home screens; health is presented only as the raw state Android reports |

## What is deliberately NOT collected or claimed

- **Per-app RAM or storage usage for other apps** — normal apps cannot
  obtain this legitimately; OMNI does not estimate it.
- **Battery health percentage / cycle count** — not exposed to normal
  apps; OMNI shows only the reported state enum and says so.
- **Temperature on devices that don't expose it** — shown as "—", not 0.
- **Anything off-device**: no analytics, no ads, no crash reporting SDK,
  no account identifiers, no advertising ID.
- **Assistant text**: the Phase 1 composer holds its draft locally in a
  ViewModel only. It is never persisted, transmitted or analysed.

## Local storage

- Snapshots live in a Room database (`omni.db`) in the app's private
  storage. `android:allowBackup="false"` prevents cloud/auto backup of
  that database.
- Retention is bounded: at most 200 snapshots and at most 90 days;
  pruning runs on every persist.
- Uninstalling the app removes all collected data with it.

## Background behaviour

- No services, no WorkManager, no polling, no wake locks.
- Battery updates are delivered by the system broadcast; the receiver
  exists only while a collector is active and is lifecycle-scoped in the UI.
- Snapshots are collected: once on first launch (empty history) and on
  explicit user refresh. Nothing is collected while the app is closed.

## Networking added later must re-open this document

Any future phase that introduces networking (including an AI provider)
must first document: endpoint/provider, exactly which fields leave the
device, retention on the provider side, a kill-switch/offline mode, and
the new permission(s) — before the code lands.

# Nothing Modes — Architecture

## Overview

Nothing Modes is an Android automation app built around a single user-facing concept: **Modes**. A mode is a collection of triggers and actions. When a trigger matches, the mode's actions run. The app is modular, with each module owning a single layer of the stack.

## Modules

| Module | Responsibility |
|--------|----------------|
| `app` | Application shell, `MainActivity`, navigation, Hilt setup, flavor manifests. |
| `strings` | Single localization module: 3 073 strings + 35 plurals in English, Spanish, Hindi, Czech, German and French. |
| `ui` | Compose screens, components, theme, ViewModels, navigation graph. |
| `automation-android` | Foreground service, broadcast receivers, notification listener, scheduler, usage stats monitor, media session monitor. |
| `engine-core` | Domain models (`Trigger`, `Action`, `Condition`), serialization, `TriggerMatcher`, `ConditionEvaluator`, runtime state (`ActiveMedia`). |
| `capabilities` | Controller interfaces and `RealActionExecutor`; maps engine actions to Android APIs (wallpaper, DND, brightness, Glyph, etc.). |
| `data` | Room entities/DAOs, `NothingModesDatabase`, `AutomationStore`, data models. |
| `device-tools` | System settings, usage stats, state readers, battery/location helpers. |
| `core-shizuku` | Shizuku binder, privileged shell bridge. |
| `nothing-integrations` | Nothing Ketchum SDK integration, Glyph presets, matrix rendering, and `NothingDeviceCatalog` (single source for SKU mapping and Glyph hardware). |

## Data flow

1. A system event (time, notification, connectivity, media session, etc.) is received by a monitor or broadcast receiver in `automation-android`.
2. The receiver posts an intent to `AutomationService`.
3. `AutomationService` builds a `TriggerEvent` and publishes it.
4. `Engine` matches the event against stored `Trigger`s.
5. For a match, `RealActionExecutor` in `capabilities` runs each `Action` using the appropriate controller.
6. Controllers delegate to Android APIs (`WallpaperManager`, `AudioManager`, `Settings.System`, Glyph SDK, Shizuku `cmd` calls).

## Key abstractions

- **Action / Trigger / Condition**: sealed data classes in `engine-core`. They are serializable and persisted as JSON by `data`.
- **CapabilityIds** identify what a trigger, condition or action needs. `CapabilityCatalog` pairs each rule with a failure reason, an optional device restriction and a permission fix. `CapabilityResolver` checks both device support and grants against `DeviceCapabilities`.
- **Catalog UI** hides entries that fail a device restriction and keeps permission gaps visible. Badge groups and permission health use the same rules. Compose maps each `CapabilityFix` to a label, icon, disclosure and Android settings destination.
- **Controllers**: thin interfaces (`WallpaperController`, `VolumeController`, etc.) with Android implementations in `capabilities` and fakes in unit tests.
- **AutomationStore**: the source of truth for saved modes and execution logs.
- **PlatformAdapter**: per-OEM shell command policy used by `RealActionExecutor`; `NothingOsPlatformAdapter` and `AospPlatformAdapter` share verified defaults, future OEM profiles extend the interface without touching the executor.
- **NothingDeviceCatalog**: declarative SKU catalog consumed by `NothingDeviceDetector`, `DeviceProfiler`, `CapabilityDetector`, Studio pickers and Glyph SDK providers.
- **AppLinks**: single source for external URLs, package identifiers and deep-link hosts; `version.properties` is the single source for Gradle + release workflows.

## Threading

- Heavy work (database, shell, `UsageStatsManager`) runs on `Dispatchers.IO`.
- Compose UI observes `StateFlow` / Room `Flow` on the main thread.
- `AutomationService` is a foreground service that keeps event matching alive.

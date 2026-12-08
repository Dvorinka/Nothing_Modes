<p align="center">
  <img src="art/logo.png" width="128" alt="Nothing Modes logo" />
</p>

# Nothing Modes

**[nothing-modes-infos-team.tdvorak.dev](https://nothing-modes-infos-team.tdvorak.dev)**

Open-source Android automation for Nothing phones — and every other Android device.

Built like a premium system app: OLED-black surfaces, monoline iconography, dot-matrix hero type, and a single red accent. The engine is pure Kotlin; the UI is Jetpack Compose. Shizuku and Nothing Glyph are supported, not required.

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="Nothing Modes" />
</p>

<p align="center">
  <img src="art/screenshots/home.png" width="24%" alt="Automation list" />
  <img src="art/screenshots/detail.png" width="24%" alt="Mode detail" />
  <img src="art/screenshots/builder.png" width="24%" alt="Mode builder" />
  <img src="art/screenshots/catalog.png" width="24%" alt="Action catalog" />
</p>

## Install

Pick one channel and stay on it:

| Channel | How to install | Updates |
|---|---|---|
| **Google Play** | closed testing — see below | automatic, via Play |
| **GitHub APK** | [Releases](https://github.com/Dvorinka/Nothing_Modes/releases), or track the repo in [Obtainium](https://github.com/ImranR98/Obtainium) | manual / Obtainium |
| **F-Droid** | add repo `https://nothing-modes-infos-team.tdvorak.dev/fdroid/` in the F-Droid client | automatic, via F-Droid |

The GitHub APK and the F-Droid repo share one release signature, so those two channels can update each other freely. **The Play Store build cannot**: Google re-signs Play installs with its own Play App Signing key, and Android blocks in-place updates across signatures. Switching to or from the Play build means uninstalling first — export your modes as JSON beforehand, because uninstalling wipes local data. (An Obtainium "signing certificate mismatch" warning means the installed copy came from the Play Store.)

## Beta testing (Google Play)

The Play Store build is in **closed testing** — new testers are welcome.

1. **Join the tester group:** [nothing-modes-testers](https://groups.google.com/g/nothing-modes-testers) — anyone can join, no approval needed.
2. **Become a tester:** open the [opt-in link](https://play.google.com/apps/testing/com.tdvorak.nothingmodes) and tap **Become a tester**.
3. **Install the app** from the [Play Store listing](https://play.google.com/store/apps/details?id=com.tdvorak.nothingmodes).

Use the same Google account for all three steps — the one on your phone. If the opt-in page says you're not a tester right after joining the group, wait a few minutes and retry; membership can take a moment to reach Play. Feedback goes straight from the app: *Settings → Feedback → Send feedback*.

## What it does

- **Modes** — persistent or event-based automations (Sleep, Work, Gaming, or event triggers) with optional conditions, actions, and automatic state restoration.
- **WHEN / ONLY IF / THEN builder** — explicit, no confusion about what runs when.
- **Nothing Glyph / Glyph Matrix** — light stripe and matrix on supported devices.
- **Shizuku** — optional, graceful degradation everywhere else.
- **Bluetooth reconnect** — an action that turns the radio on and keeps paging a paired device until it connects, plus a "Reconnect watch" template that runs it whenever the device drops.
- **Capability detection** — the app asks what the device can do instead of guessing.
- **Priority + cooldown + conflict resolution** — deterministic ordering, overlap suppression, and fire cooldown.
- **Import / export / share** — JSON bundles with schema versioning.
- **Privacy-first diagnostics** — no analytics SDKs; crash reports are opt-in, and after a crash the app shows the error and asks before anything is sent.

## Glyph support

| Device | Glyph Stripe | Glyph Matrix | Glyph Toy |
|---|---|---|---|
| Nothing Phone (1) | Yes | No | No |
| Nothing Phone (2) | Yes | No | No |
| Nothing Phone (2a) / (2a)+ | Yes | No | No |
| Nothing Phone (3a) / (3a) Pro | Yes | No | No |
| Nothing Phone (3) | Yes | Yes (25x25) | Yes |
| Nothing Phone (4a) | Yes | No | No |
| Nothing Phone (4a) Pro | Yes | Yes (13x13) | Yes |
| Nothing Phone (4b) | Yes | No | No |
| Non-Nothing devices | No | No | No |

### How Glyph output works — read this first

Nothing OS hands the Glyph interface to **one selected toy at a time**. Whoever
owns the current Glyph Toy slot (or the Always-on toy slot) is the only app whose
frames reach the lights. There is no API to switch that selection
programmatically — Nothing controls it.

What this means in practice:

- **To see Nothing Modes output**, select **Nothing Modes** in
  *Settings → Glyph Interface → Glyph Toys* (or as the Always-on toy). The
  Glyph Preview screen in the app has shortcut buttons to both pickers and
  shows a live "Matrix owner" status.
- **We cannot trigger other apps' Glyph Toys.** Toy apps can be bound and
  sent lifecycle messages, but their frames never reach the lights while
  another toy owns the slot — we verified this on-device. Nothing Modes
  renders its own equivalents (battery ring, progress, text, marquee, icons)
  instead.
- **If another toy is selected, Glyph actions fail honestly** with
  "matrix owned by another toy" instead of pretending to render. Check the
  "Matrix owner" row in Settings → Glyph Preview — it always shows who
  currently controls the lights.

This exclusivity is Nothing's platform rule, not a limitation we chose. If
Nothing ever exposes a public toy-switching API, we will use it.

## Build

```bash
./gradlew assembleDebug
./gradlew :engine-core:test
./gradlew :ui:lintDebug
```

Requires JDK 17+ and Android SDK API 36.

## Architecture

```
app
├── ui                 — Compose screens, theme, design primitives
├── automation-android — services, receivers, scheduler
│   ├── engine-core    — pure Kotlin engine
│   ├── data           — Room stores
│   ├── capabilities   — action executors, capability resolver
│   ├── core-shizuku   — Shizuku gateway
│   ├── device-tools   — shell-based state readers
│   └── nothing-integrations — Glyph SDK wrapper
```

The engine resolves each action through: Public Android API → Nothing API → Shizuku → settings panel fallback.

## Modules

| Module | Role |
|---|---|
| `engine-core` | Pure Kotlin automation engine |
| `device-tools` | Shell-based device state readers |
| `automation-android` | Android lifecycle, services, receivers |
| `ui` | Jetpack Compose screens and design system |
| `core-shizuku` | Shizuku privileged shell transport |
| `capabilities` | Action executors and resolver |
| `nothing-integrations` | Nothing Glyph SDK wrapper |
| `data` | Room persistence |
| `app` | Entry point and nav host |

## Quick start

1. Install on Android 9+.
2. Follow the in-app onboarding for restricted settings and optional Shizuku.
3. Create a mode from the builder, a template, or a shared JSON link.
4. Automations fire on triggers, check conditions, then execute actions in order.

## Templates and sharing

Community templates live in [`templates/`](templates/) — browse them in-app via the grid icon on the Modes screen. To contribute one, see [`templates/README.md`](templates/README.md).

Share any mode from the detail screen as a JSON bundle. Bundles carry `schemaVersion`, `appVersion`, and `requiredCapabilities`, so imports across users and app versions show compatibility warnings before anything is written.

## Shizuku

Optional. Without it, every action still resolves — silent where the platform allows, a jump to the right settings panel where it doesn't. Shizuku turns the panel fallback into a silent toggle.

Verified on Nothing Phone 3, Nothing OS 5.0 (`C5.0-260924-2115`), Android 16:

| Action | Without Shizuku | With Shizuku |
| --- | --- | --- |
| Wi-Fi, mobile data, hotspot | connectivity panel | silent toggle (`cmd wifi`, `cmd phone`) |
| Airplane mode | airplane settings | silent toggle (`cmd connectivity`) |
| Battery saver, data saver, auto-sync | settings panel | silent toggle |
| Always-On Display, extra dim | display settings | silent toggle |
| Location mode | settings panel | silent toggle (secure table) |
| Refresh rate | display settings | silent toggle (`system.peak_refresh_rate`, float e.g. `120.1`) |
| Nothing OS feature flags (`nt_*`/`led_*`) | settings app | silent toggle |
| Arbitrary `WriteSetting` | permission-required | silent toggle |
| NFC | NFC panel | NFC panel — `svc nfc` is killed on Nothing OS even for shell; platform limitation |
| Screenshot | per-capture consent (MediaProjection) | same |
| Everything else — Glyph, volume, ringer, DND, brightness, dark mode, rotation, flashlight, notifications, media, clipboard, app/URL launch, lock screen, SMS | runtime permissions only | unchanged |

Nothing OS 5.0 notes:

- `svc data` is gone — it exits 0 without changing anything, so exit codes alone can't be trusted. Every shell-backed toggle now reads the real state back after writing; a command that "succeeded" but changed nothing degrades to the settings panel instead of reporting a fake success. For mobile data the real state is `mIsDataEnabled` in `dumpsys telephony.registry` — `global.mobile_data` is a vestigial key that stays 1 either way; the per-sub mirror `mobile_data<subId>` still tracks.
- `svc wifi`/`svc bluetooth` still answer but are undocumented; the executor uses the documented `cmd wifi`/`cmd bluetooth_manager` interfaces.
- `secure.peak_refresh_rate` no longer carries Hz — it's a static mode id. The live ceiling is `system.peak_refresh_rate`/`min_refresh_rate` as a float (`120.1`).
- Disabling mobile data from the Quick Settings/internet panel shows a new confirmation modal — Nothing's own UI. The shell path (`cmd phone data`) bypasses it entirely.

Get Shizuku from [GitHub](https://github.com/RikkaApps/Shizuku/releases) or the Play Store, then grant it inside the app's settings sheet.

## Testing

```bash
./gradlew :engine-core:test
./gradlew connectedCheck
```

## Documentation

- [Architecture](docs/compatibility.md)
- [Nothing SDK](docs/nothing-sdk.md)
- [Shizuku](docs/shizuku.md)
- [TASKS.md](TASKS.md)
- [DECISIONS.md](DECISIONS.md)
- [CHANGELOG.md](CHANGELOG.md)
- [Privacy Policy](PRIVACY_POLICY.md)

## License

GPL-3.0

---

Authored By: TDvorak <info@tdvorak.dev>

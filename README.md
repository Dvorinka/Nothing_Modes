<p align="center">
  <img src="art/logo.png" width="128" alt="Nothing Modes logo" />
</p>

# Nothing Modes

**[nothing-modes-infos-team.tdvorak.dev](https://nothing-modes-infos-team.tdvorak.dev)** · **[nothing-modes-infos-team.tdvorak.dev](https://nothing-modes-infos-team.tdvorak.dev)**

Open-source Android automation for Nothing phones - and every other Android device.

Built in the **Pure Nothing 3.0** design language: OLED Dark and Warm Paper Light themes, rounded hardware modules, Space Grotesk / Space Mono / Doto typography, a single crimson signal accent, and theme-aware Glance home-screen widgets. An optional **Material You** style in Settings adds an expressive Material 3 layout with rounded tonal surfaces, confident typography and eight curated color systems: Crimson, Ocean, Forest, Amber, Violet, Rose, Graphite and a refined Wallpaper palette on Android 12+. The engine is pure Kotlin; the UI is Jetpack Compose. Shizuku and Nothing Glyph are supported, not required.

The app interface is available in **English, Spanish, Hindi, Czech, German, and French** (language picker in Settings); `docs/TRANSLATING.md` explains how to add another language in three steps.

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="Nothing Modes showcase banner" />
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01_modes_hero.png" width="24%" alt="Modes and Routines with automatic revert" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02_visual_flow.png" width="24%" alt="Visual Flow dry-run simulator" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03_builder_logic.png" width="24%" alt="WHEN, ONLY IF, THEN builder and action catalog" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04_quick_deck_ultradim.png" width="24%" alt="Quick Deck and Ultra Dim controls" />
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05_glyph_studio.png" width="24%" alt="Glyph Studio matrix editor and light-stripe zones" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06_oled_and_paper.png" width="24%" alt="OLED Dark and Warm Paper Light with Glance widgets" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07_activity_audit.png" width="24%" alt="Live diagnostics and execution audit log" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08_private_open_source.png" width="24%" alt="Offline privacy, variables, and AES-256-GCM backups" />
</p>

## Install

Pick one channel and stay on it:

| Channel | How to install | Updates |
|---|---|---|
| **Google Play** | [Play Store](https://play.google.com/store/apps/details?id=com.tdvorak.nothingmodes) (production live) | automatic, via Play |
| **GitHub APK** | [Releases](https://github.com/Dvorinka/Nothing_Modes/releases) (arm64 `nothing-modes-vX.apk` plus a 32-bit `-armeabi-v7a` APK, both under 30 MB), or track the repo in [Obtainium](https://github.com/ImranR98/Obtainium) | manual / Obtainium |
| **F-Droid** | add repo `https://nothing-modes-infos-team.tdvorak.dev/fdroid/` in the F-Droid client | automatic, via F-Droid |

The GitHub APK and the F-Droid repo share one release signature, so those two channels can update each other freely. **The Play Store build cannot**: Google re-signs Play installs with its own Play App Signing key, and Android blocks in-place updates across signatures. Switching to or from the Play build means uninstalling first. Export your modes as JSON beforehand, because uninstalling wipes local data. Settings, About, Switch install channel now walks through backup, uninstall, installing the selected channel and restoring interactively. (An Obtainium "signing certificate mismatch" warning means the installed copy came from the Play Store.)

## Beta testing (Google Play)

The Play Store build is in **closed testing** — new testers are welcome.

1. **Join the tester group:** [nothing-modes-testers](https://groups.google.com/g/nothing-modes-testers) — anyone can join, no approval needed.
2. **Become a tester:** open the [opt-in link](https://play.google.com/apps/testing/com.tdvorak.nothingmodes) and tap **Become a tester**.
3. **Install the app** from the [Play Store listing](https://play.google.com/store/apps/details?id=com.tdvorak.nothingmodes).

Use the same Google account for all three steps — the one on your phone. If the opt-in page says you're not a tester right after joining the group, wait a few minutes and retry; membership can take a moment to reach Play. Feedback goes straight from the app: *Settings → Feedback → Send feedback*.

## What it does

- **Modes & Routines** - persistent modes (Sleep, Work, Gaming) snapshot and revert settings on exit; routines fire on discrete events. Wallpaper actions can restore the previous wallpaper, apply a chosen restore image, or keep the new one.
- **WHEN / ONLY IF / THEN builder** - 35 triggers (multiple per automation), 39 conditions (AND/OR/NOT + per-action ONLY IF/UNLESS gates with NOT and ALL/ANY/NONE), and 89 actions with step delays and error policies.
- **Visual Flow simulator** - inspect live condition gates, test skipped branches, and preview restore loops before a mode fires.
- **Quick Deck & Ultra Dim** - universal overlay with a 21-tick dot-matrix dimmer, shade auto-repost recovery, timed pauses, per-app shield exceptions for apps that block overlay touches, brightness-only fallback while shielded, and Quick Settings tiles.
- **Studio Glyph & Light-Stripe Zones** - 3-frame matrix animator (13x13 & 25x25), Glyph Toy output, and interactive Zone A-E editor.
- **Pure Nothing 3.0 themes & widgets** - OLED Dark and Warm Paper Light across every screen and Glance home-screen widget, plus an optional Material You style with dynamic system colors.
- **Variables & encrypted backups** - `{var_<name>}` substitution in templates/conditions, Keystore-encrypted secret variables, JSON field extraction and HTTP response capture, plus plain JSON or AES-256-GCM passphrase-protected backups.
- **Local API & natural-language drafting** - authenticated on-device HTTP API for state, mode listing, run-by-id and webhook triggers, plus a reviewable English routine-drafting flow.
- **Shizuku** - optional, graceful degradation everywhere else.
- **Bluetooth reconnect** - turns the radio on and keeps paging a paired device until it connects, plus a "Reconnect watch" template.
- **Capability detection** - probes what the device and OS actually support instead of guessing.
- **Priority + cooldown + conflict resolution** - deterministic ordering, overlap suppression, and fire cooldowns.
- **Privacy-first diagnostics** - no analytics SDKs; crash reports are opt-in and ask explicitly before anything is sent. If startup itself fails, a minimal Hilt-free recovery screen still shows the queued crash summary and the same Send report / Don't send choice. Feedback screenshots are recompressed locally with EXIF/GPS stripped and previewed before sending.
- **Auto-saved creator profile & one license** - creator display name, handle, optional email and GitHub live only in the sharing flow, save automatically and reopen from My templates. All shared community items use GPL-3.0 and one canonical bundle format; private fields are listed as scrubbed before upload.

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

Requires JDK 17 and Android SDK API 37. The project defaults to a 2 GiB Gradle heap, one worker and in-process Kotlin compilation. The heap limit excludes native memory and test processes. On a shared machine, use `./gradlew --no-daemon --max-workers=1 :app:assembleGithubDebug` to build only the GitHub variant and release the JVM afterward.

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

## Repeat intervals and app targets

Choose **Routine > When > Repeat interval**. Pick a preset or enter 500 to 86,400,000 milliseconds. The first run follows a full interval. Conditions, priority, pause and cooldown still apply. A mode stays active until it ends, so use a routine for repeated actions.

The foreground monitor keeps time while Android lets it run. Sleep, battery restrictions and slow actions can delay a run. Missed ticks are skipped and restarting the monitor starts a fresh interval. Short intervals cost battery. Identical interval log entries are sampled once per minute. Disable or delete the rule to stop future ticks.

Under **Then**, search for **App details**, **App notification settings** or **Force stop app**. Filter by Apps, System apps or All. Android limits the list to visible packages. **Enter package name** accepts a hidden package too. Only apps with a launch activity can be opened. When Nothing Modes is in the background, allow notifications and tap the shortcut to open the settings page.

## Templates and sharing

Community templates live in [`templates/`](templates/). Open Templates from the create sheet to browse built-in starters, saved templates and the reviewed community library. To contribute one, see [`templates/README.md`](templates/README.md).

Share any mode from the detail screen as a JSON bundle or choose **Share with QR code** for a compact offline link; scan a QR image from **Home > menu > Scan QR code** or the empty-state shortcut. Every share path uses the same canonical bundle: `schemaVersion`, `appVersion`, `requiredCapabilities`, scrubbed private fields, setup requirements and sanitized creator attribution under GPL-3.0. Imports show compatibility warnings and numbered setup-field cards before anything is written, and installed modes that need values can open their editor directly.

The community site also publishes verified HTTPS App Links (`https://nothing-modes-infos-team.tdvorak.dev/import?type=template&id=...`), backed by `.well-known/assetlinks.json` for both the release and Play signing certificates. If the app is not installed, `/import` falls back to the web library item.

## Shizuku

Optional. Some actions open a settings panel without Shizuku. Force stop requires an authorized Shizuku connection and verifies the stopped state. Reopen the target app to resume it.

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

## Built with homemade open-source tools

Nothing Modes is built, tested, reviewed, deployed and secured with tools I maintain and self-host:

| Tool | License | Role |
|---|---|---|
| [KERN](https://github.com/Dvorinka/kern) | MIT | Self-hosted CI/CD control plane; runs Android CI, release and F-Droid builds on my own runner fleet (including runners labelled `ubuntu-latest`). |
| [Runway](https://github.com/Dvorinka/runway) | MIT | Self-hosted deployment platform; serves the branded second domain `nothing-modes-infos-team.tdvorak.dev` and the static F-Droid repository alongside Vercel. |
| [DiffOtter](https://github.com/Dvorinka/DiffOtter) | Apache-2.0 | Self-hosted, evidence-linked code review for pull requests and diffs. |
| [Parcelot](https://github.com/Dvorinka/parcelot) | MIT | Self-hosted dependency-intelligence and supply-chain security control plane; runs the dependency scan workflow at `parcelot.tdvorak.dev`. |
| [T3 Code](https://github.com/pingdotgg/t3code) | MIT | Open-source control plane for coding agents used to coordinate app, landing and thesis work. Thank you to its creators. |

Thank you to every GitHub contributor, the Google Play closed testing group, and the Reddit and X communities who tested Nothing Modes and sent feedback.

## License

GPL-3.0 for Nothing Modes' own code, with an additional permission under GPL-3.0 section 7 permitting combination with the proprietary Nothing Glyph SDK - see [LICENSE-EXCEPTION.md](LICENSE-EXCEPTION.md). Bundled third-party components keep their own licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). The Nothing Glyph SDK itself is not GPL-3.0 licensed and is subject to Nothing's Glyph SDK End User License Agreement; see [docs/nothing-sdk.md](docs/nothing-sdk.md).

---

Authored By: TDvorak <info@tdvorak.dev>

# Nothing Modes - Roadmap & Open Work

> Refreshed 2026-12-28 for **v0.25.1** (`vc68`).
> Previous production release: **v0.24.0** (`vc66`) - Google Play production,
> GitHub Releases, and self-hosted F-Droid.
> Reference devices: **Nothing Phone (3) - A024, Android 16/17, Nothing OS 4.1/5.0**
> and **Samsung SM-A336B, Android 16** (non-Nothing fallback QA).

---

## Unreleased - #116

- [x] Visible system apps, package entry, app details and app notification settings. No broad package visibility permission.
- [x] Guarded Shizuku force-stop with package and per-user stopped-state checks.
- [x] Foreground interval trigger (500 ms to 24 h), missed-tick skipping and schema v4 exports.
- [ ] Device matrix: verify authorized force-stop on a disposable app, overnight Doze, reboot and OEM background restrictions.

## P0 - Immediate Stability, UX Clarity & Release Hygiene (target: `v0.20.0`)

Grounded directly in live Neon feedback (26 user reports) and crash reports (446 total at 2026-12-27; 334 FGS timeouts in `0.19.34` and 6 in `0.21.0` after the 21 Dec release, zero rows for `0.20.2`, `0.22.0` and `0.23.0`):

- [x] **Calm `already_active` and precise condition diagnostics** (`engine-core`, `ui`) -
  Shipped in `feat/action-conditions`: renders neutrally (`Already active - duplicate edge ignored`) and surfaces exact failing condition leaves.
- [x] **Action-first Permission Health flow** (`ui`) -
  `Grant now` / `fixLabel` is the primary full-width CTA and `Report` is the secondary ghost button; zero-permission `Try it now` does not show false `MISSING GRANT` alerts.
- [x] **Sync community static analyzer allowlist** (`landing/api/lib/analyze.ts`) -
  Synced in `25ca55d` while keeping `write_setting` and `shell_command` strictly rejected.
- [x] **Sync stale `landing/` website copy, compatibility table, screenshots, and privacy policy** -
  Updated stats, 4b table, privacy policy (`25ca55d`), removed obsolete Classic toggle/`classic-*.png` assets, and refreshed `landing/shots/*.png` + `art/screenshots/*.png` from `v0.20.0` Pure Nothing captures.
- [x] **Land uncommitted Ultra Dim repost fix & consolidate branches** -
  Committed in `70c39ed`; F-Droid signing stability fix (`1661639`) applied for `v0.20.0`. Final merge onto `main` awaits release PR.
- [ ] **Automate F-Droid repo hosting (remove manual Runway mirror step)** -
  Serve `landing/fdroid/repo` from one automated pipeline target so [F-Droid workflow](../.github/workflows/fdroid.yml)
  requires zero manual `rsync` or `docker exec` syncs after releases.
- [x] **Expand `data` Room migration & concurrency tests** -
  Added `DatabaseMigrationTest` (`1 -> 4`) and `DatabaseConcurrencyTest` (shared WAL pool).
  **In progress (2026-12-27):** add focused per-hop migration scenarios (`2 -> 3` and `3 -> 4`) so migration failures point to the exact schema hop, and document the matrix in the thesis and PR checklist.
- [ ] **Resolve remaining Issue #77 stubs honestly** -
  `AlarmDismissed` trigger is wired and tested. `Action.OcrText` still returns `"text recognition is not available in this build"` and remains excluded from release catalogs; real-hardware NFC tag tap and live incoming regex notification matching still need Nothing Phone (3) verification.
- [x] **Ultra Dim per-app shield and brightness fallback (2026-12-28)** -
  Extended `SecureSurfacePolicy` with built-in system/OEM/authentication surfaces and GitHub Mobile,
  added user-managed shield exceptions and a notification "Hide in this app" action, and routed
  foreground packages from Usage Access and the accessibility host into a single shield hook
  (even when the trusted host is bound). Shielded apps now fall back to bounded system-brightness
  dimming with auto-brightness restore and process-death recovery; the Ultra Dim panel manages
  exceptions, usage/write-settings grants, and the fallback toggle.
- [x] **Issue #111: icon set, Material You theme, and wallpaper restore (2026-12-28)** -
  Rounded Material icons with stronger contrast on cards, triggers/actions, icon picker and the
  bottom navigation dock; FlowRow filter chips fix the clipped Needs Setup chip. Settings now
  offers Nothing OS and Material You styles (expressive Material 3 typography and shapes, tonal
  surfaces, eight curated palettes from Crimson to Graphite plus refined Wallpaper seeding on
  Android 12+, no dot-matrix texture). Wallpaper
  actions support Keep new wallpaper, Restore previous (live snapshot via standard WallpaperManager
  APIs), and Set specific image with a locally saved fallback image prompt; routine exit restores
  through WallpaperManager.setStream with engine snapshots and tests.
- [x] **Address Play Console edge-to-edge recommendations for v0.25.0 (2026-12-28)** -
  Play Console flagged 2 actions for release `0.25.0`: edge-to-edge coverage and deprecated
  `Window.setStatusBarColor`, `Window.setNavigationBarColor` and
  `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` parameters. Release `0.25.1` (`vc68`) removes the
  AndroidX Activity `enableEdgeToEdge()` call in favor of `WindowCompat` + transparent theme bars,
  replaces the legacy cutout mode below API 30, and wraps onboarding external-link fallbacks.
  Play Console App content declarations (16 actioned) and permission proof videos are documented in
  `Play Store compliance.md` and the thesis chapter 5.3.
- [x] **Settings, sharing and recovery polish (2026-12-28)** -
  Removed duplicated Quick Settings and Creator profile sections from main Settings; creator
  metadata now auto-saves only in share/publish surfaces, edits reopen from My templates, and
  all shared bundles use canonical `encodeShared` with one GPL-3.0 license and a privacy cleanup
  card. Template setup fields render as numbered interactive cards with direct Open editor;
  channel migration in Settings > About walks through backup, uninstall, install and restore.
- [x] **Boot-safe crash recovery and feedback screenshots (2026-12-28)** -
  Hilt-free `LauncherRouterActivity` and `CrashRecoveryActivity` surface queued startup crashes
  with Send report / Try again / Don't send even when Application startup failed. Feedback
  can attach a locally recompressed JPEG under 420 KB with EXIF/GPS stripped, previewed before
  sending, stored in Neon, shown in admin and emailed. Privacy policy and privacy tests updated.
- [x] **Parcelot scan workflow and homemade stack credits (2026-12-28)** -
  Replaced the old dependency-scan workflow with `parcelot-scan.yml` on `[self-hosted, linux, x64]` KERN runners
  running pinned Parcelot. Landing and README now credit self-hosted KERN, Runway, DiffOtter,
  Parcelot and T3 Code with repository images, second-domain Runway hosting note and community
  acknowledgements.
- [ ] **Continue stability watch after `v0.24.0`** -
  The `v0.19.34` rollout was hit by a post-release wave of 334 `ForegroundServiceDidNotStartInTimeException` rows (plus 6 in `0.21.0`); fixes shipped in `0.20.1` (PR #101) and `0.20.2` (PR #104). Keep monitoring Neon `crash_reports` for `v0.24.0` (`vc66`, released 2026-12-27 evening, no post-release row yet) across both `play` and `github` flavors.

---

## P1 - High-Leverage Automation Power (Close Gap vs MacroDroid/Automate Without Flowchart Bloat)

- [x] **Lightweight typed variables & token substitution** -
  Shipped `VariableStore`, `SharedPrefsVariableStore`, `TemplateSubstitutor`, `Action.SetVariable`, `Condition.VariableCompare`, and backup/restore inclusion in `ImportExportService`.
- [x] **Dry-run / rule simulator ("Test why it fires")** -
  Shipped `Engine.evaluateDiagnostics()` with live Flow and Detail simulators.
- [x] **Per-action error policy (`continue_on_error` / retry) & "Until" end-trigger** -
  Shipped Schema v3 `Action.WithPolicy` (`CONTINUE`/`STOP`/`RETRY_ONCE` + `delayMs`) and `endTrigger` (broadcast/monitor-driven triggers). Scheduled `Time`/`Solar`/`Geofence` `endTrigger` support remains deferred.
- [x] **Conflict & priority inspector** -
  Shipped `ConflictResolver` + `ConflictInspectorSheet` across Detail, Flow, and Builder.
- [x] **`WriteSetting` key catalog & type validation** -
  Shipped `WriteSettingPolicy` curated catalog and validation.

---

## P2 - Nothing Hardware & Platform Differentiators

- [x] **Visual light-stripe zone editor (Glyph Studio expansion)** -
  Shipped in `StudioHubScreen` alongside the 13x13 Glyph animator and full `GlyphEditorScreen`.
- [ ] **Live dynamic Glyph Matrix templates** -
  Bind active mode status, countdown progress, battery ring, or now-playing visualizer
  directly to mode lifecycle events when Nothing Modes owns the Glyph Toy slot.
- [x] **DeskClock `SET_TIMER` probe** (note: `sensor_privacy` readback still open) -
  Shipped `ClockCapabilityProbe`; `service call sensor_privacy` readback verification remains open.
- [x] **Passphrase-protected encrypted backup export** -
  Shipped `EncryptedBackupCodec` (PBKDF2WithHmacSHA256 + AES-256-GCM) covering both automations and user variables.

---

## P3 - Global Reach, Distribution & Ecosystem

- [x] **Internationalization (i18n)** -
  The `:strings` module contains English, Czech, Hindi, Spanish, German and French
  resources with 100% key/plural
  parity, an in-app language picker (`AppLocales`, Android 13+ `LocaleManager` with
  pre-13 fallback), localized Quick Settings tiles/widgets/notifications, live locale
  switching, and the contributor workflow in `docs/TRANSLATING.md`
  (`scripts/i18n_check.py --strict` + `scripts/i18n_new_locale.py`). More languages can be
  added in three steps: generate locale file, register tag, translate.
- [ ] **APK size optimization for IzzyOnDroid (< 30 MB target)** -
  **In progress (started 2026-12-27).** Audit of the published 63.1 MB `v0.24.0` APK:
  four `libmaplibre.so` ABIs account for about 49 MB (`x86` 13.4 MB, `x86_64` 13.4 MB,
  `arm64-v8a` 13.1 MB, `armeabi-v7a` 9.5 MB), `classes.dex` is 7.6 MB, `resources.arsc`
  1.5 MB and Sentry native libraries total about 3.3 MB; `osmdroid` is *not* declared in
  this tree despite the earlier note, and `LocationMapPicker` is the only MapLibre consumer.
  Added opt-in `-PabiSplit=true` in `app/build.gradle.kts` (default remains the universal
  GitHub APK so existing CI output paths do not change). A verified local
  `:app:assembleGithubRelease -PabiSplit=true` build produced
  `app-github-arm64-v8a-release.apk` (24,306,018 bytes, about 24.3 MB) and
  `app-github-armeabi-v7a-release.apk` (20,417,506 bytes, about 20.4 MB), both below
  30 MB. Next: publish the per-ABI artifacts from `release.yml` and the self-hosted F-Droid
  index, verify update paths, and evaluate replacing MapLibre or trimming
  `material-icons-extended` if a single universal APK below 30 MB is required.
- [ ] **QR code & HTTPS App Link sharing** -
  **In progress (started 2026-12-27).** Existing baseline: `nothingmodes://import?type=...&id=...`
  handling in `MainActivity`, shared `AppLinks`, JSON `ACTION_SEND`/`ACTION_VIEW` import and
  `ImportExportService.preview`. Design direction: generate a QR for a scrubbed local export
  or verified community item reference, scan it into the same preview flow, and verify HTTPS
  App Links with `assetlinks.json`; keep everything offline-first. Next: QR encoder/scanner
  UI (or a small pure-Kotlin encoder if dependency size matters), import-link validation tests,
  and localized strings.
- [ ] **Real-device validation rounds (in progress from 2026-12-27)** -
  `v0.25.0` build was verified on the connected Samsung SM-A336B (Android 16, no Glyph hardware):
  onboarding, template descriptions, trigger catalog and v0.24 phone QA board (thesis figure
  18), plus fresh plain Home/Detail captures for figures 2 and 3. Continue with Nothing
  Phone (3) + Samsung smoke passes after the ABI-split QR/import and migration changes.
- [ ] **Locale / Tasker plugin host & Wear OS companion tile** -
  Optional third-party Android plugin interoperability and Wear OS quick-toggle tiles
  building on existing `ActiveModeState` mirroring.
- [ ] **Automated emulator release smoke harness** -
  Run repeatable release APK/AAB smoke tests on the KERN `hp-win11` AVD lane before
  production rollout (install, `Try it now`, mode lifecycle restore, import preview,
  permission-blocked FGS safety).

---

## Recorded Device Quirks (Still Active)

- **`cmd` under Shizuku exits 255** with empty stderr on Nothing Phone (3) / Android 16
  even when the mutation applied. Prefer `settings put`, `am`/`pm`, or direct binder
  calls; always verify state via polled read-back rather than trusting exit code 0.
- **Google DeskClock ignores `ACTION_SET_TIMER` extras** on Nothing Phone (3) (opens an
  empty timer sheet). `ACTION_SET_ALARM`, `ACTION_SHOW_ALARMS`, and `ACTION_SHOW_TIMERS`
  work as expected.
- **`manual_automation_id` service starts are dropped** when the app is not in foreground
  or FGS state (expected Background Activity Launch restriction).
- **Nothing OS 5.0 shell drift:** `svc data` exits 0 without toggling; use `cmd phone data`
  plus `mIsDataEnabled` read-back. Live refresh-rate ceiling moved to `system.peak_refresh_rate`
  float (`120.1`). `svc nfc` remains killed on Nothing OS even under shell UID 2000.
- **Exclusive Glyph Toy slot:** Nothing OS hands the Matrix to one selected toy at a time
  with no public switching API; Glyph actions report honest ownership status instead of
  faking output.

---

## Intentionally Not Planned

- **Per-app volume** - no public Android API; stream volume + conditions is the ceiling.
- **Call recording** - illegal in many jurisdictions and blocked on modern Android.
- **Mandatory cloud execution / remote control** - app stays local-first and privacy-first.
- **General accessibility screen-reading / click bot** - unacceptable security surface and
  incompatible with Google Play policy.

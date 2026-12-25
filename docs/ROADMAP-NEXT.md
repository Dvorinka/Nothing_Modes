# Nothing Modes - Roadmap & Open Work

> Refreshed 2026-12-22 for **v0.20.0** (`vc60`) release prep on `feat/action-conditions`.
> Previous production release: **v0.19.34** (`vc59`) - Google Play production
> (completed, >105 installs), GitHub Releases, and self-hosted F-Droid.
> Reference device: **Nothing Phone (3) - A024, Android 16/17, Nothing OS 4.1/5.0**.

---

## P0 - Immediate Stability, UX Clarity & Release Hygiene (target: `v0.20.0`)

Grounded directly in live Neon feedback (26 user reports) and crash reports (106 total, 0 in `0.19.34` at 16:40 UTC):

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
  Serve `landing/fdroid/repo` from one automated pipeline target so `fdroid.yml`
  requires zero manual `rsync` or `docker exec` syncs after releases.
- [x] **Expand `data` Room migration & concurrency tests** -
  Added `DatabaseMigrationTest` (`1 -> 4`) and `DatabaseConcurrencyTest` (shared WAL pool).
- [ ] **Resolve remaining Issue #77 stubs honestly** -
  `AlarmDismissed` trigger is wired and tested. `Action.OcrText` still returns `"text recognition is not available in this build"` and remains excluded from release catalogs; real-hardware NFC tag tap and live incoming regex notification matching still need Nothing Phone (3) verification.
- [ ] **Continue `v0.20.0` stability watch** -
  Monitor Neon `crash_reports` after rollout to confirm `SQLiteDatabaseLockedException` and FGS crashes stay at zero across both `play` and `github` flavors.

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
  Shipped a single `:strings` module with a master English file plus **Czech**, **Hindi**
  (India is the largest Play install market), and **Spanish** locales at 100% key/plural
  parity, an in-app language picker (`AppLocales`, Android 13+ `LocaleManager` with
  pre-13 fallback), localized Quick Settings tiles/widgets/notifications, live locale
  switching, and the contributor workflow in `docs/TRANSLATING.md`
  (`scripts/i18n_check.py --strict` + `scripts/i18n_new_locale.py`). German can now be
  added in three steps: generate locale file, register tag, translate.
- [ ] **APK size optimization for IzzyOnDroid (< 30 MB target)** -
  Audit the ~57 MB APK: consolidate overlapping map dependencies (`osmdroid` and
  `maplibre` are both declared in `gradle/libs.versions.toml`) and trim
  `material-icons-extended` via explicit vector icons and R8 shrinking.
- [ ] **QR code & HTTPS App Link sharing** -
  Allow sharing and importing community/local modes via QR codes and verified deep links
  routed straight into the `ImportExportService` preview.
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

# Changelog

## [Unreleased]

### Fixed
- Ultra Dim keeps its notification while an active mode owns the dimmer. The mode card carries only mode controls (end / pause runs / stop), so suppressing the dim card left the dimmer with no shade controls; a dismissed card now re-posts as well.

## [0.30.1]

### Changed
- Updated the Nothing Glyph SDK redistribution notice and added a GPL-3.0 linking exception.

### Fixed
- Ultra Dim no longer rebuilds the full-screen overlay window on display property changes that do not alter bounds (brightness, refresh rate), skips redundant layout updates and duplicate notification syncs, ignores transient SystemUI foreground windows, and keeps the 1.5 s UsageStats poll only for the overlay fallback without the trusted accessibility host.

## [0.30.0]

### Added
- End-action management in the builder and graph, linked Run automation navigation from detail and action config, a multi-select condition picker, global live mode/dim pills, and clearer linked restore diagnostics.

### Changed
- Routine and Ultra Dim notifications are suppressed while an active mode already represents them, keeping a single ongoing mode card.
- Foreground service progress wording now reads "Checking triggers..." instead of implying a mode is running.
- Locked-write replays are grouped per automation per unlock as "Re-asserted after unlock" with all action details retained.

### Fixed
- Battery-change broadcasts only wake the automation service when an armed automation has a battery-level or charging trigger.
- Own-package notifications are no longer persisted or dispatched by the notification listener, and repeated notification updates coalesce into one log row.
- Transient Shizuku shell cancellations are retried once before reporting a failure.
- Mode end paths always refresh active-mode ownership so notification suppression clears reliably.

## [0.29.0]

### Added
- Multiple triggers per automation, with builder, flow simulator, detail view and backup schema updated to carry additional triggers.
- Background app-start trigger with multi-app package selection so routines can react when an app starts in the background.
- Speak text stream routing (media, alarm, call and notification) plus language selection and TTS reuse across actions, fixing Wi-Fi/Bluetooth speech paths.
- Full custom intent editor for action, package, class, target and typed extras.
- Repeat interval accepts 1 ms to 24 h with a clear warning for intervals below the reliable foreground-monitor cadence.
- Authenticated Local API server and Local API webhook trigger, plus `GET /api/state`, `GET /api/modes` and `POST /api/run?id=<mode-id>` endpoints.
- HTTP request response body and status capture into variables.
- Natural-language routine drafting with editable review, warnings for unrecognised clauses and handoff into the builder.
- Keystore-backed AES-GCM secret variables, masked in the Variables inspector and excluded from plain and encrypted backup exports.
- JSON field extraction action with dot, array-index and bracketed-key paths.
- Per-routine frequency presets: Off, 5m, 15m, 1h, 6h and Once a day.
- Monitoring diagnostics card showing battery-optimisation exemption, exact-alarm access and the next system alarm.

## [0.28.0]

### Added
- USB desk mode starter: USB-power trigger, capability-gated reversible Brightness, Extra Dim and Ultra Dim options, one-tap Restore display from the active/restore-needed notification, connection-scoped pause that re-arms only after unplug, process-death restore and a clear USB charging vs trusted-computer explanation.
- Debug-only narrow quick-control bridge and `tools/quick-controls.py` for discovering approved USB desk modes, reading state/capability status and confirming start/end/restore with structured errors.

### Changed
- Debug USB/MCP receivers now require `android.permission.DUMP`. USB desk notifications and Quick Deck pause/end route through the same manual restore path and hold the pause for the current connection.

### Fixed
- Display setting writes report rejection instead of false success, and a failed USB desk apply rolls back captured settings and pauses the connection safely.

## [0.27.0]

### Added
- Per-action ONLY IF gates now support Skip if mode (NONE) and per-condition NOT inversion, so a mode or routine still runs while individual actions can be skipped, for example keeping DND and volume in a sleep mode but skipping Ultra Dim while a car Bluetooth device is connected. Gate summaries now render nested NOT/AND/OR conditions clearly.

### Fixed
- Ultra Dim now resizes the overlay from the live display bounds when rotating into landscape, so it covers the whole screen instead of only the portrait-width strip.
- Ultra Dim pause now includes an Until on option with no deadline: the paused notice, tile, widget, and panel keep showing the paused state until you resume, and it survives process restarts.
- The active Ultra Dim notification now keeps Turn off among its three visible actions instead of hiding it behind a fourth action; the indefinite paused notice also offers Turn off.
- Routines invoked from a Run routine step no longer post duplicate quick-controls or run-confirm notifications; the calling mode keeps the single control notification.
- Modes that call a routine through Run routine now snapshot and restore the nested routine's settings on mode end, and active-mode metadata, notification suppression, app limits, Ultra Dim off-state handle, and detail restore diagnostics see the nested steps.
- QR import links now parse case-insensitive schemes and strip trailing `!`/`?`; dense offline QR codes fall back to pure-barcode decoding when the finder-pattern detector fails; Home refreshes widgets and lists after MainActivity imports; wrapped actions show their labels/icons correctly.
- GitHub updates no longer offer ARM APKs to x86_64-only devices, and the updater still falls back correctly when only the arm64 or armeabi-v7a asset is available.

## [0.26.0]

### Added
- Material palette selector in Settings: Crimson, Ocean, Forest, Amber, Violet, Rose and Graphite curated color systems, plus Wallpaper seeded from the Android 12+ dynamic primary color.
- Share flow creator profile auto-saves locally and stays editable from the publishing sheet and My templates, with one GPL-3.0 license note and a privacy cleanup card listing fields blanked before upload.
- Template import preview cards for numbered setup fields and an Open editor to fill values action after installing a mode that still needs private values.
- Interactive Switch install channel sheet in Settings > About with backup export, app-settings shortcut, Play/GitHub/F-Droid targets and backup import for migrating between differently signed builds.
- Optional feedback screenshot/image picker: images are decoded locally, recompressed as JPEG under 420 KB and 1280 px with EXIF/GPS stripped, previewed before Send, stored in a new `/api/feedback` image column, shown in admin and attached to notification email.
- Boot-safe crash recovery: a lightweight Hilt-free launcher router and standalone recovery activity show queued startup crash summaries with Send report, Try app again and Don't send.
- Repeat interval for routines from 500 ms to 24 h. The foreground monitor skips missed ticks and keeps existing deadlines when another rule changes.
- Search visible user and system apps or enter a package directly. App details and per-app notifications are available from the action catalog.

### Changed
- Material You style refreshed with expressive Material 3 typography, tighter card and control shapes, tonal surfaces, softer secondary-container selections, filled search and input fields, cleaner top bars, and a floating dock with shadow instead of a hard border. Color schemes are cached per palette and brightness to avoid recomputing during recomposition.
- Settings now keeps creator attribution out of main settings, removes Quick Settings tile/cycle rows, shows About with one GPL-3.0 license row and the channel-switch entry.
- All shared bundles (automation detail, saved templates, community publishing) use one canonical `ImportExportService.encodeShared` path with scrubbed fields, setup requirements, required capabilities and creator metadata pinned to GPL-3.0.
- Settings backup export waits for the async payload before opening the document saver, fixing export picker races.
- CI dependency scan workflow is now `parcelot-scan.yml`, running the pinned self-hosted Parcelot action on `[self-hosted, linux, x64]` KERN runners.
- Privacy policy and landing docs updated for crash recovery, compressed feedback images and the Runway second-domain hosting note.

### Added
- QR code sharing for a scrubbed mode export and QR image scanning in the Home menu and empty state. Scanned links stage the same preview/import flow; community glyph QRs import directly into Studio.
- Verified HTTPS App Links for `https://nothing-modes-infos-team.tdvorak.dev/import?type=...&id=...` and the Vercel host, served by `.well-known/assetlinks.json` with the release and Play signing certificates. The fallback `import.html` page opens the legacy scheme or the library item in a browser.
- Focused Room migration coverage for `2 -> 3` (notification log plus preserved audit rows) and `3 -> 4` (active modes and default effective plan), in addition to the full `1 -> 4` path.

### Fixed
- Automation details now show real app names and icons for launch actions, the target automation name for Run mode actions, and explicit On/Off values with Restores labels for auto-rotate and other restore-capable settings.
- `Run Automation` confirmation toasts and detail rows identify which automation is run instead of showing only its id.
- Commute Tunes template and landing seed payloads now use the current `set_volume` map and `launch_app` package list, so Spotify and media volume survive import.
- Startup crashes during Hilt/Application initialization no longer disappear into a crash loop: the early crash handler records the failure and the next launch reaches the recovery prompt even when the normal UI cannot start.
- Feedback attachments no longer rely on gallery metadata or oversized uploads; only the locally recompressed preview is sent and the server rejects invalid image payloads.
- Force stop confirms the target, rejects protected packages and checks the stopped state through Shizuku. Shared rules omit package targets for these controls.
- GitHub and F-Droid releases now ship per-ABI APKs: `nothing-modes-vX.apk` for arm64-v8a (about 24 MB) and `nothing-modes-vX-armeabi-v7a.apk` (about 20 MB), both under the 30 MB IzzyOnDroid budget. The GitHub updater selects the matching ABI; Play keeps the universal AAB.

## [0.25.1]

### Fixed
- Removed calls to `androidx.activity.enableEdgeToEdge()` that exercised deprecated `Window.setStatusBarColor` and `Window.setNavigationBarColor` APIs flagged by Google Play for release `0.25.0`. Activities now use a small `setupEdgeToEdge()` helper based on `WindowCompat.setDecorFitsSystemWindows`, transparent theme bars and Compose icon contrast.
- Replaced the deprecated `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` parameter in the Ultra Dim overlay with the non-deprecated default cutout mode below Android 11 (Android 11+ keeps `ALWAYS`).
- Guarded onboarding external link fallbacks against `ActivityNotFoundException` when Play Store or app launch intents are unavailable.

## [0.25.0]


### Added
- Ultra Dim app shield: a user-editable per-app exception list plus built-in protection for system permission/installer/settings/GMS surfaces, Samsung auth surfaces and GitHub Mobile.
- Ultra Dim notification action "Hide in this app" records the current foreground package as a shield exception; usage-access polling and the accessibility host both apply the shield, and foreground changes refresh the notification.
- Brightness fallback for shielded apps: when an app blocks obscured touches, Ultra Dim uses a temporary system-brightness reduction (restored on exit/process restart) so the screen stays dim while touches keep working.
- Ultra Dim panel now manages shield exceptions, shows the last foreground app, opens the required Usage Access or Modify System Settings grants, and toggles brightness fallback.
- Theme style option in Settings: Nothing OS remains the default, and Material You provides rounded surface cards, standard system typography, subtle tonal elevation, and dynamic system accent colors on Android 12+ (with a Material 3 baseline fallback on older releases).
- Rounded Material icon set across triggers, conditions, actions, mode/routine cards, the icon picker, and the bottom navigation dock with stronger light/dark contrast and larger icon chips.
- Wallpaper action exit behavior: Keep new wallpaper, Restore previous (snapshots the live wallpaper with standard `WallpaperManager` APIs), or Set specific image stored in app-internal storage. When a device restricts live wallpaper reads, the editor prompts once for a local restore image and routine exit still applies it with `WallpaperManager.setStream`.

### Fixed
- The Needs Setup filter chip no longer clips at the screen edge: filter chips wrap into rows with roomier padding on narrow screens.
- Material You mode cards drop the dot-matrix picture texture so arbitrary mode pictures keep clean standard styling.
- Ultra Dim hides its overlay for shielded apps even when the trusted accessibility host is bound, because apps can reject even trusted overlays with their own touch-obscuring or hide-overlay flags.
- A process restart without a foreground observer can no longer leave Ultra Dim permanently hidden: persisted shield state fails open and stale brightness fallback restores on startup.

## [0.24.0]

### Changed
- Centralized device detection in `NothingDeviceCatalog` and wired it through capability detection, device profiling, the Studio picker, and the Nothing Glyph and Glyph Matrix providers.
- Extended `CapabilityCatalog` to own each capability's reason, permanent device restriction (`DeviceRequirement`), and fixable permission (`CapabilityFix`). `CapabilityResolver` now checks hardware and grants together; catalog badges, capability gaps, cards, and `PermissionHealth` derive from the same rules.
- Added `PlatformAdapter` with AOSP and Nothing OS shell command policies, shared `SystemBinaries` paths, `AppLinks` for external URLs and package IDs, `SdkCompat` for Android API checks, and `version.properties` as the single release version source read by Gradle and CI. Release workflow fails when the pushed tag does not match `VERSION_NAME`.
- Permission Health includes end triggers and treats usage access as a valid grant for periodic cleanup. Cleanup scanning filters candidate apps before loading labels and storage sizes.
- Catalog rows use a larger checkbox tap target, the capability warning dialog scrolls, and onboarding, template, and Quick Settings widget descriptions display in full.

### Fixed
- Non-Nothing devices now hide Glyph device-state triggers and block Nothing OS feature actions instead of offering options the phone cannot run.
- Capability detection distinguishes cached Shizuku checks, checks vibrator support directly, and matches the exact package in the notification listener list.
- Empty-state Search is disabled, and release metadata cannot drift between Gradle, GitHub releases, and F-Droid.

## [0.23.0]

### Changed
- User-picked mode pictures now use a shared picture treatment across active Home cards, mode grid and list tiles, mode Overview headers, and a live Builder preview, so arbitrary photos stay legible and fit the Pure Nothing UI.
- Picture overlays automatically reflect the mode state and theme: Midnight Veil on dark OLED, Warm Paper Ink on light Warm Paper, Dot Matrix while armed, Dot Matrix plus a Crimson Signal bloom while live, amber hold rails while paused, amber hazard hatch when setup is needed, scanlines on time-scheduled triggers, and Mono Film desaturation when disabled.

## [0.22.0]

### Added
- Full multi-language support: every user-facing string now lives in the single `:strings` module (master English + complete Spanish, Hindi, Czech, German, and French resources covering 100% of strings and plurals), with an in-app language picker in Settings (`AppLocales` uses Android 13+ `LocaleManager` and a persisted pre-13 context wrapper).
- Spanish, Hindi, Czech, German, and French localization for the app, Quick Settings tiles, home-screen widgets (including Glance widgets), notifications, permission dialogs, and error/status messages.
- Contributor translation workflow in `docs/TRANSLATING.md`, `scripts/i18n_check.py --strict` (key parity, placeholder parity, plural quantities, escaping, sync checks) wired into CI, and `scripts/i18n_new_locale.py` for adding new languages.

### Changed
- Moved and consolidated the scattered module-local `strings.xml` resources into `:strings`; standard technical and brand terms (`Nothing Modes`, `Glyph`, `Shizuku`, `Wi-Fi`, `Bluetooth`, `NFC`) stay consistent across locales.
- Removed `locale` from `MainActivity`'s `configChanges` so switching language recreates the UI live with the chosen locale.
- Redesigned the How to Use guide with category filters, collapsible sections, expandable info rows, an interactive step checklist, Refresh reset, and live links to Setup Guide, Templates, Activity and Quick Settings. Settings now surfaces the guide in a prominent How to Use card near the top.

### Fixed
- Guide info rows no longer look like dead menus: tapping any info row expands full details, sections open or close, and Where things live entries navigate to their screens.
- Long translated labels on the active-mode card no longer clip, and the Hindi guide title now fits cleanly in the hero header.

## [0.21.0]

### Added
- Reliable Glance home widgets that always render instead of sticking on the loading layout, plus dedicated Screen timeout and Brightness widgets and one-tap pinning for every widget from Quick settings.
- Compact Quick Settings long-press editor with step toggles, Reset, Full editor, Add to Quick Settings and Pin home widget, plus a New custom tile flow.
- Time-aware flow simulation with `Now` / inside / outside time chips, red `NOT MET` triggers whose downstream steps are blocked, and trigger status in Dry Run.
- Auto Mode/Routine detection with an Auto creation option and builder chip, explainable advice, and Smart split into reusable Routines from the builder or saved automation Overview.
- Hardware-gated Glyph and Light-Stripe editors, hidden on phones without the matching hardware.

### Changed
- Default notifications now post quick controls only; the "Mode ran" report is no longer sent by default. Settings and the builder explain the default and per-mode overrides.
- The Light-Stripe Zone Editor only appears on light-stripe hardware; Glyph Preview, the Studio Glyph tab, the Glyph cycle action and Glyph action fields stay hidden without Glyph lights.
- Refreshed Guide, Onboarding and Glyph Preview copy for the new flows.

### Fixed
- Home-screen widgets no longer hang on the Glance loading layout when Hilt or prefs are cold, and unconfigured Cycle widgets open their configuration screen.
- SingleAutomationWidget config writes are committed synchronously so the update reads the new selection.

## [0.20.2]

### Fixed
- Foreground-service promotion no longer repeats blocking foreground-start work for services that are already foreground. Automation redispatches use the ordinary service path after initial promotion, and delayed progress-notification posting now runs off the main thread to avoid foreground-service stalls.
- Permission Health no longer counts battery optimization or the keep-alive notification as hard blockers when they only affect background reliability. Posting notifications remains required only for modes that explicitly use Show notification actions.
- Write-setting execution failures now report the specific rejected setting key or value shape instead of the generic policy rejection message.

## [0.20.1]

### Fixed
- Charging status follows Android's battery state even when the cable stays connected. Read Aloud reports speech engine errors promptly instead of waiting for a timeout.
- Location triggers and conditions share the same system switch readout. If neither Android's location API nor its settings fallback can read the switch, the app no longer reports it as off.
- Start the background monitor from boot, time-change broadcasts, and activity resume. Skip notification-trigger dispatch when Android does not allow a foreground-service start. Keep the automation service in the foreground when a newer operation is queued.

## [0.20.0]

### Added
- Pure Nothing 3.0 redesign across Home, Routines, Detail, Visual Flow, Builder, Action Catalog, Studio, Activity, and Settings with OLED Dark and Warm Paper Light palettes and bundled Doto, Space Grotesk, and Space Mono typography.
- Universal Quick Deck overlay with live active-mode controls, 21-tick Ultra Dim ruler, Quick Settings tile cycle controls, and pinned launch shortcuts.
- Interactive Visual Flow circuit simulator with live `ONLY IF` condition evaluation, per-action branch gates, restore-loop read-back counts, and Conflict Inspector sheet.
- Studio hub combining Ultra Dim controls (with swipe-repost notification recovery and timed pause), Quick Settings tiles, a 3-frame 13x13 Glyph Matrix animator, Light-Stripe Zone Editor, and preflight-checked Templates.
- Schema v3 engine upgrades: `VariableStore` with `{token}` template substitution, `Action.SetVariable`, `Condition.VariableCompare`, `Condition.NetworkMetered`, `Trigger.AlarmDismissed`, per-action `Action.WithPolicy` (`CONTINUE` / `STOP` / `RETRY_ONCE` and step delay), `endTrigger` ("Until") lifecycle endings, `WriteSettingPolicy` catalog validation, `ClockCapabilityProbe`, and `EncryptedBackupCodec` (AES-256-GCM) backups including user variables.
- Theme-aware Glance home-screen widgets supporting both OLED Dark and Warm Paper Light.

### Changed
- Removed the legacy Classic UI style path and corrupt `ibm_plex_sans_*.ttf` files; legacy `ui_style=CLASSIC` preferences are ignored cleanly on upgrade.
- Synced `landing/` website copy, compatibility table, privacy policy, and analyzer allowlist; removed obsolete Classic toggle/screenshots and refreshed `landing/shots/` and `art/screenshots/` from `v0.20.0` captures.
- Removed unused `osmdroid` dependency declaration from `gradle/libs.versions.toml`.

### Fixed
- Swiping away the Ultra Dim notification now automatically reposts it while Ultra Dim remains active, keeping quick controls accessible.
- Execution log reliability now counts unlock replays (`ACTION_REPLAYED`) accurately and renders `already_active` duplicate edges calmly instead of red errors.
- Zero-permission routines (such as `Try it now`) no longer display false missing-grant warnings in Permission Health.
- `SingleAutomationWidget` no longer renders raw icon slug names as badge text.
- Fixed Glyph quick tile first-tap no-op when initial hardware state is unreadable, repaired vector drawable paths (`showcase_search`, `showcase_layers`, `showcase_gear`), aligned 2x2 Home tile heights, and added semantic icon aliases (`moon`, `headphones`/`buds`, `school`).

## [0.19.34]

### Fixed
- Fixed the production `SQLiteDatabaseLockedException` crash loop. The automation engine, UI, and notification listener now share one Room connection pool in WAL mode instead of competing through independent database instances.
- Exact-alarm and other special-access rows no longer crash on Android 11 or OEMs that removed the specific system-settings page; they fall back to the generic Settings home.
- The monitoring services no longer crash when app notifications or their foreground-service channel are blocked. They skip foreground promotion and stop cleanly instead of being killed by Android.
- Read Aloud/TTS actions can bind to the system speech engine on Android 11 and later after declaring the required package-visibility query.
- Location on/off conditions no longer require precise location permission. They use Android's built-in location-services state as intended; only At Location conditions still need location access.

## [0.19.33]

### Added
- Per-action conditional (ONLY IF) gates, with fire-time gate decisions preserved across re-applies and manual runs bypassing gates.

## [0.19.32]

### Added
- Modes and Routines tabs on the home screen, splitting the home list into the two tabs.
- Active overrides sheet with End now, a Bluetooth revert toggle in action config, and an Orientation (portrait/landscape) condition option.
- Text transform action (UPPERCASE, LOWERCASE, TRIM, CAPITALIZE), pictureUri per mode, and the new action types APP_PAIR, HOME_SHORTCUT, QS_TILE, DND_EXCEPTIONS, APP_USAGE_LIMITS, PERIODIC_CLEANUP, OCR_TEXT.
- Screenshot-taken trigger and App closed trigger for exit-edge routines.

### Changed
- Switching between Modes and Routines tabs now clears the selection, so batch actions (Enable, Disable, Delete, Run selected) can no longer act on items hidden in the other tab.

### Fixed
- Scheduler now re-arms alarms on time and timezone changes.
- Glyph recognition now recognises retail Phone (4a) A069 as light-stripe hardware.
- Stopping the screenshot observer now cancels its coroutine scope and quits the handler thread.
- Picture URIs picked via the system document picker now request persistable read permission so they can be read after process restart, and OCR text extraction reports failure instead of crashing when the image cannot be decoded.
- Locking and unlocking the phone no longer re-applies every active mode setting. Manual adjustments such as brightness now survive ordinary unlocks, while writes actually replayed after the keyguard still cannot overwrite an active mode.

## [0.19.31]

### Added
- Mode pause cards now show a live countdown and provide +1/+5 minute extension, -1/-5 minute reduction, and resume controls in the shade and on the mode detail screen.
- Ultra Dim pause controls now show remaining time in the adjustment panel, persistent notification, Quick Settings tile, and home-screen widgets. Repeated pause requests stack instead of replacing the active deadline.
- Ultra Dim pause state now survives normal process death and uses an exact wake-up alarm to restore the dimmer when the pause expires.
- Skipping a mode's next run now uses the same visible pause card, so the skipped occurrence can be extended, shortened, or resumed early.

### Changed
- Pausing a mode now consistently means suppressing future automatic runs. It no longer ends a mode that is already running; End now remains the explicit teardown control.

### Fixed
- Negative pause input now shortens an existing pause instead of replacing it, and reducing a pause past zero resumes cleanly.
- Ultra Dim's five-minute pause is visible and reversible instead of only hiding the overlay in memory with no countdown or resume path.
- Restarting the monitor no longer treats an old foreground-app event as a fresh app-opened trigger while still restoring Ultra Dim's secure-surface state.
- Fixed overlapping modes undoing each other: when a mode ended, its restored settings no longer overwrite a different mode that is still active (for example, Car mode ending no longer turns off Do Not Disturb or the silent ringer owned by an active School mode). Settings are also re-applied after the unlock replay so stale queued writes cannot win over an active mode.

## [0.19.30]

### Added
- Settings now has a "Silence monitoring alert" row that opens the notification channel settings for the always-on monitor alert, so users can hide it without losing trigger monitoring.

### Fixed
- Fixed an instant crash on launch affecting all v0.19.29 installs: the opt-in crash-reporting SDK tried to initialize itself before the app started and aborted when no reporting key was configured. Reporting still only activates after opt-in.

## [0.19.29]

### Added
- Ultra Dim can now be paused for five minutes from its notification or adjustment panel without losing the mode-configured level.
- Three starter templates: Battery Calm, Meeting Quiet, and Night Data Saver for capped mobile-data plans.
- The template catalog now includes those starters offline, reviews their device requirements before installation, and offers an explicit Enable now step when no private setup is required.
- Multi-select on the mode list now includes bulk Enable and Disable controls.
- Permission health now covers Usage Access and Display over other apps, including the modes affected by each missing grant.
- Opt-in crash reports can also mirror to the developer's self-hosted Rustrak instance; reporting remains off unless the user enables it.

### Changed
- First-run setup is progressive: exact alarms and uninterrupted running are the only always-visible steps, while optional feature permissions fold into a secondary section.
- The home overview now reports active modes instead of the less useful total action count, and the empty state leads with mode creation before import, templates, or the guide.

### Fixed
- Ultra Dim now hides itself while Google Play, package installers, permission dialogs, system settings, and other secure system surfaces are foregrounded, then restores the same level afterward. This avoids Android's anti-tapjacking touch rejection in Play builds.
- The foreground-app monitor no longer queries foreground events or starts the automation service when no armed app-opened trigger exists and Ultra Dim is off.
- Battery-optimization exemption now declares the required platform permission, so the direct system prompt can actually open.
- Built-in and saved templates now render immediately on slow or offline connections; the community library failure no longer blocks the entire catalog.
- The Guide screen now uses the normal scaffold top bar instead of overlaying it, so the first sections are no longer partly hidden beneath the header.
- First-run setup now leads with exact alarms and uninterrupted background running, explains what each optional permission unlocks in plain language, and tells users skipped items can be repaired later.

## [0.19.27]

### Added
- Sunrise/sunset automation trigger with optional minute offsets. It calculates events on-device, repeats daily, uses a fixed location when one is configured, and otherwise uses the newest cached device location without continuous tracking.
- HTTP request actions can now send custom headers (one `Name: value` pair per line), covering authenticated webhooks and Home Assistant tokens. Headers are stripped from shared exports.
- Doze idle device-state trigger, so modes can react when Android enters or leaves deep idle background restriction.
- Ambient-light device-state trigger with dark/dim/bright buckets, plus barometric pressure and relative-humidity change triggers on devices that have those sensors.
- Execution-log entries and mode activity rows now carry plain-language explanations of what happened and why. Errors, blocked diagnoses, and missing permissions can be reported to the developer directly from the row; the feedback form shows the exact diagnostic context before sending it.
- Permission setup now distinguishes precise, approximate, and background location. Sunrise/sunset can use approximate access, while geofences correctly report Android 10+'s background-location requirement.

### Fixed
- Proximity near/far detection now follows Android's sensor contract: low values mean near, maximum range means far.
- Sensor listeners now run only while an armed mode actually uses them, instead of keeping every motion/environment sensor awake whenever the monitor service is running.
- Actions deferred behind the lock screen now leave an execution-log entry when replayed after unlock, instead of disappearing silently.
- Ultra dim uses the dim accessibility service whenever available so protected apps continue to accept taps at full intensity. The overlay-permission fallback no longer uses Android's compositor dim layer, which the input system treats as a separate occluding window and blocks outright; on Android 12+ it is capped at the platform touch-transparency limit (normally 80%) so ordinary touches keep passing.
- Recurring clock and sunrise/sunset modes now re-apply on every scheduled occurrence even when an earlier activation never ended. Duplicate state edges still do not re-run, but they now appear in the execution log as skipped duplicates instead of disappearing silently.
- Solar offsets can now be negative in the editor. Automatic solar scheduling retries after permission or a cached location fix appears instead of waiting forever, and polar-region searches look ahead a full year. New pressure, humidity, and volume device-state triggers no longer default to matching the boolean value `true`.

## [0.19.25]

### Fixed
- Ultra dim could block taps on apps that reject obscured touches (sign-in sheets, permission dialogs, banking apps). GitHub/F-Droid builds get the trusted dim service path back; degraded installs now warn in the notification and offer a "Fix taps" shortcut.
- Geofence modes with a time window now fire when you are already inside the radius when the window opens. Location checks also request a real GPS fix on a locked phone instead of relying on stale last-known position.
- Location conditions (AtLocation) read the newest available fix and fetch a fresh one when it is stale.
- Wi-Fi toggles on Nothing OS 5.0 verify the real radio state and only fall back to the connectivity panel when the change did not apply.

## [0.19.24]

### Changed
- No app changes from 0.19.23. This is the production-track upload. Telephony stays optional, so devices without a radio can install.

## [0.19.23]

### Fixed
- Telephony is optional. Phone, SMS, and call-log modes still use those permissions on a device that has a radio. Devices without one can install the app.

## [0.19.22]

### Fixed
- Play policy: every sensitive runtime permission shows an in-app disclosure before the system prompt. Phone, SMS, call log, Bluetooth, and background location each ask only for the permission that feature uses.
- Play builds no longer declare the camera permission or the ultra-dim accessibility service. The flashlight uses the torch API, which does not need CAMERA. Ultra dim on Play uses the overlay permission.
- Play builds no longer declare full-screen intent. A pending unlock stays a heads-up notification. GitHub can still raise it over the lock screen when that permission is granted.
- System settings, Do Not Disturb, notification access, usage access, exact alarms, display-over-apps, and Glyph audio capture each explain what they use before Android's own screen.

### Changed
- The always-on automation notification says it is watching saved triggers. The special-use service descriptions match that.
- The Play settings note no longer links to a GitHub APK. The mode list no longer prints geofence coordinates.

### Added
- Fresh installs include Try it now: a manual trigger, a toast, and a short vibration, so the app can be checked without Shizuku or sensitive permissions.

## [0.19.21]

### Fixed
- No app changes — this release validates the repaired CI/release pipeline: bounded Gradle memory on self-hosted runners, a Google Maven mirror for dependency fetches (Maven Central rate-limited the fleet), the corrected flavored-APK artifact path, and an empty-keystore fallback to debug signing. The app binary is functionally identical to 0.19.20.

## [0.19.20]

### Fixed
- `OutOfMemoryError` on low-memory devices (0.19.19, Samsung A30 / Android 11, 192MB heap). Several unbounded allocations are now capped: the wallpaper and glyph-editor image imports decode sampled instead of full-resolution, the in-app browser destroys its WebView on exit instead of leaking it, `HttpRequest` actions drain at most 256KB of a response, and the shade refresh is debounced so notification bursts can't stack parcel-unpack churn. `largeHeap` is enabled for headroom on 3-4GB devices.

## [0.19.19]

### Fixed
- `OutOfMemoryError` in the notification listener (0.19.18, moto g23). The first read of a posted notification's extras unparcels the entire bundle, so one oversized parcel — chat history, embedded images — could exhaust the heap. Title, text and sender now degrade to empty when the parcel won't read, and the trigger still fires on package and category. Shade refreshes are serialized so concurrent reads can't stack the same spike.

## [0.19.18]

### Fixed
- `ForegroundServiceDidNotStartInTimeException` on `AutomationService` (Android 15, Xiaomi, reported against 0.19.12). A posted notification called `startForegroundService()` and then read the whole shade on the main thread, so the service could not call `startForeground()` before the platform deadline. The shade refresh now runs off the main thread. `AutomationService` and `PersistentMonitorService` also call `startForeground()` before Hilt injection, which previously ran first inside `super.onCreate()` and ate the same deadline on a cold start.

## [0.19.17]

### Added
- New Guide screen: how modes work (trigger / condition / action), a 4-step first mode, what runs with no setup vs one-time permission vs Shizuku, starter-mode recipes, and where templates and the execution log live. Reachable from first-run onboarding, Settings > More > How to Use, and the empty home screen.
- Bluetooth device control: "Disconnect Bluetooth device" (drops a connection, radio stays on) and "Forget Bluetooth device" (unpairs). The hidden system calls that Android blocks for normal apps run inside the Shizuku shell, which holds BLUETOOTH_PRIVILEGED; without Shizuku the actions report Shizuku-required instead of failing silently.
- Routine builder: multiple conditions now choose AND (all must match) or OR (any matches) with a one-tap selector — saved as Condition.And / Condition.Or and loaded back correctly when editing.
- Guide starter modes are now one-tap installs: "Quick silence" and "Bedtime" arrive enabled and ready to run; "Work focus" installs disabled until you set your Wi-Fi name, so it never fires on the wrong network.
- Four new actions from the MacroDroid/Automate gap analysis: HTTP request (GET/POST/PUT/DELETE — webhooks, Home Assistant, IFTTT), Shell command (runs inside the Shizuku user service — the escape hatch for force-stop, reboot, and everything Android blocks), Show toast, and Speak text (text-to-speech).
- Six more actions closing the competitor gap: Run mode (fires another manual mode — modes as subroutines; self-reference is rejected), Enable mode (enables/disables another mode), Reject call, Force stop app, and Expand status bar (the last three via Shizuku), and Speakerphone.
- Three sensor triggers round out the batch: Shake (a quick wrist-flip fires it; slow moves don't), Orientation (portrait/landscape transitions), and Proximity (covered in pocket / uncovered), all workable as pocket on/off automations. Plus Failed login requires a one-time device admin activation, and Intent received listens for broadcast actions from other apps.
- Five new triggers close the biggest trigger gaps: Headphones (connect/disconnect for wired, USB, Bluetooth and BLE — useful for “Do Not Disturb on the bus”), Media track changed (fires every time the now-playing song moves, optional player filter), App installed/removed (optional single-app filter), Intent received (listens for a broadcast action from other apps — pairs with the new Send broadcast action), and Failed login (device admin must be active). Send broadcast action sends a broadcast intent device-wide or scoped to one app, so two modes can talk to each other or to your automation frameworks.

### Changed
- Routine builder fits on one page when untouched: the IF/THEN headers shrink, and the Heads-up (notify) rules and Enabled toggle fold into the Advanced section.

### Fixed
- "Leave without saving?" no longer appears for a brand-new mode that was only viewed, scrolled, or rebuilt from scratch without edits.
- Play-store installs no longer see the "Allow restricted settings" sideload guide, which doesn't apply to them.
- Classic UI: the Modes title sat flush against the left edge on the home screen — it now keeps the same margin as other screens.
- Template library rows: the summary tags were clipped to one tag ("1 automation 1 action n…"); the tag row now scrolls instead.
- Templates that need hardware the phone doesn't have (Glyph lights on non-Nothing devices) no longer appear in the template library — same rule the action and trigger catalogs already used.
- Crash: SQLiteFullException (code 13) inside Room endTransaction on devices with a full disk. The audit, notification, journal, snapshot, and fire-claim tables now prune old rows on each write, and a genuinely full disk drops the row instead of crashing a background worker.

## [0.19.16]

### Changed
- Nothing-style titles and labels now use IBM Plex Sans (OFL) — the typeface Nothing's early identity derived from. The dot-matrix font is now reserved for big numerals, stats, and the onboarding hero, matching how sparingly Nothing OS uses it.
- Removed duplicate screen titles: the top bar carries the title; the shared hero, Settings, and the builder no longer repeat it.

### Fixed
- Mode detail top bar: six action chips crowded the title and clipped the delete icon off-screen. Share/Copy/Delete now live in an overflow menu.
- Automation graph: pinch zoom now anchors at the gesture centroid, pan release keeps fling velocity with decay, and cross-lane edges render as bezier flows.

## [0.19.15]

### Fixed
- Play review compliance: removed the `org.lsposed.hiddenapibypass` SDK — an API-bypass library broken by the new Android Runtime on Android 16. The reflective Shizuku calls it enabled (Bluetooth device connect, Wi-Fi tether) keep their try/catch and now report failure honestly where hidden-API enforcement blocks them.

## [0.19.14]

### Changed
- Classic UI style restyled: monochrome black-slate — pure black canvas, neutral gray surfaces with no blue tint, white/gray hierarchy, and zero color accent (Samsung Modes & Routines look). Replaces the soft-teal palette.
- Nothing device detection unified into `DeviceIdentity.isNothingFamily()`: checks manufacturer and brand for `nothing`/`cmf` — CMF phones now resolve to the Nothing style, replacing four duplicated manufacturer checks.

### Fixed
- Top bar title clipped under the status bar: the inset was applied inside the fixed row height — it now pads before the height.
- Classic top-bar title no longer forces the monospace face; it uses the normal sans type.

## [0.19.13]

### Added
- Settings → Feedback: a "Send feedback" dialog posts a typed message (plus app version, device model, Android version, and an optional contact email) to the developer's own endpoint — no account needed.
- Shizuku loss is now user-visible: a throttled heads-up notification fires when privileged access is lost — the binder dies (e.g. after an OTA) or the grant is revoked — from the persistent monitor watching the gateway status, from the shell factory when a privileged action can't resolve, and from the action executor on transport failures. It only alerts users who previously authorized Shizuku, taps through to the Shizuku app, and auto-clears once access returns.

### Fixed
- `ForegroundServiceDidNotStartInTimeException` (seen on Android 16/Xiaomi): `AutomationService` and `PersistentMonitorService` now call `startForeground()` in `onCreate()`, not just `onStartCommand` — the platform deadline runs from `startForegroundService()`, so a slow cold start could consume the window before the first intent arrived.
- Crash-report noise: `CrashReporting` no longer queues crashes whose cause chain contains `DeadSystem*` — those mean system_server was already dying, not an app bug, and the reports were noise.

## [0.19.12]

### Added
- New `Nothing feature` action (`set_nothing_feature`) exposing the live Nothing OS 5.0 flag catalog: AI notification summaries, Circle to Search, Essential Key controls (block, hold/double-tap voice), mistouch prevention, game-mode options, face unlock with mask, Private Space auto-exit, power-off verification, generative ringtone, cellular-on-boot, data collection, and ten Glyph light-stripe effect/brightness toggles. Each writes the real `nt_*`/`led_*` settings key — multi-namespace keys write every table — and verifies the read-back; unknown keys fail honestly. Requires Shizuku for silent toggles; opens Settings otherwise.

### Fixed
- Nothing OS 5.0 silent-command regressions: several privileged shell commands still exit 0 while changing nothing on the new build, so the executor now reads the real device state back after every shell write (polled read-back). A command that "succeeded" without applying now degrades to the matching settings panel instead of reporting a fake success.
- Mobile data used `svc data enable|disable`, removed in Nothing OS 5.0 (silent no-op). Now uses `cmd phone data enable|disable`, verified against `dumpsys telephony.registry`'s `mIsDataEnabled` — the `global.mobile_data` mirror no longer tracks the toggle on 5.0, and the app-side reader falls back to the per-sub `mobile_data<subId>` key when `READ_PHONE_STATE` isn't granted.
- Wi-Fi/Bluetooth shell fallbacks switched from undocumented `svc wifi`/`svc bluetooth` to `cmd wifi set-wifi-enabled`/`cmd bluetooth_manager`, verified against `global.wifi_on`/`bluetooth_on`.
- Nothing OS <=4.1 compatibility is retained: where the old `svc` commands were the working path (`svc data`/`svc wifi`/`svc bluetooth`), they're kept as error fallbacks tried only when the new `cmd` path fails — verification still applies, so a dead `svc` command on 5.0 can't fake a success.
- Refresh rate wrote Hz into `secure.peak_refresh_rate`, which on Nothing OS 5.0 is a static mode id — the write landed but the display never changed. The executor now writes the float ceiling (`120.1`) to `system.peak_refresh_rate`/`min_refresh_rate` with read-back, and the state reader checks the system table first.
- Airplane mode, battery saver (`global.low_power`), and data saver (`cmd netpolicy get restrict-background`) toggles get the same post-write verification; NFC verifies adapter state before reporting success and falls through to the NFC panel when `svc nfc` is killed (still the case on 5.0).

### Verified
- Nothing Phone 3 (A024), Nothing OS 5.0 `C5.0-260924-2115`, Android 16, Shizuku 13.6: location OFF/DEVICE_ONLY/BATTERY_SAVING/HIGH_ACCURACY, Wi-Fi on/off, mobile-data enable, battery saver on/off, AOD modes, auto-sync, auto-rotate, extra dim, font scale, refresh rate 60/120 — all verified against live device state. NFC correctly degrades to its settings panel.
- Nothing OS 5.0 adds a confirmation modal when toggling mobile data from the Quick Settings/internet panel — it's Nothing's UI, not an intent change; the `cmd phone data` shell path bypasses it.

## [0.19.10]

### Fixed
- Quick Settings tile taps crashed on Android 13 and below (`AndroidRuntimeException: Calling startActivity() from outside of an Activity context requires the FLAG_ACTIVITY_NEW_TASK flag`): tapping an unconfigured custom cycle tile launched the tile editor intent without `FLAG_ACTIVITY_NEW_TASK`, which the deprecated `startActivityAndCollapse(Intent)` path requires when called from a service context. The flag is now set at both tile launch sites instead of relying on each intent producer to add it.
- A tile tap could kill the whole app process: tile work runs in coroutines with no `CoroutineExceptionHandler`, so any unhandled throw (the NEW_TASK crash included) reached the default handler. The cycle-tile scope now carries a logging handler, the ultra-dim launch is wrapped, and the tile coroutine scope is cancelled in `onDestroy`.
- Flip-to-glyph could crash the app when the monitor service wasn't running: `FLIP_TO_GLYPH` wakes a cold process in the background, where `startForegroundService` throws `ForegroundServiceStartNotAllowedException` on Android 12+. The dispatch is now wrapped — the next flip edge retries.
- `SchedulingAutomationStore.dispatchRegistered` launched a foreground service unguarded while its sibling `dispatchRemoved` was already wrapped — same background-start crash risk if a store mutation ever runs behind the keyguard.
- "Notify before" alarms never posted: `AutomationAlarmReceiver` rebuilt the forward intent with only the automation id, dropping `EXTRA_LEAD_MINUTES` and `EXTRA_AUTOMATION_NAME` — the service read minutes=0, the re-check rule never matched, and the notification was silently skipped. All alarm extras are forwarded now.
- `AutomationService`'s coroutine scope had no `CoroutineExceptionHandler` — every trigger dispatch runs in it, so one throw from the engine or a notification helper would kill the process mid-automation. A logging handler now covers it.
- Update installs could never prompt: `UpdateDownloadReceiver` fired `installUpdate` from a background broadcast, and background `startActivity` calls are silently dropped on Android 10+. The installer launches directly while the app is foreground; in the background a high-priority "Tap to install" notification carries the installer PendingIntent instead.
- `WidgetUpdateReceiver` coroutine could crash the process on a Glance `updateAll` throw — both widget refreshes are wrapped now.

## [0.19.11]

### Fixed
- `BATTERY_CHANGED` (and every other background-delivered event) could crash the app with `ForegroundServiceStartNotAllowedException`: a broadcast reaches the monitor's receivers in windows where no service is foreground — between `onCreate` and `startForeground`, after a sticky-restart rejection, or in a cached process — so the `startForegroundService` dispatch threw. All dispatches now route through `Context.startForegroundServiceSafely`, which logs and drops the event; the next broadcast edge or app launch re-syncs state.
- `PersistentMonitorService` registered every receiver and started every monitor in `onCreate`, before `startForeground` ran — the same denial window as above, plus all that setup work counted against the FGS-start deadline on Android 15. Receivers and monitors now start only after the service is foreground (`ensureMonitorsStarted`), so no live receiver can ever dispatch while ineligible.
- `AutomationService.onStartCommand` called `startForeground` unguarded — a denial between the accepted dispatch and service bring-up crashed the app. It's now caught; the service stops before the FGS deadline instead of taking a `ForegroundServiceDidNotStartInTime` death.
- `AutomationService.maybeStop` read `activeJobs` outside its lock while job completions mutated it from `Dispatchers.IO` — a finishing job could stop a service that had just received new work. The emptiness check now runs under the same lock, and a mid-dispatch `onStartCommand` counts as live work (`inFlightCommands`) so a completion landing between the `when` dispatch and `trackJob` can no longer `stopSelf` early. The 10-second device-locked poll (`pollDeviceLocked`) is also tracked now — previously it ran untracked and a service stop could cancel it mid-poll, losing `DeviceLockedEvent`.
- `WidgetUpdateReceiver` launched Glance `updateAll` refreshes without `goAsync` — the broadcast returned instantly and a culled process skipped the widget update. The pending result is held until both refreshes finish.
- `BootWorker` kept its own `runCatching` copy of the FGS-start guard; both service starts now route through `startForegroundServiceSafely` like every other dispatch.
- `ModeControlReceiver` ran store reads/writes in a coroutine without `goAsync`, so the broadcast returned instantly and the process could be reaped before `mcp-response.json` was written. It now holds the pending result until the response lands.
- `MediaProjectionCaptureService` let a rejected `startForeground` propagate and crash the app mid-grant; a failed foreground start now drops the grant cleanly and the next capture request re-consents.

## [0.19.9]

### Fixed
- Crash on non-Nothing hardware when opening the config sheet for a glyph action: `glyphDesignTypes` filters out every design the hardware can't render, leaving an empty list that `first()` then threw `NoSuchElementException` on. The design-type selector is now hidden when the filtered list is empty.
- Device-state trigger defaults no longer crash if a spec ever ships an empty `values` list (`first()` → `firstOrNull()`).
- Release workflow now uploads R8 `mapping.txt` to Play (deobfuscation file) and attaches both variant mappings to the GitHub release, so crash reports from obfuscated builds are readable.

## [0.19.8]

### Added
- "Connect Bluetooth device" action. Turns the radio on, then pages a paired device until it connects or the chosen time limit (1, 2, 5, or 10 minutes) runs out. BLE devices connect directly through the public API; classic profiles such as headphones and some watches go through the Shizuku shell, which holds the privileged permission the app cannot. Without Shizuku those devices fail honestly instead of silently doing nothing. The "Reconnect watch" template wires it to a Bluetooth-disconnect trigger, so a dropped watch is retried on its own. Pick the device in the action before enabling the routine.

### Fixed
- Hotspot toggle never actually switched the AP: the action wrote `settings put global wifi_ap_state`, a legacy state mirror nothing reads — the shell reported success while the hotspot stayed off. The action now toggles the real tethered hotspot inside the Shizuku user service by calling the `tethering` binder (`ITetheringConnector.startTethering/stopTethering`) directly with `com.android.shell` as the calling package — the client-side `TetheringManager` can't be used because its `AttributionSource` keeps the app's package name, which uid 2000 doesn't own (`TETHER_ERROR_NO_CHANGE_TETHERING_PERMISSION`). Verified on Nothing hardware: the soft AP comes up tethered (wlan1 ↔ upstream) with the device's saved SSID/passphrase. `WifiManager.startTetheredHotspot` remains as fallback for builds without the `MAINLINE_NETWORK_STACK` gate. Without Shizuku it still opens the tether settings panel.
- Data Saver and master auto-sync toggles had the same false-success defect — `settings put global data_saver`/`auto_sync` write dead keys nothing reads. Data Saver now runs `cmd netpolicy set restrict-background` via Shizuku, auto-sync calls `ContentResolver.setMasterSyncAutomatically` inside the user service (shell uid holds WRITE_SYNC_SETTINGS). Both now report a real failure instead of a phantom success when Shizuku is missing.
- Data Saver conditions never fired: the state monitor read the same dead `data_saver` key. It now reads `ConnectivityManager.restrictBackgroundStatus` (with `ACTION_RESTRICT_BACKGROUND_CHANGED` + poll for transitions), snapshot restore routes through the Data Saver action instead of a generic dead write, and the app manifest gains ACCESS_NETWORK_STATE so the real read doesn't throw.
- Mobile-data snapshots read the stale `global.mobile_data` key, which per-subscription builds (API 26+) store under `mobile_data<subId>` — the reader now uses `TelephonyManager.isDataEnabled`, matching the device-state monitor.
- "Bluetooth connected" conditions could never match: the state reader counted *paired* devices as connected and compared the trigger's device name against the phone's own adapter name. It now asks BluetoothManager for the real connected set (headset/A2DP/GATT/LE-audio profiles) and reports the connected remote device's name.
- "Stay awake while charging" did nothing on wall chargers: the action wrote plug bitmask 2 (USB only); it now writes 7 (AC + USB + wireless), matching the platform dev option.
- Airplane-mode snapshot restores wrote the `airplane_mode_on` key, which doesn't drive the radio toggle — restores now go through the same `cmd connectivity airplane-mode` path as the action.
- "Clear notifications" reported success while only cancelling the app's own posts (`NotificationManager.cancelAll` can't touch other apps). The action now goes through the bound NotificationListenerService and reports permission required when notification access isn't granted.

## [0.19.7]

### Added
- Geofence deactivation policies: a location mode can now end manually (default), on the opposite edge ("End when I leave" / "End when I arrive"), or gated on live position. A gated end checks where the phone actually is — "inside" or "outside" the circle, your choice — before deactivating.
- Pending-end notification with actions: when a gated end can't run yet you get a heads-up with "End now" (always wins) and an inline snooze — type any number of minutes, or let the configured interval (default 15) re-check automatically. Re-checks are alarm-scheduled and bounded so a dead GPS can't loop forever.

### Fixed
- Geofence modes silently never fired in the background: registration only verified foreground location, and GMS happily accepts a fence it will never deliver without "Allow all the time". The geofence config screen now shows a background-location requirement card that deep-links to system settings (Android 11+), and the monitor logs when a fence is registered without it.
- Lifecycle geofences now register the inverse edge too — an ENTER mode ending on EXIT actually receives the EXIT event (previously a geofence mode could never auto-end at all), and the initial-trigger mirrors the registered edges so a fence registered while already inside/outside reports that immediately.

## [0.19.6]

### Fixed
- Play in-app updates downloaded but never installed on their own: the flexible sheet dismissed after confirmation and no install-state listener was registered, so `completeUpdate()` only ran on the next cold start — the app kept running the old version until a manual relaunch. Install state is now observed; the update applies as soon as the download finishes (Play's install overlay + restart), the listener re-arms on resume mid-download, and a stalled Play consent pause (e.g. metered data) relaunches the sheet instead of silently waiting.

## [0.19.5]

### Fixed
- Settings restored while the phone was locked were silently reverted by Nothing OS at the next unlock — most visibly Extra Dim, which a mode ending overnight switched off correctly only for the platform to switch it back on the moment the user unlocked. Successful setting writes executed under the keyguard are now queued and replayed on `USER_PRESENT`, after the platform's re-assert, so the mode's final state wins. Covers snapshot restores and explicit end actions for all settings (Extra Dim, DND, brightness, auto-brightness, and the rest).
- Mode-end failures are no longer invisible: snapshot-restore, end-action, and unlock-replay failures are recorded in the activity log (`ACTION_FAILED` with the action and reason), and background cancellation propagates instead of being swallowed.

## [0.19.4]

### Fixed
- Armed routines surfaced as the system "next alarm" in the status bar, quick settings, and ambient display while remaining invisible in the Clock app — a phantom alarm that couldn't be traced. `setAlarmClock` marks alarms as user-facing; routines now use `setExactAndAllowWhileIdle` — equally exact and Doze-safe, without the publication. Alarms re-arm through the new path automatically on app update.

## [0.19.3]

### Fixed
- Mode detail "When it ends" rows led with the mode-time action and buried the end behaviour in the subtitle. The title now shows the outcome (explicit end action, reverts to previous value, or keeps the mode's value) with "While active: …" as context.
- Crash on background sticky restarts: `PersistentMonitorService` threw `ForegroundServiceStartNotAllowedException` when the OS restarted it while the app was backgrounded. It now stops gracefully and returns on the next eligible start.
- Crash in the app pickers when a package exposes multiple launcher activities — duplicate LazyColumn keys. Apps are now deduplicated by package name.
- Deleting a mode from the detail screen had no confirmation — a single mis-tap destroyed it permanently. Now gated behind a confirm dialog.

## [0.19.2]

### Fixed
- Time and window triggers silently stayed inexact (up to a 1-hour slide under Doze) when `SCHEDULE_EXACT_ALARM` was granted after the alarms were already armed. The app now detects the grant on process start and on returning to the app, and re-arms all armed automations via `setAlarmClock`.
- Pending-unlock alert could not wake the screen: `ACQUIRE_CAUSES_WAKEUP` wakelocks hit the `TURN_SCREEN_ON` appop, which Nothing OS locks for background apps. The notification now also carries a full-screen intent (the sanctioned wake-over-lockscreen path); when `USE_FULL_SCREEN_INTENT` isn't granted it degrades to the existing heads-up.

## [0.19.1]

### Fixed
- Startup crash on Play builds: `PlatformInAppUpdate` was constructed as an activity field, so `AppUpdateManagerFactory.create()` called `getApplicationContext()` before attach — NPE in `MainActivity.<init>` on every cold start. Now lazy; first use is `check()` in `onCreate`, still before STARTED for `registerForActivityResult`.

### Added
- Post-crash report prompt: crashes are always queued locally; on next launch users without crash reporting enabled see the error and can send or discard it explicitly. Queue capped at 10 reports.

## [0.18.0]

### Added
- Ultra-dim overlay is now hosted by an optional accessibility service as a trusted `TYPE_ACCESSIBILITY_OVERLAY` — touches pass through cleanly (sign-in sheets, permission dialogs, account pickers keep working) at any intensity; falls back to the regular overlay when the service is off
- Live ultra-dim control: persistent notification with -10% / +10% / Turn off actions plus a floating slider panel with a "Reset" snap-back to the mode-configured level — adjust without editing the mode
- Ultra-dim overlay now sizes to the real display bounds (covers nav bar, status bar, cutout) and re-sizes on rotation
- "Enable tap-friendly dimming" affordance in the ultra-dim action config opens accessibility settings

### Fixed
- Android 15 boot crash: BOOT_COMPLETED can no longer start `specialUse` foreground services — service starts now hop through an expedited WorkManager job, which is exempt
- Deprecated `decorFitsSystemWindows` dialog parameter removed (Compose 1.8 edge-to-edge readiness); widget config activity now calls `enableEdgeToEdge()`

## [Unreleased history]

### Added
- Universal capability warning layer: catalog badges, pick-time warning with per-gap "Fix it" deep links, Shizuku-state-aware guidance, builder save summary, and fire-time heads-up notification for lost requirements
- Priority conflict resolution in the engine: higher-priority modes claim settings and suppress lower-priority conflicts, with `SUPPRESS_CONFLICT` audit events
- Exact-alarm runtime prompt in Time/TimeWindow trigger configuration
- `ConflictAndRestoreTest` coverage for priority conflict suppression
- Full Nothing OS visual overhaul merged from `proxmox-20260905-185035`:
  OLED black canvas, dark `#161616` cards, dot-matrix (Doto) hero type,
  red accent for toggles/FAB/selected dots, 24-28dp rounded cards and
  sheets, monochrome icon chips, and Nothing-style top bars with a
  circular back button
- Glyph Toys system integration: required `toy.image`/`toy.introduction` metadata, `GlyphToysBridge` to enumerate toys + open the Nothing OS manager/AOD-picker/timeout screens, system section on the Glyph Preview screen
- Glyph reset semantics: modes auto-clear glyph output on window end, "Glyph off" catalog action, TURN OFF control on Glyph Preview
- New `ActionResult.NeedsUserAction`: shell actions without Shizuku now open the matching system panel (Wi-Fi connectivity, mobile data, Bluetooth, airplane, hotspot, NFC, data saver, battery saver, auto-sync, AOD, location) instead of silently failing
- Per-action requirement hints shown in the action config sheet (Nothing hardware, Shizuku, permissions, panel fallback)
- Friendlier glyph config: preset dropdown, zone selector, matrix on/off/custom modes
- New `NothingPickers` components: wheel time picker, calendar date picker, timezone field (device default + searchable list + raw-id advanced input), large neutral day selector
- Settings: Manage button on every permission row so access can be granted and revoked from the app; restricted-settings guidance for sideloaded installs (App Info → Allow restricted settings)
- Settings: full Shizuku flow — Get Shizuku (Play/GitHub), Open Shizuku, Authorize, per-status guidance
- Builder: Save / Discard / Cancel exit dialog, Advanced section with Enabled toggle + Priority, Enabled is now persisted per mode
- Catalogs: multi-select with ADDED state and sticky Done bar (no auto-close after one pick)
- Trigger config: trigger-type picker dialog (grouped list) replaces the inline chip grid

### Fixed
- System back and back-swipe gesture now show the unsaved-changes dialog instead of silently leaving the builder
- TimeWindow trigger/condition use real time pickers and a timezone dropdown instead of raw text fields
- Long TimeWindow descriptions no longer include the timezone when it matches the device zone

## [0.15.0]

### Added
- App-name resolution everywhere: package IDs like `com.whatsapp` render as "WhatsApp" in trigger descriptions, the recent-notification picker, and the execution log
- Notification trigger fields carry explanations (title/text/sender/group-conversation matching) and the recent-notification picker
- Device-state triggers show live "Now:" values; thermal trigger explains its 0–6 severity scale
- Settings: Creator Profile (display name, handle, email, GitHub) feeds the publish sheet; Interface style selector explains itself; Shizuku section explains what it is and why it is optional
- Onboarding explains Shizuku in plain language and installs it from the Play Store
- Engine: `endAutomation()` + service-side removal dispatch so deleted or disabled modes restore snapshots and deactivate
- `rememberAppLabelResolver()` shared app-label cache
- Unit coverage: 10 new matcher tests (battery crossings, POWER bridge, phone-number formats, overnight windows) and 11 canonical-JSON tests

### Changed
- Community library is the sole template source — featured templates section removed
- Template install sheet lists the trigger and every action, flattening groups; capability summaries are human-readable
- Catalog requirement badges use readable words (CALENDAR, NOTIFICATIONS, USAGE ACCESS); filter chips are labeled
- Builder: Enabled toggle is always visible (moved out of Advanced); Save bar only appears when dirty; action grouping and deletion use icons; Create is disabled until a mode has an action
- Execution log shows mode names instead of IDs, plain event names, full stat labels, and pagination
- Glyph config is one combined sheet with a design-type selector and live matrix thumbnails on every picker entry
- Millisecond fields replaced by seconds/minutes or named presets (dwell delay, blink speed, glyph timeout, wait)
- Action/trigger summaries humanized — no more DND/AOD/app(s)/raw-enum output
- Mode detail shows consistent enabled state and clickable numbered action rows; share exports a real `.nothingmode.json` file
- Shizuku install flow prefers the Play Store, with GitHub releases as fallback

### Fixed
- Editing an action inside a group no longer deletes the whole group
- Day-filtered overnight windows deactivate on the correct day instead of staying active forever
- Wi-Fi-connected modes end on disconnect; network hops end SSID-filtered modes correctly
- Deleting or disabling an active mode restores snapshotted settings instead of leaving them stuck
- A malformed geofence no longer aborts rescheduling of every other automation on boot
- Cooldown is consumed only when a mode actually fires — manual runs, condition-blocked candidates, and window ends no longer burn it; window ends also bypass conditions
- Engine access is serialized, removing snapshot races between simultaneous triggers
- PendingIntents carry unique data URIs — hashCode collisions can no longer overwrite scheduled alarms
- Stale "starting soon" notifications re-check that the rule still exists before posting
- Battery triggers fire on threshold crossings even when broadcasts skip levels
- Geofence dwell delay actually reaches the geofencing request
- Legacy POWER connectivity triggers bridge to the charger event; phone-number filters match E.164 and national formats
- Import hash check no longer rejects valid files (canonical JSON now matches `JSON.stringify` exactly)
- No more false "this may not run" warnings for device-state triggers and monitor-backed capabilities
- Row subtitles wrap to two lines instead of truncating mid-word

## [0.10.0]

### Added
- Full Glyph SDK integration: per-device channel maps, structured frames, marquee, 15+ visual presets
- 6 new Glyph action types (GlyphAnimate, GlyphProgress, GlyphText, GlyphScrollingText, GlyphPreset, GlyphTurnOff)
- GlyphToy service for Glyph Matrix toy integration (Phone 3, 4a Pro)
- NotificationListenerService for notification triggers
- PhoneStateReceiver for call/SMS triggers
- ConnectivityReceiver for WiFi/BT state triggers
- GeofenceMonitor + GeofenceReceiver for location-based triggers
- PersistentMonitorService for continuous battery/screen monitoring
- UsageStatsMonitor for foreground app detection
- Automation edit flow (edit/{id} route, pre-populate name)
- Permission detection: UsageAccess, LocationPermission at runtime
- Settings UI: Usage Access + Location permission rows
- CapabilityResolver: real permission checks for TRIGGER_APP_OPENED, TRIGGER_GEOFENCE
- AndroidStateProvider: WiFi SSID, Bluetooth device name, foreground app
- TriggerEvent.GeofenceTriggered + TriggerMatcher support
- play-services-location dependency
- Comprehensive TODO.md, TASKS.md, PROGRESS.md, DECISIONS.md

### Fixed
- SwipeToDismissBox API replaced with delete icon on automation cards
- Smart cast issues in RealActionExecutor resolved with local variables
- DEVICE_25131 unresolved reference mapped to Glyph.DEVICE_25111
- Compilation errors: ToyService uses provider instead of direct SDK
- PhoneStateReceiver: ACTION_PHONE_STATE string constant
- AutomationNotificationListener: unused import removed
- store.get() returns Automation? not Flow — direct call in ViewModel
- Lint: @SuppressLint for BLUETOOTH_CONNECT/VIBRATE
- Lint: ObsoleteSdkInt check removed (minSdk 28 >= O 26)
- Lint: USE_EXACT_ALARM moved to app manifest (targetSdk 36)
- Lint: camera uses-feature declared optional

### Changed
- nothing-integrations: SDK jar changed from implementation to api for transitive visibility
- Nothing OS visual system: outlined monoline icons, theme-aware dot grid, 16 dp bottom sheets, zero-elevation cards, custom checkbox/radio, text-based manual RUN action

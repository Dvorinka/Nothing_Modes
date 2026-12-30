# Competitor feature-gap analysis — MacroDroid & Automate

## Samsung SM-A336B free-alternative audit (2026-12-30)

Installed from Google Play and exercised on the connected Samsung SM-A336B (Android 16, One UI):
MacroDroid 6.3.6, Automate 1.54.0, Flowroid 1.0.x (14-day trial), AutomateIt, Rulomi, IFTTT and
HTTP Shortcuts, alongside Samsung's built-in Modes and Routines. Tasker was skipped because it is
paid on Play; E-Robot is no longer listed for this device/region.

Observed product differences worth wiring into Nothing Modes:

- **Flowroid** exposes the phone as an authenticated local HTTP server (API keys, inbound
  webhooks, discovery) and keeps secret variables encrypted with the Android Keystore. It also
  has an on-device/own-key AI assistant and runs flows from Quick Settings tiles and shortcuts.
- **HTTP Shortcuts** focuses on request/response workflows: response bodies become variables,
  with scripting, categories, directories and import/export. Nothing Modes already had outbound
  HTTP requests and variables, but discarded the response; the response body/status capture was
  implemented in this pass.
- **Rulomi** generates routines from one sentence using an on-device parser or optional AI,
  shows a review plan with permission explanations, offers optional restore-after timers and a
  per-routine run-frequency cap, and surfaces battery-optimisation/next-alarm diagnostics.
- **MacroDroid** adds an AI Macro Builder, Action Blocks (reusable shortcut blocks), stopwatches,
  cell-tower triggers and a system log. Its core trigger/action catalog is already covered by the
  original extraction above.
- **Automate** keeps its flowchart model, App start inspect examples, community flows and Drive
  backup; its block catalog remains broader than ours, especially around variables and files.
- **AutomateIt** keeps a Rules Market and simple trigger/action rules; its legacy UI has limited
  accessibility-tree support on Android 16, but it still runs. **IFTTT** requires an online
  account, so cloud-applet testing was not performed without signing the user's account in.
- **Samsung Modes and Routines** already provides a Discover template gallery, routine history
  and a separate Modes/Routines split; our starter templates and audit history cover much of the
  same ground, but its Discover surface is worth watching.

Implemented from this audit in the current branch:

- **Local API server + Local API webhook trigger** (Settings > Local API server, URL/API key/rotate key, `X-API-Key` or `?key=`).
- **HTTP response/status capture into variables** on HTTP request actions.
- **Natural-language routine drafting with review** - a deterministic on-device English parser builds an editable Mode/Routine draft with warnings for unrecognized clauses, can save directly or open the populated builder.
- **Keystore-backed secret variables** - AES-GCM encrypted at rest with an Android Keystore key, masked in the Variables inspector, and excluded from plain and encrypted backup exports.
- **JSON field extraction** - new action plus path helper supporting dot keys, array indexes and bracketed keys (`choices[0].message.content`, root `$`).
- **Per-routine frequency presets** - Off, 5m, 15m, 1h, 6h and Once a day, stored as cooldown.
- **Monitoring diagnostics card** - Permission Health shows battery-optimisation exemption, exact-alarm access and the next system alarm.
- **Broader authenticated Local API** - `GET /api/state`, `GET /api/modes`, `POST /api/run?id=<mode-id>` (also JSON body `id`), with other paths dispatching webhook triggers.

Verified end-to-end on the Samsung device: Local API returned 401 without the key, 200 for `/api/state`, `/api/modes` and `/api/run?id=starter-try-it`, and 400/404/405/409 for missing/unknown/disabled/method cases; a secret variable was stored as `enc1:` ciphertext in preferences and masked in the inspector; the Describe flow produced a reviewed draft and opened it populated in the builder. The server was switched back off and the test variable deleted after testing.

No high-value candidates from the six-item shortlist remain open. Broader follow-ups from the wider audit (cloud AI drafting, Action Blocks, cell-tower triggers, stopwatches, system log) were not part of this pass.


Source: extracted on-device (Nothing Phone 3, A024) on 2026-11-01.
- MacroDroid `com.arlosoft.macrodroid`: 212 actions / 128 triggers / 87 constraints, enumerated from string-resource pairs (`X` + `X_help`).
- Automate `com.llamalab.automate`: 421 building blocks, enumerated from bundled `assets/en/help/block/*.html`.
- Ours: ~60 actions, ~20 triggers, ~35 conditions (incl. And/Or/Not).

## Structural lessons

| Their model | Ours | Gap |
|---|---|---|
| Variables everywhere — every block reads/writes named values | No variable system | **The** strategic gap. Most of their long tail (text manipulation, JSON parse, dialogs, pickers, compare values) is "variable plumbing" |
| If/Else, loops, fork/parallel fibers, subroutines, failure-catch | Group + conditions only | A "Run mode" action + per-action continue-on-error covers ~80% without a flowchart UI |
| Constraint logic AND/OR/XOR | And/Or/Not — parity since vc42 | Done |
| Plugin host (Locale/Tasker API) | None | Lets existing Tasker plugins run in our modes — real interop win |
| Default-assistant trigger | None | Long-press power → run a mode. Nobody else does this cleanly; differentiator |

## Tier 1 — cheap, high value

> Tier 1 is now complete. Entries below are kept as historical comparison and marked where shipped.

- ~~**HTTP request action** (method/url/headers/body)~~ — implemented, including custom headers.
- ~~**Run shell command (Shizuku)** action~~ — implemented through `PrivilegedShell`.
- ~~**Run / enable / disable mode** action~~ — implemented.
- ~~**Toast** and **Speak text (TTS)** actions~~ — implemented.
- ~~**Headphones connected trigger**~~ — implemented.
- ~~**Shake / orientation / proximity triggers**~~ — implemented through `SensorStateMonitor` and device-state edges.
- ~~**App installed / removed trigger**~~ — implemented.
- ~~**Reject / end call** action~~ — implemented through the Shizuku input-keyevent path.
- ~~**Media track changed** trigger~~ — implemented.
- ~~**Send broadcast / intent action** + **intent-received trigger**~~ — implemented.
- ~~**Sunrise/sunset** option on the time trigger~~ — implemented as a repeating Solar trigger with offsets and optional fixed coordinates.
- ~~**Failed-login trigger**~~ — implemented on GitHub/F-Droid builds with device admin.

## Tier 2 — moderate

- **Variables** (set, compare, substitute into notification text/conditions). Gate behind "Advanced" — the moment this lands, most remaining MacroDroid actions become expressible.
- **Notification interact / snooze / reply** — deeper `NotificationListener` control beyond clear.
- **NFC tag scanned trigger** — Nothing phones have NFC; foreground dispatch or reader-mode.
- **Take photo / record audio** — camera + `MediaRecorder`.
- **Continue-on-error** flag per action (their failure-catch).
- ~~**Ambient light**~~ — implemented as coarse dark/dim/bright device-state edges. Pressure and humidity are implemented as integer device-state edges where hardware exists; pedometer and significant-motion sensors remain open.
- **Activity recognition** (still/walk/run/drive) — needs Play-services permission, popular MacroDroid trigger.
- **Wi-Fi connect-to-SSID**, USB/BT tether toggles, preferred network type (5G/LTE) — all via Shizuku shell.
- **Locale/Tasker plugin host** — run Tasker plugins inside our modes.
- **Ask-before-run dialogs** (confirm/choice dialogs as actions).
- **QR generate / scan**, OCR (ML Kit), read/write file, screenshot-content checks.
- **Signal-strength / cell-tower** triggers and conditions (weak Wi-Fi → mobile data).
- ~~**Doze/idle**~~ — implemented as a device-state trigger. **Work-profile quiet mode** and **AppOps set** remain Shizuku one-liners.

## Tier 3 — defer or skip

- Full accessibility UI-interaction engine (click-by-coords, inspect tree, type into fields) — biggest scope, own milestone.
- Cloud storage (GDrive/OneDrive), FTP, local HTTP server, cloud messaging.
- Weather provider — possible via open-meteo (no API key) but adds a network dependency for a trigger.
- Foldable hinge, IR blaster, heart-rate, hotword, Wear OS/Pebble, CM profiles — N/A on Nothing hardware.
- Arrays/dictionaries/JSON manipulation — lands with variables.

## Reviewer Bluetooth ask — resolution

| Ask | Status |
|---|---|
| Disconnect from Bluetooth | Shipped — `DisconnectBluetoothDevice` (vc42, Shizuku) |
| Forget the Bluetooth | Shipped — `ForgetBluetoothDevice`/`removeBond` (vc42, Shizuku) |
| Do not connect to Bluetooth | **Covered by Forget** — Android has no public "blacklist but keep bond" API. Per-profile `setConnectionPolicy` via reflection is fragile across skins; revisit only if a concrete need survives unpairing |

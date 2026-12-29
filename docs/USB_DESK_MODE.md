# USB desk mode

A small, reversible slice for leaving the phone face-up by a laptop while the
physical panel is dark enough to sleep. It composes existing Nothing Modes
building blocks; it does not replace Ultra Dim or change its active PR/release.

## What it does

The built-in **USB desk mode** starter is a lifecycle MODE that:

- installs disabled and runs only from the charger trigger when Android reports
  `BatteryManager.BATTERY_PLUGGED_USB`;
- offers exactly one display option at install time, filtered by what the
  current device/build can satisfy:
  - **Brightness** - adaptive brightness off plus brightness 26 (both restored);
  - **Extra Dim** - `reduce_bright_colors_activated` on (previous value restored);
  - **Ultra Dim** - 50% dim overlay (previous overlay level restored; cannot be
    combined with a brightness action in the same plan).
- snapshots every previous display value before writing, waits for a write
  result, and verifies the restore read-back;
- posts an active quick-controls notification with **Restore display** and a
  **Stop** escape hatch;
- ends and restores on unplug, non-USB power source, disable/delete, or
  **Restore display** from the notification, Quick Deck, detail screen, or
  quick-control surface.

### USB charging is not a trusted computer

Android exposes the power source class (`USB`, `AC`, `WIRELESS`, `DOCK`), not
the identity of the host on the other end of the cable. A USB wall charger can
report `USB`; a laptop USB port can too. This mode therefore says "Android
reports USB power", never "trusted computer". The comparison is testable:

| Connection | `EXTRA_PLUGGED` | USB desk mode |
|---|---|---|
| USB wall charger | `BATTERY_PLUGGED_USB` | may activate; host is unknown |
| Laptop USB data + power | `BATTERY_PLUGGED_USB` | may activate; host is unknown |
| AC charger | `BATTERY_PLUGGED_AC` | does not activate |
| Wireless charger | `BATTERY_PLUGGED_WIRELESS` | does not activate |
| USB OTG data-only device | not powered / `0` | does not activate |
| USB data link without charging | no USB power event | does not activate |

If the build later needs "trusted computer only", that requires an explicit
host authentication handshake; do not infer it from USB charging.

## Manual pause and reconnect semantics

`Restore display` (or a pause action while active) does all of the following:

1. restores every display setting captured for this run, in overlay -> Extra
   Dim -> brightness -> adaptive brightness order;
2. ends the active mode row but keeps the automation armed;
3. records a connection-scoped pause (`usb_desk_connection` SharedPreferences),
   independent of the generic `pausedUntilMillis` timer;
4. keeps that pause over duplicate USB-connected broadcasts, app/process
   death, and service restart;
5. clears the pause only when the power source is no longer USB power
   (unplug, or switch to AC/wireless/dock). The next USB connection rearms and
   can apply again.

If a restore cannot write a setting, snapshots are kept, a restore-needed
notification is posted, and the next restore attempt retries the remaining
keys. If applying a mode fails halfway (for example permission denied on the
second action), the already-applied changes are rolled back from snapshots, the
mode is not activated, the connection is paused, and the failure remains in the
execution/audit trail.

### Process death

- Paused override: persisted in SharedPreferences; a restarted monitor keeps
  the override while USB remains attached.
- Active mode: a monitor restart sends an initial charger observation. Since
  process death can drop the Ultra Dim overlay or leave settings out of sync,
  an active USB desk mode is restored and paused for that connection instead of
  being trusted as still applied. Unplug/replug rearms it.
- Boot/service startup while USB is already attached and no mode is active:
  the initial observation starts an enabled, armed, unpaused USB desk mode if
  its capabilities are present.

## Quick-control interface

### Audit of the existing surfaces

| Surface | Current role | Finding |
|---|---|---|
| `tools/mcp-usb.py` + `ModeControlReceiver` | Debug USB bridge: list/get/save/validate/explain/run/delete, broad JSON mode authoring | Not suitable as a narrow quick-control API: it writes modes, can express shell/privileged actions, and returns from logcat. It is now additionally protected by `android.permission.DUMP` in the debug manifest, but remains a developer bridge, not the approved quick-control contract. |
| `tools/quick-controls.py` + `QuickControlReceiver` (new) | Narrow USB desk quick controls | Debug only, explicit receiver protected by `DUMP`, fixed command allowlist, approved mode allowlist, structured JSON response, no shell/filesystem/arbitrary mode write command. |
| Home widgets (`NothingModesWidget`, `SingleAutomationWidget`) | Tap runs a Broad `QuickActionTrigger.run` (`ACTION_MANUAL`) | Run-only; no state read or restore. Single widget also runs lifecycle modes as a manual start, which is not a restore path. Kept unchanged. |
| Active / restore notifications | `ModeControlsReceiver` (not exported) -> `AutomationService` | Active USB desk notification now exposes one-tap **Restore display**; restore-needed notification uses the same manual-restore path. |
| Quick Settings tiles and Quick Deck | Cycle tiles + Quick Deck active card | Quick Deck active card's End and pause actions now end a USB desk mode through the same manual restore + connection-pause path. Existing generic tiles remain unchanged; no new exported tile is required for the escape hatch. |
| Quick actions / shortcuts / NFC | `QuickActionTrigger.run` | Run-only. No new mutating exported receiver was added for shortcuts. |

### Security model

- **Local**: reachable only through a USB-attached adb shell (or system) on the
  device; no network listener, no cloud endpoint.
- **Opt-in**: only present in debug builds (`app/src/debug`) and only while USB
  debugging is enabled by the user. Release builds do not contain
  `QuickControlReceiver`.
- **Authenticated**: the broadcast is an explicit component protected by
  `android.permission.DUMP`. Regular third-party apps do not hold it; an
  authorized adb host does. No bearer token is placed in an Intent or log.
- **Narrow**: only modes that are both USB desk modes (`isUsbDeskMode`) and
  opted into quick actions (`quickAction`) are approved. There is no command to
  save/delete modes, run shell commands, change settings, or read files.
- **No secrets in messages**: requests contain a command, an optional approved
  mode id, and an opaque request id. Responses contain app mode metadata,
  capability status, and power/active/pause state. They are read from the
  debug app's private cache with `adb run-as`, not from a public file.

### Commands and response shape

Host helper:

```bash
python3 tools/quick-controls.py discover
python3 tools/quick-controls.py state
python3 tools/quick-controls.py start <mode-id>
python3 tools/quick-controls.py end <mode-id>
python3 tools/quick-controls.py restore-display <mode-id>
```

Direct transport (debug build only):

```bash
adb shell am broadcast -n com.tdvorak.nothingmodes.debug/com.tdvorak.nothingmodes.agent.QuickControlReceiver \
  --es command discover --es request_id demo1
```

The response is JSON written atomically to
`cache/quick-control-response.json`:

```json
{
  "ok": true,
  "code": "STARTED",
  "message": "Mode started.",
  "requestId": "demo1",
  "state": {
    "usbPower": true,
    "connectionPaused": false,
    "chargingSource": "usb"
  },
  "mode": {
    "id": "starter-usb-desk",
    "name": "USB desk mode",
    "type": "MODE",
    "enabled": true,
    "status": "ARMED",
    "active": true,
    "snapshotsPending": true,
    "usbPower": true,
    "connectionPaused": false,
    "requiredCapabilities": ["action_set_auto_brightness", "action_set_brightness"],
    "missingCapabilities": {},
    "capabilityReady": true,
    "allowedActions": ["end", "restore_display"]
  }
}
```

`discover` returns `modes` and `state`; `state` returns the same current view.
`start` runs the same engine path as a user tap under the shared lifecycle
mutex (not a background foreground-service start, which Android 12+ rejects
from a shell broadcast), posts the normal result/controls notifications, and
returns only after checking the active-mode row and action results. `end` /
`restore_display` call the manual-end path directly, cancel the controls card,
and confirm that the active row is gone and no snapshots remain. Every failure
is `ok: false` with a stable `code` and a human message, plus current `state`
and the target mode's actual state/capability details.

Structured codes:

| Code | Meaning |
|---|---|
| `UNKNOWN_COMMAND` | command not in the fixed allowlist |
| `MODE_NOT_APPROVED` | missing id, not a USB desk mode, or `quickAction` is off |
| `MODE_DISABLED` | automation is not enabled and ARMED |
| `CAPABILITY_MISSING` | derived requirements are unmet; see `missingCapabilities` |
| `USB_POWER_REQUIRED` | Android does not currently report USB power |
| `CONNECTION_PAUSED` | manual override active for this connection; unplug/replug first |
| `RESTORE_REQUIRED` | pending snapshots must be restored before a new start |
| `ALREADY_ACTIVE` / `ALREADY_RESTORED` | idempotent success |
| `STARTED` / `ENDED` / `RESTORED` | confirmed success |
| `START_FAILED_PAUSED` | apply failed, rollback ran, connection is paused |
| `START_NOT_CONFIRMED` | no active row/outcome or action failed without a paused rollback |
| `RESTORE_FAILED` | active row gone but snapshots remain; retry/use notification |
| `RESTORE_TIMEOUT` | active row still present after the restore request |
| `INTERNAL_ERROR` / `NO_RESPONSE` | unexpected exception or host saw no reply |

## Play and GitHub build differences

- **Play**: `app/src/play/AndroidManifest.xml` strips
  `DimOverlayAccessibilityService`. Ultra Dim still works through the
  `SYSTEM_ALERT_WINDOW` overlay permission (untrusted-host touch caveats from
  Ultra Dim apply). The install sheet treats the accessibility host as
  satisfying Ultra Dim only when it is actually available/declared.
- **GitHub**: keeps the accessibility host. If it is enabled, Ultra Dim can be
  offered even when overlay permission is not granted; brightness and Extra Dim
  still depend on their own permissions/Shizuku. Screenshot triggers and install
  permissions also differ per build, unrelated to this mode.
- **Extra Dim**: needs `WRITE_SECURE_SETTINGS` (Shizuku or granted via adb);
  the install sheet disables that option when unavailable.
- **Brightness/adaptive brightness**: needs `WRITE_SETTINGS`; the option is
  disabled when unavailable.
- **Notifications**: active/restore actions need notification permission and
  the controls channel; disabling notifications does not disable the mode or
  the Quick Deck/detail escape hatches.

## Safe escape hatch and rollback

- **Restore display** from the active notification ends the mode, restores all
  snapshots, and pauses this connection until unplug/replug.
- **Stop** from the active notification ends the mode and disables the
  automation.
- **Quick Deck**: active card End or pause buttons route USB desk modes to the
  same restore + connection-pause path.
- **Restore needed**: if a setting write was refused, the notification remains
  with a restore action and the audit trail records `not restored: <keys>`.
- **Full rollback**: disable or delete the USB desk mode in Nothing Modes; the
  existing lifecycle cleanup calls `endAutomation`, restoring snapshots. To
  roll back the feature code, revert this change set; `QuickControlReceiver`,
  `tools/quick-controls.py`, and the template entry are isolated, and the
  debug receiver permission tightening is independent of Ultra Dim PR #120.

## Test coverage in this tree

Unit tests (JVM, no phone): `UsbDeskModeTest` covers brightness + adaptive
brightness restore, manual pause survival across duplicate events and a new
engine instance, process-restart restore/pause, initial observation start,
permission denial rollback, failed restore reporting, unrelated power sources,
and Extra Dim restore. `QuickControlPolicyTest` pins approval, allowed-action
lists, and structured blocker precedence. `ModeNotificationHelperTest` pins the
USB active/restore-needed **Restore display** actions and their
`ModeControlsReceiver` target, including the absence of clock-pause actions on
USB cards. `StarterModesTest` covers the template trigger, option hints,
capability-aware default selection, and reversibility. Existing engine/UI
suites protect surrounding behavior.

Hardware QA performed on the connected Samsung SM-A336B (Android 16, USB,
GitHub debug build, temporary QA fixture removed afterwards):

- `discover` reported USB power, capability status, and the approved mode.
- The fixture applied brightness 26 + adaptive brightness off; `restore-display`
  restored brightness 120 + adaptive brightness on and reported
  `connectionPaused: true`.
- A second `start` while paused returned `CONNECTION_PAUSED` with exit 1.
- `start` while already active returned `ALREADY_ACTIVE`.
- An Ultra Dim fixture started with a 0.5-alpha full-screen overlay and a
  **Restore display** notification action; `restore-display` removed the
  overlay, canceled the active controls card, restored the previous overlay
  state, and paused the connection.
- Cleanup restored the prior system settings, removed the fixtures, reset the
  temporary app-ops, and stopped the debug process. The Samsung device panel
  session was held by another T3 thread during the final pass, so template UI
  tapping was not repeated; all UI/notification paths above are covered by
  compiled Compose code and Robolectric notification tests.

Still needs hardware validation on the Samsung (coordinate with the user before
sending more live inputs):

1. Install/enable the built-in template from the UI with each available option
   (Extra Dim and Ultra Dim), and confirm the pre-state is restored on unplug.
2. Tap notification **Restore display**, Quick Deck End/pause, Stop, and a
   restore-needed notification on the physical panel.
3. Kill the app process while active and while paused, then check reconnect
   behavior and the restore notification.
4. Verify Extra Dim and Ultra Dim on this exact build/flavor; stock display
   hardware off must remain a host-assisted scrcpy action, not an app promise.
5. Exercise Play vs GitHub debug flavors for overlay vs accessibility Ultra Dim
   availability and notification permission denial.
6. Physically unplug/replug the cable to verify reconnect rearming (unit-tested
   but not done during the paused hardware QA).

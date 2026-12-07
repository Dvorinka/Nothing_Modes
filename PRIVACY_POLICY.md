# Privacy Policy

Nothing Modes is an open-source automation manager for Android, with optional Nothing Phone Glyph integration.

## Data Collection

**No personal data is collected.**

- No analytics, telemetry, or tracking SDKs are included.
- Crash and error reporting is **optional and off by default**. If you enable it in Settings → Privacy, the app sends anonymous reports (device model, Android version, app version, exception details and stack trace) to the developer's own server — not to Google or any third party. No account, advertising ID, or device identifier is included.
- If reporting is off and the app crashes, the next launch shows what happened and offers a one-time **Send report** / **Don't send** choice. Nothing is uploaded without that explicit tap — choosing "Don't send" deletes the report.
- No account or sign-in is required.
- **Send feedback** (Settings → Feedback) is user-initiated. It sends the message you type, your app version, device model and Android version to the developer's own server. An email address is only included if you choose to type one into the optional contact field.
- No user data is sent to our servers, except the opt-in or explicitly confirmed crash reports and user-typed feedback described above.

The app does make a small number of network requests, all initiated by the user or for user-facing features:

| Request | Purpose | Data sent |
|---|---|---|
| GitHub API `releases/latest` | Check for app updates when the user taps "Check for updates" | None (anonymous) |
| `raw.githubusercontent.com/.../templates/` | Load the community template index and template bundles | None (anonymous) |
| GitHub Releases APK download | Download an update APK when the user approves an update | None (anonymous, via device DownloadManager) |
| `POST nothing-modes-infos-team.tdvorak.dev/api/crash` | Optional crash/error reporting — only when enabled in Settings → Privacy or confirmed via "Send report" on the post-crash prompt | Anonymous crash report (see above) |
| Sentry-compatible ingest at `rustrak.tdvorak.dev` | Optional crash/error mirroring to the self-hosted Rustrak server — only under the same crash-reporting consent | Crash exception, app/device version metadata, and runtime diagnostics |
| `POST nothing-modes-infos-team.tdvorak.dev/api/feedback` | Send feedback — only when the user fills the form in Settings → Feedback and taps Send | Typed message, app version, device model, Android version, optional contact email |

## Data Storage

All user data is stored locally on the device:

- **Automation configurations**: Room database (internal app storage)
- **Execution audit log**: Room database (internal app storage, capped at 50 recent entries)
- **Theme preference**: SharedPreferences (internal app storage)
- **Crash report queue**: internal app storage — written on every crash; uploaded on the next launch if reporting is enabled, otherwise held until you choose Send report or Don't send on the prompt (capped at 10 reports)
- **Exported JSON / templates**: User-selected location via Storage Access Framework

Uninstalling the app removes all internal data.

## Permissions

The app uses the following permissions to function. Some are required at all times; others are requested only when the user enables a matching feature.

| Permission | Purpose | Required? |
|---|---|---|
| `INTERNET` | Check for updates and load community templates | Yes |
| `RECEIVE_BOOT_COMPLETED` | Reschedule automations after reboot | Yes |
| `SCHEDULE_EXACT_ALARM` | Fire time-based triggers precisely | Yes |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Keep automation monitoring reliable when the app is closed | Yes |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Process triggers in background | Yes |
| `POST_NOTIFICATIONS` | Show automation notifications | Yes |
| `WRITE_SETTINGS` | Change brightness, screen timeout, auto-rotate | Yes |
| `ACCESS_NOTIFICATION_POLICY` | Enable Do Not Disturb | Yes |
| `VIBRATE` | Vibration feedback | Yes |
| `WAKE_LOCK` | Keep the device awake during automation execution | Yes |
| `<queries>` allowlist | Show the list of installed apps for the "Launch app" action | Yes |
| `REQUEST_INSTALL_PACKAGES` | Install downloaded app updates (used only for GitHub builds) | Yes |
| `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` | Detect Wi-Fi connect/disconnect triggers | Optional |
| `BLUETOOTH` / `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN` | Detect or pick a Bluetooth device. Scans are not used to work out location | Optional |
| `READ_PHONE_STATE` | Detect ringing, in-call, and idle. Does not read call history | Optional (call triggers) |
| `READ_CALL_LOG` | Read the number of a call the user asked to match. The app does not browse call history | Optional (caller-number filter) |
| `RECEIVE_SMS` | Match an incoming text for an SMS-received trigger | Optional (SMS trigger) |
| `SEND_SMS` | Send a text only when a Send SMS action runs | Optional (SMS action) |
| `RECORD_AUDIO` | Glyph music visualizer. Audio is analysed on device and not stored | Optional |
| `READ_CONTACTS` | Fill a phone number when the user taps Pick contact | Optional |
| `SYSTEM_ALERT_WINDOW` | Ultra-dim overlay drawn over other apps | Optional |
| `READ_CALENDAR` | Trigger on calendar events | Optional (calendar trigger) |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | Geofence triggers | Optional (location triggers) |
| `PACKAGE_USAGE_STATS` | Detect foreground app | Optional (app triggers) |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Notification triggers and clear notifications | Optional (notification features) |
| `com.nothing.ketchum.permission.ENABLE` / `QUERY_GLYPH_STATE` / `CONTROL_GLYPH` | Nothing Phone Glyph integration | Optional (Glyph features) |
| `moe.shizuku.manager.permission.API_V23` | Communicate with the Shizuku app for privileged actions | Optional (Shizuku mode) |

The flashlight uses the camera torch API and does not request `CAMERA`. The dim accessibility service ships in GitHub builds only. Play builds dim with the overlay permission and do not declare an AccessibilityService.

## Shizuku

The app optionally integrates with Shizuku for privileged operations such as toggling Wi-Fi, Bluetooth, mobile data, airplane mode, and writing system settings. Shizuku runs as a separate app and manages its own permissions. Nothing Modes communicates with Shizuku via local IPC, not over the network.

## Open Source

The full source code is available at the project repository. The app is licensed under GPL-3.0.

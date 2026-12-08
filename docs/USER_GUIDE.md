# Nothing Modes — User Guide

## Installation

> **One signature rule:** the GitHub APK and the F-Droid repo share one release signature and can update each other, but the Play Store build is re-signed by Google (Play App Signing). Android refuses in-place updates across signatures, so pick one channel — switching to or from the Play build requires uninstalling first, which wipes local data. An [Obtainium](https://github.com/ImranR98/Obtainium) "signing certificate mismatch" warning means the installed copy came from the Play Store.

### From APK

1. Download the APK from GitHub Releases
2. Enable "Install from unknown sources" for your file manager
3. Install the APK
4. Open Nothing Modes

### From F-Droid

The app is not on the official F-Droid repo (the Glyph SDK and Play Services location are non-free). Add the self-hosted repo instead: in the F-Droid client go to **Settings → Repositories → +** and enter `https://nothing-modes-infos-team.tdvorak.dev/fdroid/`, then search for "Nothing Modes" and install.

## First Run

The app ships with three sample automations: **Try it now**, **Sleep**, and **Morning**.

You can try the app before granting anything. Open **Try it now** and tap **Run** on the home screen. It shows a toast and vibrates. Sleep and Morning change Do Not Disturb, brightness, and Glyph, and those need extra setup.

1. **Grant permissions**: Open Settings (gear icon) and grant each permission marked "Not granted" only for the feature you want. Each runtime permission explains itself before Android asks.
2. **Set up Shizuku** (optional, for WiFi/Bluetooth/mobile data toggles):
   - Install Shizuku from [shizuku.ketchum](https://shizuku.ketchum)
   - Start Shizuku via ADB or root
   - Return to Nothing Modes Settings and tap "Request Permission"
3. **Test Glyph**: Open Settings > "Glyph preview" to see available visual patterns

## Creating Automations

### From a Template

1. Tap the **+** button on the main screen
2. Choose a preset: Sleep, Morning, Work Focus, Movie, Meeting, Custom
3. The automation is created and armed

### Custom Builder

1. Tap **+** then "Custom Builder"
2. **WHEN**: Select a trigger (time, location, battery, notification, etc.)
3. **IF**: Optionally add conditions (battery level, WiFi connected, day of week, etc.)
4. **THEN**: Add actions (brightness, DND, volume, glyph, launch app, etc.)
5. Tap **Save**

## Managing Automations

- **Enable/Disable**: Toggle the switch on each card
- **Edit**: Tap a card to open details, then tap "Edit"
- **Duplicate**: Tap the detail screen's duplicate button
- **Delete**: Tap the trash icon on a card
- **Reorder**: Use the up/down arrows to change priority (higher priority executes first; when two modes would change the same setting, the higher-priority one wins and the lower one is suppressed)

## Mode Types

- **Windowed mode**: Activates at a start time and deactivates at an end time, restoring previous settings
- **One-shot mode / rule**: Fires once, executes actions, does not restore

## Glyph Interface

### Light Stripe (Phone 1/2/2a/3a/4a/4b)

- Toggle individual LED zones (A/B/C/D/E)
- Animate with breathing effect
- Display progress bars (0-100%)
- Visual presets: sleep, morning, charging, timer, call, SMS

### Glyph Matrix (Phone 3/4a Pro)

- Display text (short strings)
- Display scrolling text (marquee)
- Display images (bitmaps)
- Display structured frames with layers
- Battery level fill
- Notification count

### Glyph Toy

On Phone 3/4a Pro, Nothing Modes registers as a Glyph Toy:
- **Long press**: Cycle through mode visualizations
- **AOD**: Display active mode on always-on display
- Manage in Settings > Glyph > Toys Manager

## Backup

1. Settings > Backup > Export
2. Choose a location to save the JSON file
3. To restore: Settings > Backup > Import and select the JSON file

## Execution Log

Tap the history icon to view the execution timeline:
- Each event shows type, automation ID, and timestamp
- Statistics summary shows fire count, success rate, suppressions

## Troubleshooting

### Automations not firing

- Check the automation is enabled (switch is on)
- Check battery optimization is not killing the app
- Grant "SCHEDULE_EXACT_ALARM" permission (Settings > Alarms & reminders)
- For time-based triggers, ensure the time zone is correct

### Notification triggers not working

- Grant Notification Listener access in Settings
- The listener service must be enabled in Android Settings > Notification access

### Location triggers not working

- Grant ACCESS_FINE_LOCATION
- Grant ACCESS_BACKGROUND_LOCATION ("Allow all the time") — without it the fence only fires while the app is open. The geofence config screen shows a card linking to the right settings page when it's missing.
- Location must be enabled in Android Settings
- Geofence monitoring requires Google Play Services

### Shizuku actions failing

- Ensure Shizuku is running (not just installed)
- Ensure Nothing Modes is authorized in Shizuku
- Shizuku must be restarted after device reboot

### Glyph not responding

- Ensure the device is a Nothing Phone
- Check Glyph permissions are granted
- Try toggling Glyph off and on in Settings

# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.3] - 2026-12-30

### Added

- Check history: each secret keeps its last 100 checks, starting with this version.
- Secrets whose reminder you haven't answered are marked Due and listed first.
- Backups can be protected with a password. Version 1.2 can't open a protected backup.
- A warning on the list when notifications or exact alarms are blocked, with a button to fix it.
- A preview of the next check date while you add or edit a secret.
- A privacy policy, linked from Settings under About.

### Changed

- App lock now uses your phone's screen lock instead of a separate app password. If you had a lock and your phone has no screen lock, the app lock is turned off and you are told.
- The check sheet hides the hint until you ask for it, shows when the next check is, and stays open until you close it.
- Adding and editing a secret has a new layout and a warning before discarding changes.
- About is part of Settings, and Settings has its own toolbar button.
- Screen titles use a serif typeface.
- "Lock" is a button above Add instead of a menu item.
- A hint that contains the passphrase is no longer accepted, and passphrase fields no longer offer autofill.

### Fixed

- The list updates right after a check.
- A reminder firing no longer changes the order of "Recently updated".
- Rotating or leaving a screen no longer loses the search or stacks a second check sheet, and no longer crashes during an import or a check.
- The sort order is remembered.
- Changing the phone's clock no longer skips the lock timeout.
- Cancelling an export no longer leaves an empty file.
- The reminder time picker no longer ignores your choice after the screen rotates.
- A very long name or hint no longer makes a backup impossible to import.
- Dialogs use the correct background color.

## [1.2] - 2026-11-04

### Added

- Backup and restore. Export your secrets to a JSON file and import them again later. Secrets you already have are skipped on import, and a warning explains that the backup file is not encrypted.
- Swipe right on the list to pause or resume a secret, and left to delete it, with Undo.
- Each secret shows how many times you have remembered it.
- Choose how soon the app locks again: immediately, 30 seconds, 1, 5 or 15 minutes, or never.
- Haptic feedback when a passphrase check succeeds or fails.
- About is reachable from Settings.
- If the app crashed last time, you can copy or save the report on the next launch.

### Changed

- Passphrase hashing is stronger (600,000 PBKDF2 iterations). Existing secrets and your app lock password are upgraded the next time you successfully verify or unlock.
- Repeated wrong app lock passwords add a growing delay, from 30 seconds up to 15 minutes.
- The security screen setting also covers dialogs, and takes effect immediately.
- Reminder notifications hide the secret's name on the lock screen.
- Cloud backup and device transfer of the app's data are disabled.
- Imported backups are validated, so a damaged or malicious file cannot break the app.

### Fixed

- The app lock no longer re-locks in the middle of a session after a short trip to the background.
- A biometric-only lock can no longer lock you out if your biometrics are later removed.
- A crash when closing the passphrase check while it was still verifying.
- Reminder intervals are limited to 3,650 days, 520 weeks or 120 months, which prevents runaway reminder loops. Existing out-of-range values are repaired.
- Editing a secret's name or hint no longer pushes back its next reminder.
- Pausing, resuming and undoing a delete no longer overwrite newer data.
- Reminders stay on schedule when delivered late, and are set again after a time zone change, an app update or a change to the exact alarm permission.
- A reminder notification is cleared once you verify, pause or delete the secret.
- Swipe backgrounds on the list show their colors.
- The search text stays visible after you return to the list, and Add/Edit keeps your chosen time when you rotate the device.
- A failed save shows a message instead of failing silently.
- Password checks no longer freeze the screen on slower devices.
- The exact alarm prompt is shown once instead of on every launch.

## [1.1] - 2026-08-22

### Added

- Export and import of secrets.
- App lock timeout.
- Permission settings.

## [1.0] - 2026-08-17

First release: recall reminders for your passphrases, checked against a salted hash, with an app lock.

[Unreleased]: https://github.com/mowtiie/Keyheimer/compare/v1.3...HEAD
[1.3]: https://github.com/mowtiie/Keyheimer/compare/v1.2...v1.3
[1.2]: https://github.com/mowtiie/Keyheimer/compare/v1.1...v1.2
[1.1]: https://github.com/mowtiie/Keyheimer/compare/v1.0...v1.1
[1.0]: https://github.com/mowtiie/Keyheimer/releases/tag/v1.0

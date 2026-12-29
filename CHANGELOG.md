# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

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

[Unreleased]: https://github.com/mowtiie/Keyheimer/compare/v1.2...HEAD
[1.2]: https://github.com/mowtiie/Keyheimer/compare/v1.1...v1.2
[1.1]: https://github.com/mowtiie/Keyheimer/compare/v1.0...v1.1
[1.0]: https://github.com/mowtiie/Keyheimer/releases/tag/v1.0

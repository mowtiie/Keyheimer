# Keyheimer: product and architecture spec

What the app does today. Keep it in step with the code.

## Decisions

- An open-source (GPLv3) Android app that helps people remember the master passphrases behind their password manager and encrypted backups, by scheduling recall checks.
- Passphrases are never stored in a recoverable form. There is no "reveal" and no autofill.
- Fully offline: no `INTERNET` permission, account, server, analytics or ads.
- Java 11, XML layouts with ViewBinding, Material 3, `SQLiteOpenHelper`, `androidx.preference`, `androidx.biometric`. No DI framework. One module, `:app`.
- minSdk 29, targetSdk 36, compileSdk 36.1.
- Released as signed APKs on GitHub, each with a PGP signature and its R8 mapping file.

## Out of scope

Internet access, accounts, sync, analytics, ads, storing or recovering passphrases, and password-manager features.

## Architecture

```
KeyheimerApp                 crash handler, lock timer (ProcessLifecycleOwner), interval repair
ui/activities                KeyheimerActivity (base), Main, AddEditSecret, Lock, Settings, About
ui/adapters, ui/dialogs      SecretAdapter, VerifySecretBottomSheet
data                         Secret, SecretContract, SecretDbHelper, SecretDao
scheduling                   ReminderScheduler, NotificationHelper, three receivers and AlarmReceiver
util                         AppLockManager, HashUtil, BackupManager, IntervalConverter, crash, theme
```

Screens call `SecretDao` directly. All database and hashing work runs on the single thread of `AppExecutors.diskIO()`, and results return through `AppExecutors.mainThread()`. There are no ViewModels or repositories.

## Security model

- A passphrase is stored only as a PBKDF2-HMAC-SHA256 hash: 16-byte random salt, 256-bit key, 600,000 iterations. Hashes made with fewer iterations are upgraded after the next successful check.
- Passphrases and app lock passwords are handled as `char[]` and wiped after use.
- The database is not encrypted. It holds names, hints, salts and hashes in app-private storage.
- App lock is optional: a password of 6 characters or more, strong biometrics, or both. The password is hashed like a passphrase and kept in SharedPreferences. Biometrics gate the screen only; no key depends on them.
- After 4 wrong app lock passwords the wait starts at 30 seconds and doubles up to 15 minutes. It uses the wall clock.
- The app locks again after a chosen time in the background (default 1 minute), or never. "Lock" in the main menu locks at once.
- The security screen setting (on by default) sets `FLAG_SECURE` on activities, dialogs and sheets.
- After 3 failed checks of one passphrase, the check sheet offers "reset", which opens the edit screen where a new passphrase can be set without the old one.
- Cloud backup and device transfer are disabled.
- A crash report (stack trace, app and device version) is saved in private storage and offered at the next start. It is never sent.

## Data model (database version 2)

`keyheimer.db` has two tables. `secrets`:

| Column | Meaning |
|---|---|
| `id` | UUID text, primary key |
| `name`, `hint` | label and optional hint |
| `salt`, `hash`, `iterations` | passphrase check |
| `interval_value`, `interval_unit` | `DAY`, `WEEK` or `MONTH`; at most 3650, 520 or 120 |
| `reminder_hour`, `reminder_minute` | time of day, default 09:00 |
| `next_trigger_at`, `last_verified_at` | epoch milliseconds |
| `success_count`, `fail_count` | check results |
| `is_active` | 0 when paused |
| `created_at`, `updated_at` | epoch milliseconds |
| `grow_interval` | 1 if the interval grows with successful checks, default 0 |
| `multiplier` | 1, 2, 4 or 8, applied to the interval, default 1 |
| `due_at` | when an unanswered reminder fired, else null |

`checks` holds the history: `id`, `secret_id` (deleted with its secret), `checked_at` and `passed`, at most the latest 100 per secret. Version 2 added it and the last three columns in 1.3.

## Backup format (schema version 1)

JSON: `schemaVersion`, `exportedAt` and `secrets`. Each secret has `name`, `hint`, `salt` (Base64), `hash`, `iterations`, `intervalValue`, `intervalUnit`, `reminderHour`, `reminderMinute`, `nextTriggerAt`, `lastVerifiedAt`, `successCount`, `failCount`, `active`, and since 1.3 `growInterval`, `multiplier`, `dueAt` and `history` (`checkedAt`, `passed`). The new fields are optional and the schema version stays 1, so older files import with defaults and 1.2 can read a plain 1.3 file.

A password-protected backup wraps that JSON in an envelope: `format` (`keyheimer-encrypted-backup`), `version` 1, `iterations`, `salt`, `iv` and `data` (AES-256-GCM, PBKDF2-HMAC-SHA256 key, 600,000 iterations; 100,000 to 2,000,000 accepted). Passwords are at least 8 characters and can't be recovered. 1.2 can't open these.

Import is treated as untrusted: at most 20,000,000 characters and 1000 secrets, names up to 200 characters, hints up to 1000, salts of 8 to 64 bytes, 10,000 to 2,000,000 iterations and 32-byte hashes, a multiplier of 1, 2, 4 or 8 and at most 100 history entries. Imported secrets get new ids. A secret with the same salt and hash as an existing one is skipped. All are inserted in one transaction.

## Scheduling

- One alarm per active secret, exact when allowed and inexact otherwise.
- When an alarm fires, the next time is counted from the scheduled time, so late delivery does not drift. A successful check counts from now. A failed check changes nothing.
- Alarms are set again after a restart, an app update, a time zone change (which also realigns to the reminder time) and a change to the exact alarm permission.
- The notification opens `MainActivity` on the check sheet and hides the secret's name on the lock screen.

## Navigation

`MainActivity` (list, search, sort) opens `AddEditSecretActivity`, `SettingsActivity` and the check sheet. `SettingsActivity` opens `AboutActivity`. `KeyheimerActivity` opens `LockActivity` over any screen when a lock is due.

## Permissions

`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` and `SCHEDULE_EXACT_ALARM`, plus the biometric permissions that `androidx.biometric` adds.

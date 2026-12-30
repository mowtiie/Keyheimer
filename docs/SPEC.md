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
KeyheimerApp                 crash handler, lock timer (ProcessLifecycleOwner), lock migration, interval repair
ui/activities                KeyheimerActivity (base), Main, AddEditSecret, History, Lock, Settings
ui/adapters, ui/dialogs      SecretAdapter, CheckAdapter, VerifySecretBottomSheet, BackupPasswordDialog
data                         Secret, Check, SecretContract, SecretDbHelper, SecretDao, SecretActions
scheduling                   ReminderScheduler, NotificationHelper, AlarmReceiver and two other receivers
util                         AppLockManager, SessionLock, LockMigration, HashUtil, BackupManager, BackupCrypto,
                             IntervalConverter, Growth, HintCheck, crash, theme
```

Screens read through `SecretDao`. Every change that also affects an alarm goes through `SecretActions`. All database and hashing work runs on the single thread of `AppExecutors.diskIO()`, and results return through `AppExecutors.mainThread()`. There are no ViewModels or repositories.

## Security model

- A passphrase is stored only as a PBKDF2-HMAC-SHA256 hash: 16-byte random salt, 256-bit key, 600,000 iterations. Hashes made with fewer iterations are upgraded after the next successful check.
- Passphrases and backup passwords are handled as `char[]` and wiped after use. Passphrase fields don't allow autofill, and a hint that contains the passphrase is refused.
- The database is not encrypted. It holds names, hints, salts, hashes and check history in app-private storage.
- App lock is optional and uses the phone's screen lock (PIN, pattern, password, fingerprint or face) through `BiometricPrompt`. The app stores no lock password. It gates the screen only; no key depends on it. If the phone's screen lock is removed, the app opens without asking.
- Turning the lock on or off needs authentication. 1.2's own lock password and biometric setting are deleted on upgrade: the lock stays on if the phone has a screen lock, and is otherwise turned off with a one-time message.
- The app locks again after a chosen time in the background (default 1 minute), or never, measured with time since boot so changing the clock doesn't skip it. The lock icon in the toolbar locks at once.
- The security screen setting (on by default) sets `FLAG_SECURE` on activities, dialogs and sheets.
- After 3 failed checks of one passphrase, the check sheet offers "Set a new passphrase", which opens the edit screen where one can be set without the old one.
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

JSON: `schemaVersion`, `exportedAt` and `secrets`. Each secret has `name`, `hint`, `salt` (Base64), `hash`, `iterations`, `intervalValue`, `intervalUnit`, `reminderHour`, `reminderMinute`, `nextTriggerAt`, `lastVerifiedAt`, `successCount`, `failCount`, `active`, and since 1.3 `growInterval`, `multiplier`, `dueAt` and `history` (`checkedAt`, `passed`). The new fields are optional and the schema version stays 1, so older files import with defaults and 1.2 can read a plain 1.3 file, up to its 5,000,000 character limit.

A password-protected backup wraps that JSON in an envelope: `format` (`keyheimer-encrypted-backup`), `version` 1, `iterations`, `salt`, `iv` and `data` (AES-256-GCM, PBKDF2-HMAC-SHA256 key, 600,000 iterations; 100,000 to 2,000,000 accepted). Passwords are at least 8 characters and can't be recovered. 1.2 can't open these.

Import is treated as untrusted: at most 20,000,000 characters and 1000 secrets, names up to 200 characters, hints up to 1000, salts of 8 to 64 bytes, 10,000 to 2,000,000 iterations and 32-byte hashes, a multiplier of 1, 2, 4 or 8 and at most 100 history entries. Imported secrets get new ids. A secret with the same salt and hash as an existing one is skipped. All are inserted in one transaction.

## Scheduling

- One alarm per active secret, exact when allowed and inexact otherwise.
- When an alarm fires, the next time is counted from the scheduled time, so late delivery does not drift. The secret becomes due. A successful check counts from now.
- Alarms are set again after a restart, an app update, a time zone change (which also realigns to the reminder time) and a change to the exact alarm permission.
- The notification opens `MainActivity` on the check sheet and hides the secret's name on the lock screen.
- While notifications or exact alarms are blocked, the list shows a banner with a button to fix it.

## Due and growing intervals

- A secret is due from the time its reminder fires until a check is passed or its schedule is restarted. Due secrets are labelled and listed first.
- Growth is off by default. The interval used is the chosen one times 1, 2, 4 or 8, within the limits above.
- Passing a due check doubles it, unless there was a miss since it became due. Checking early changes nothing.
- A miss returns it to 1 and brings the next check closer if needed; it never moves it later.
- Changing the interval, unit or time, turning growth off, or resuming a paused secret starts growth over.

## Navigation

`MainActivity` (list, search, sort) opens `AddEditSecretActivity`, `SettingsActivity` and the check sheet. `AddEditSecretActivity` opens `HistoryActivity`. `KeyheimerActivity` opens `LockActivity` over any screen when a lock is due.

## Permissions

`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` and `SCHEDULE_EXACT_ALARM`, plus the biometric permissions that `androidx.biometric` adds.

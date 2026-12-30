<div align="center">

<img src="metadata/en-US/images/icon.png" alt="Keyheimer icon" width="160" height="160">

# Keyheimer

**Never forget the passphrase that protects everything else.**

Keyheimer is a free, open-source Android app that helps you remember the master passphrases guarding your password manager and encrypted backups. It asks you to recall them on a schedule you choose and keeps only salted hashes, so there is nothing to read back. There is no account and no server, and the app has no internet permission.

![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

</div>

## Features

* **Hash-only, by design:** Passphrases are never stored in plaintext or in any recoverable form. Only a salted PBKDF2 hash is kept, the same way a real authentication system verifies a password. There is no "reveal" option, because there is nothing stored that could be revealed.
* **Flexible reminders:** Set any interval in days, weeks, or months, and the exact time of day you want to be reminded.
* **Recall, not autofill:** Tapping a reminder, or "Verify now" from the list, opens a quick passphrase check. Get it right and the next reminder is scheduled. Get it wrong and you are told plainly, with a hint if you ask for it and a way to set a new passphrase if you are stuck.
* **Check history:** See when you remembered each passphrase and when you missed it. Unanswered reminders are marked as due.
* **App lock:** Protect the app with your phone's screen lock, and choose how soon it locks again.
* **Security screen:** Screenshots and screen recording are blocked by default, including on the passphrase check. You can turn this off in settings.
* **Backup and restore:** Export your secrets to a file and import them again later, optionally protected with a password. Backups never contain passphrases, but an unprotected one can be read by anyone who has it.
* **Fully offline:** Keyheimer requests no internet permission at all, so it is architecturally incapable of sending your data anywhere. You can verify this yourself in your system's app settings.
* **Looks the way you like:** light and dark themes, contrast levels, and optional wallpaper colors.

## Screenshots

<p align="center">
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-1.jpg"><img width="200" alt="The secrets list, with one check due" src="metadata/en-US/images/phoneScreenshots/screenshot-1.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-2.jpg"><img width="200" alt="Typing a passphrase from memory" src="metadata/en-US/images/phoneScreenshots/screenshot-2.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-3.jpg"><img width="200" alt="A passed check and the next date" src="metadata/en-US/images/phoneScreenshots/screenshot-3.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-4.jpg"><img width="200" alt="Setting the reminder schedule" src="metadata/en-US/images/phoneScreenshots/screenshot-4.jpg"></a>
</p>

<p align="center">
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-5.jpg"><img width="200" alt="Check history" src="metadata/en-US/images/phoneScreenshots/screenshot-5.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-6.jpg"><img width="200" alt="The app lock screen" src="metadata/en-US/images/phoneScreenshots/screenshot-6.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-7.jpg"><img width="200" alt="Protecting a backup with a password" src="metadata/en-US/images/phoneScreenshots/screenshot-7.jpg"></a>
  <a href="metadata/en-US/images/phoneScreenshots/screenshot-8.jpg"><img width="200" alt="Dark theme" src="metadata/en-US/images/phoneScreenshots/screenshot-8.jpg"></a>
</p>

## Getting started

You need Android 10 or later.

1. Download the latest `.apk` from the [Releases](https://github.com/mowtiie/Keyheimer/releases) page and install it.
2. Tap the add button, name the secret, type the passphrase twice and choose how often to be asked. A hint is optional.
3. Allow notifications so reminders can reach you.
4. When a reminder arrives, tap it and type the passphrase from memory.

## Verification

APK releases on GitHub are signed using my key. They can
be verified using
[apksigner](https://developer.android.com/studio/command-line/apksigner.html#options-verify):

```
apksigner verify --print-certs --verbose keyheimer.apk
```

The output should look like:

```
Verifies
Verified using v1 scheme (JAR signing): false
Verified using v2 scheme (APK Signature Scheme v2): true
Verified using v3 scheme (APK Signature Scheme v3): false
Verified using v3.1 scheme (APK Signature Scheme v3.1): false
Verified using v3.2 scheme (APK Signature Scheme v3.2): false
Verified using v4 scheme (APK Signature Scheme v4): false
```

The certificate fingerprints should correspond to the ones listed below:

```
Owner: CN=Mowtiie
Issuer: CN=Mowtiie
Serial number: 8a256fdcdde50069
Valid from: Wed Jun 10 22:57:23 PST 2026 until: Sun Oct 26 22:57:23 PST 2053
Certificate fingerprints:
         SHA1: 56:4E:2C:DB:E4:06:C9:EC:15:E6:BC:D9:0A:88:38:72:8B:FB:13:20
         SHA256: 8B:67:51:F3:C3:31:85:63:5F:98:95:30:B6:C0:73:A1:39:7B:3D:41:2B:EF:AE:69:06:A2:EB:58:45:D2:DE:63
```

**Warning:** Only install Keyheimer APKs signed with the key above. Verifying the signature confirms you're running a genuine, unmodified build.

### PGP Signing

As an additional layer on top of the Android signature above, each release is also signed with my PGP key. While `apksigner` confirms the APK itself is intact, a PGP signature confirms that *I* am the one who published this specific file to GitHub. This is an independent check that doesn't rely on GitHub's account security alone.

**Public key fingerprint:**
```
9EA2 8F46 7802 5092 7643 1B69 42B5 FA42 AA63 90E1
```

Download and import the key from my website, or directly from this repo:

```
curl -O https://mowtiie.cc/PGP_PUBLIC_KEY.asc
gpg --import PGP_PUBLIC_KEY.asc
```

After importing, confirm the fingerprint printed by GPG matches the one listed above. That match is what actually establishes trust, not the import step itself. Fetching the key over HTTPS from a domain you already trust is arguably a stronger anchor than a keyserver, since keyservers accept uploads from anyone and don't vouch for identity.

Each release includes a detached `.asc` signature alongside the APK. Verify a downloaded release with:

```
gpg --verify Keyheimer-X.Y.apk.asc Keyheimer-X.Y.apk
```

A valid signature looks like:

```
Good signature from "Mowtiie <mowtiie.dev@gmail.com>"
```

**Note:** PGP signing is a supplementary trust measure, not a substitute for the `apksigner` check above. Verify both if you want the highest confidence that a release is genuine and unmodified.

## Mapping Files

Each release on GitHub includes a `mapping-<version>.txt` file alongside the APK. This file is needed to deobfuscate stack traces from crash reports. Match the file to the version shown in the crash report header and use it with `retrace` from the Android SDK.

## Privacy

See the [privacy policy](PRIVACY.md).

## License

Keyheimer is licensed under the GNU General Public License v3.0. See the [LICENSE](LICENSE) file for details.

Icons are [Material Symbols](https://github.com/google/material-design-icons) by Google, licensed under the Apache License 2.0.

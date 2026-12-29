# Save preservation research

Goal: install a re-signed Coffee Golf APK without losing the original local progress, account
login, or cloud-save tokens.

Test device: Xiaomi tablet, Android 16 / HyperOS 3. Game: Coffee Golf 2.5.3, versionCode 76.

## Why a normal update does not work

The patched APK is signed with a different key. Android's package manager treats it as a
different app and rejects an update over the Play Store build:

```text
INSTALL_FAILED_UPDATE_INCOMPATIBLE: Existing package ... signatures do not match newer version
```

`pm uninstall -k` (or `pm uninstall --keep-data`) is not a solution. It keeps a package record
that still expects the old signing certificate, so installing the re-signed APK still fails with
the same signature error. This was verified with a dummy app on an emulator and on the tablet.

A plain `adb backup` is also not enough on modern Android. For a non-debuggable app with target
SDK 31+, the backup agent excludes application data; a dummy test app produced only a minimal
backup and no usable app data.

Google's Auto Backup restore path is not usable either. AOSP restores check the signing
certificate (`isDataRestoreSafe`), so a re-signed install cannot receive the original app's
backup.

## Android's private-data constraint

Coffee Golf's progress is in its private data directory, including
`shared_prefs/com.shallotgames.coffeegolf.v2.playerprefs.xml`. A stock Android uninstall deletes
that directory. Moving it to a differently signed APK requires either:

- root or a privileged backup app that can read/write the private data, or
- a backup/restore engine that deliberately restores across signing identities, or
- the game's own account/cloud-save login to recreate the profile from the server.

## Verified route: Xiaomi local Backup and restore

The Xiaomi/HyperOS Backup app can do this. It backs up the Coffee Golf APK together with its
app data, and its local restore engine restores the data to the installed patched package.

### Backup format observed

The backup is stored under:

```text
/sdcard/MIUI/backup/AllBackup/YYYYMMDD_HHMMSS.zip
```

The outer zip contains:

- `Coffee Golf(com.shallotgames.coffeegolf).bak` — the app data tar
- a `.split` file — the APK payload
- `descript.xml` — backup metadata (backup version, device, MIUI version, package size, etc.)

The `.bak` payload starts with a MIUI backup header and then contains a standard Android backup
stream (`ANDROID BACKUP`, version 5, compression 0, encryption none) followed by a tar. The tar
contains the app data, including shared preferences and the game's account/session files.

### Restore behavior

Decompilation of the device's installed `Backup.apk` showed the restore task in
`com.miui.backup.restore.PerformAdbRestoreTask` and its `RestorePolicy` handling. For an app that
is already installed:

- the installed package's versionCode is compared with the backup's versionCode;
- if the installed version is the same or newer, `needSkipInstallApk` is true, so the APK payload
  is skipped;
- the data restore is accepted;
- the signing certificate is read as package metadata but is not used to reject the data restore.

That means installing the patched APK at the same versionCode (76) and then restoring the backup
restores the app data even though the APK signing certificate changed. The APK inside the backup
is not reinstalled over the patched package.

This behavior was verified end to end on Coffee Golf:

1. Back up only Coffee Golf, including app data.
2. Uninstall the Play Store build.
3. Install the re-signed patched APK.
4. Restore the Coffee Golf backup.
5. Launch the game.

The original saga progress, Classic streak, display name, and logged-in account were present. The
patched game's wallet and unlock changes then applied on top of the restored save.

### Version-code requirement

Keep the patched APK at versionCode 76. If the installed versionCode were lower than the backup's,
the restore engine would try to install the backup's APK payload. Keeping it equal to the backup
is why the data-only restore is possible. Do not update Coffee Golf while using this patch.

### Limitations

- This is the Xiaomi/HyperOS restore engine's behavior, not a general Android guarantee. The
  exact policy can change between MIUI/HyperOS versions.
- The backup still contains the original Play-signed APK. If the package were not installed, the
  restore engine could install that APK instead of the patched one.
- The restore engine does not provide a portable data-import API. A non-Xiaomi device needs root
  / a privileged backup tool or the game's account login.

## Account and cloud-save observations

The game carries Unity Authentication/Cloud Save packages and also exposes an email/password
account flow. The local shared-preferences file contains the game account email and password in
plaintext, along with Unity identifiers and session tokens, as well as progress. The Settings
screen shows the current account and a **Log Out** button.

If a player knows their Coffee Golf account credentials, logging in after a fresh install may
recover cloud progress. That login-recovery path was not tested from a clean install here.

## Privacy consequences

A MIUI backup, a `shared_prefs` XML, or a full app-data copy of this game is sensitive: it can
contain the account password and live session tokens. Do not include any of those files in a
public repository, chat, or share package. This repository contains no save data, account data,
device backups, or identifying device serials.

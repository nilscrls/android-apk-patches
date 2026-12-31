# Install and save migration

This repository contains the **patch**, not a pre-patched game APK. Use the patch on a Coffee
Golf 2.5.3 (versionCode 76, arm64-v8a) bundle that you already have, then install the patched
APK you produce.

## Add the source

The quickest option is the **Add to Morphe** button at the top of the
[README](README.md), or add this repository as a remote source manually:

```text
https://github.com/nilscrls/android-apk-patches
```

The repository's root [`patches-bundle.json`](../patches-bundle.json) points to the `v1.2.0`
combined release asset `patches-1.2.0.mpp`, which includes Coffee Golf Unlock and Butcher Hero
Unlock. A remote source updates automatically. A local bundle can also be added as described
below.

## Apply the patch

The prebuilt bundle is [`coffee-golf/dist/patches-1.1.0.mpp`](dist/patches-1.1.0.mpp).

### Morphe Manager (Android, local source)

No public repository is required. The patch bundle is added as a local source:

1. Open **Morphe Manager**.
2. Go to **Sources** → **+** → **Local**.
3. Select `patches-1.1.0.mpp` and tap **Add**.
4. Enable the source; it appears as **Creep Fatheads** version **1.1.0**.
5. Open **Coffee Golf**, choose **Coffee Golf Unlock**, and patch.

You can also open the `.mpp` from a file manager and choose **Open with Morphe**. If Android
offers Microsoft Project for the file type, choose Morphe instead.

Local sources never update automatically. To use a newer bundle, tap **Update** on the source
card and select the new `.mpp`.

### Morphe Desktop

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p coffee-golf/dist/patches-1.1.0.mpp \
  -o coffee-golf-2.5.3-patched.apk \
  coffee-golf-2.5.3.apkm
```

## Save migration

Coffee Golf's progress lives in the app's private data. Uninstalling the Play Store build
normally deletes that data, and Android does not allow a differently signed APK to inherit it.
The steps below preserve it.

### Verified route: Xiaomi / HyperOS Backup

This was tested on Android 16 / HyperOS 3 with Coffee Golf 2.5.3 (versionCode 76).

1. **Before uninstalling**, open the backup feature:
   - **Settings > More settings > Backup & restore**, or the **Backup** app.
2. Choose **Back up**, open **Third party apps and app data**, and select only **Coffee Golf**.
   Start the backup and wait for completion. If the device asks for your lock-screen
   credential, enter it.
3. The backup is stored under `/sdcard/MIUI/backup/AllBackup/YYYYMMDD_HHMMSS.zip`. Keep it. If
   you can, copy it to a PC first (for example `adb pull /sdcard/MIUI/backup/AllBackup/<file>.zip`).
4. **Uninstall Coffee Golf.** Installing the patched APK over the Play Store copy will fail with
   `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.
5. Install the patched APK you generated.
   - On a Xiaomi device you may need **Settings > Additional settings > Developer options >
     Install via USB** for ADB installs, and you must accept the on-device install prompt.
   - `adb install coffee-golf-2.5.3-patched.apk` works after uninstalling the original.
6. Open **Backup & restore > Restore**. Select the backup you just made, select **Coffee Golf**,
   and start the restore. The patched app is already installed at the same version code, so the
   backup app restores the data and does not replace the patched APK.
7. Launch Coffee Golf and check your saga progress, streak, display name, and account login.

The restore worked even though the APK signing key changed. This is a property of Xiaomi's
local restore engine on this device; it is not how stock Android's backup/restore behaves.

### Rollback

Keep the backup. If you need to go back:

1. Uninstall the patched app.
2. Install Coffee Golf from Google Play (or the original Play-signed splits).
3. Open **Backup & restore > Restore** and restore the same Coffee Golf backup again.

### Non-Xiaomi devices

There is no single stock Android way to move private app data to a differently signed package.

- **Game account login:** The game has an email/password account system (open Settings with the
  gear button; it shows the current account and a Log Out button). If you know your Coffee Golf
  account credentials, try logging in after the fresh install; the game has Unity cloud-save
  components and may restore progress. This route was not end-to-end verified from a fresh
  install here.
- **Rooted device:** Back up the app's data directory
  (`/data/data/com.shallotgames.coffeegolf`, and optionally
  `/sdcard/Android/data/com.shallotgames.coffeegolf`) with a root-aware backup tool before
  uninstalling, then restore it after installing the patched APK. This was not tested here.
- **No account and no root/privileged backup:** local progress cannot be transferred to the
  re-signed APK. A plain `adb backup` is not enough on modern Android for a non-debuggable app
  with target SDK 31+.

## Privacy warning

The game's `shared_prefs/com.shallotgames.coffeegolf.v2.playerprefs.xml` contains the Coffee
Golf account email and password in plaintext, plus Unity session tokens and progress. Do not
send your MIUI backup, that XML, or a full app-data copy to anyone. This repository contains no
save, account, or token data.

## Troubleshooting

- `INSTALL_FAILED_UPDATE_INCOMPATIBLE`: uninstall the Play Store build first.
- `INSTALL_FAILED_USER_RESTRICTED`: enable the device's USB-install permission and accept the
  on-device prompt.
- Game starts fresh after installing the patch: restore the Coffee Golf backup again. If it
  still starts fresh, do not keep playing on the new profile; reinstall the original and restore
  the backup. Keep the backup file.
- Game update available: do **not** install it. This patch is only for 2.5.3 / versionCode 76.

# Coffee Golf Patch (android-apk-patches)

Custom [Morphe](https://github.com/MorpheApp/morphe-patcher) patch for **Coffee Golf**
(`com.shallotgames.coffeegolf`) version **2.5.3**, versionCode 76, arm64-v8a.

This project is not authored by or affiliated with the Morphe project. It uses Morphe's public
patch API and Gradle plugin. The repository name intentionally does not use "Morphe" as its
primary name.

## Patch

**Coffee Golf Unlock**

Targets the Unity IL2CPP game code in `lib/arm64-v8a/libil2cpp.so`. Available options:

| Option | Default | Effect |
|---|---|---|
| `unlimitedPlay` | on | Grants Unlimited Play, reports 5 hearts, and stops hearts being spent |
| `removeForcedAds` | on | Grants Remove Forced Ads, skipping the forced end-of-run ad flow |
| `removeProTourAds` | on | Hides the Pro Tour ad surfaces in the shop and match UI |
| `freeShopActions` | on | Replays, heart refills, extra shots, and powerups cost 0 |
| `infiniteCoins` | on | Coin balance reports 999999 |
| `infiniteGems` | on | Gem balance reports 999999 |
| `unlockAllCosmetics` | on | Shows all hats, skins, trails, and player icons as owned |
| `maxPowerups` | on | Shows 99 of each powerup and removes powerup progression locks |
| `unlockTournaments` | on | Ignores trophy gates; trophy-gated tournaments are playable |
| `instantAdRewards` | on | Ad buttons skip playback and fire their reward callbacks; ads are treated as loaded, timed cooldowns are off, and the daily-use cap is 9999 |

The patch validates the exact original bytes at each native file offset before writing. It
currently supports only Coffee Golf 2.5.3 arm64-v8a (versionCode 76). A game update will require
a fresh IL2CPP dump and re-verification.

## Build

Prerequisites: JDK 17+, Android SDK with an API 36 platform, and network access for the Gradle
dependencies. From the repository root:

```bash
cd patch
ANDROID_HOME="$HOME/Android/Sdk" \
ANDROID_SDK_ROOT="$HOME/Android/Sdk" \
./gradlew buildAndroid
```

Output: `patches/build/libs/patches-1.1.0.mpp`. A prebuilt bundle is also in
[`../dist/patches-1.1.0.mpp`](../dist/patches-1.1.0.mpp).

## Apply

Use a complete split bundle (`.apkm`, `.apks`, or `.xapk`) containing the base split and the
arm64-v8a split, or an already-merged arm64 APK. From the repository root:

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p coffee-golf/dist/patches-1.1.0.mpp \
  -o coffee-golf-2.5.3-patched.apk \
  coffee-golf-2.5.3.apkm
```

Enable a specific patch and change options:

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p coffee-golf/dist/patches-1.1.0.mpp \
  -e "Coffee Golf Unlock" \
  -O infiniteCoins=false \
  -o coffee-golf-no-coins.apk \
  coffee-golf-2.5.3.apkm
```

The output APK is re-signed. It cannot be installed over the Play Store build without
uninstalling the original. Do not use a patched build for purchases or competitive leaderboard
testing without considering the server-side and account consequences.

## Save data and installation

The patch changes native logic only; it does not change the package name or save format. However,
Android normally treats a re-signed APK as a different app. The Play Store copy must be
uninstalled, and a plain uninstall deletes the game's private data.

On a Xiaomi tablet running Android 16 / HyperOS 3, the following was verified end to end:

1. Before uninstalling, open **Settings > Backup and restore**, choose **Back up**, select only
   **Coffee Golf**, and run the backup. (The same feature is the **Backup** app.)
2. Copy the resulting zip out of `MIUI/backup/AllBackup` before changing the app.
3. Uninstall the Play Store version and install the patched APK.
4. Open **Backup and restore**, choose **Restore**, select the Coffee Golf backup, and restore it.
5. Launch the patched game. The original progress and account login are present.

MIUI Backup restored the data even though the APK signing certificate changed; the restore
engine accepted the installed package with the same version code and skipped the APK payload.
`pm uninstall -k` is not sufficient: it retains the old signature record and rejects the
re-signed update. Android's `adb backup` also excludes app data for target SDK 31+ unless the app
is debuggable, and normal Google/ADB restores validate the signing certificate.

On non-Xiaomi devices, preserve progress with a root/privileged app-data backup, or use the
game's own account login to recover cloud progress if the credentials are known. Without one of
those, the original local progress cannot be transferred to a differently signed APK.

**Privacy:** the game's `shared_prefs/com.shallotgames.coffeegolf.v2.playerprefs.xml` contains
the Coffee Golf account email/password and Unity session tokens as well as progress. Never
include a MIUI `.zip` backup or that XML in a share package. The patched APK and `.mpp` bundle
contain no save, account, or token data.

## Sharing

The prebuilt bundle and this source are the shareable artifacts in this repository. The repo
intentionally contains no game APK and no save data. The root
[`patches-bundle.json`](../../patches-bundle.json) makes the repository addable as a remote Morphe
source; see [`INSTALL-AND-SAVE.md`](../INSTALL-AND-SAVE.md) for remote and local import steps.
Keep any pre-patched APK to people who already own Coffee Golf; do not publish or sell a modified
copy of the game.

## Research and evidence

The full reverse-engineering map is maintained alongside this project at
[`analysis/coffee-golf-map.md`](../analysis/coffee-golf-map.md), with generated type/method maps
under [`analysis/generated/`](../analysis/generated).

## License

GPLv3. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

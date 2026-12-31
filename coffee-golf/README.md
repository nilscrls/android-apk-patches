# Coffee Golf 2.5.3 — research and unlock patch

Reverse-engineering notes and an optional unlock patch for **Coffee Golf**
(`com.shallotgames.coffeegolf`) **2.5.3**, versionCode **76**, **arm64-v8a**.

This is an unofficial fan research project. Coffee Golf and its assets belong to Shallot Games.
The repository is **not** affiliated with Shallot Games or with the Morphe patcher project.

> **No game APK, no save data:** this repository contains only research and the patch source /
> patch bundle. It does not contain Coffee Golf APKs, pre-patched APKs, account data, tokens,
> device backups, device serials, or the player's screenshots that show a display name or email.

<a href="https://morphe.software/add-source?github=nilscrls/android-apk-patches&amp;app=com.shallotgames.coffeegolf&amp;appName=Coffee%20Golf&amp;appIcon=https%3A%2F%2Fraw.githubusercontent.com%2Fnilscrls%2Fandroid-apk-patches%2Fmain%2Fcoffee-golf%2Fassets%2Fcoffee-golf-icon.png">
  <img src="assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

Click the button to open Morphe and add this repository as a patch source scoped to Coffee Golf.
Alternatively, add `https://github.com/nilscrls/android-apk-patches` manually in Morphe's
**Sources** screen.

The source metadata is at [`../patches-bundle.json`](../patches-bundle.json), which points at the
`v1.2.0` combined release asset. That bundle includes Coffee Golf Unlock and Butcher Hero Unlock.
The repository has no game APK; you still need your own Coffee Golf 2.5.3 arm64 APK/APKM.

## Quick use

The prebuilt patch bundle is [`dist/patches-1.1.0.mpp`](dist/patches-1.1.0.mpp).

### Morphe Manager (remote source)

Use the **Add to Morphe** button above, or add the repository URL as a remote source. The
button scopes the source to Coffee Golf, while the combined source also includes Butcher Hero
Unlock. It updates from the repository metadata.

### Morphe Manager (local bundle)

1. Copy `dist/patches-1.1.0.mpp` to the device.
2. Open **Morphe Manager** → **Sources** → **+** → **Local**.
3. Select the `.mpp` file and tap **Add**.
4. Enable the source (it appears as **Creep Fatheads**, version **1.1.0**).
5. Open Coffee Golf, select **Coffee Golf Unlock**, and patch.

A local source never updates automatically; use **Update** on the source card to select a newer
`.mpp` later. You can also open the `.mpp` from a file manager and choose **Open with Morphe**.
The local route does not require adding this repository as a remote source.

### Morphe Desktop

From the repository root:

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p coffee-golf/dist/patches-1.1.0.mpp \
  -o coffee-golf-2.5.3-patched.apk \
  coffee-golf-2.5.3.apkm
```

### Save data

A re-signed APK cannot be installed over the Play Store build. Before uninstalling the original,
back up your progress. The verified route on a Xiaomi tablet is the built-in **Backup & restore**
app:

1. Back up only Coffee Golf (app + data).
2. Uninstall the Play Store version.
3. Install the patched APK (same versionCode 76).
4. Restore the Coffee Golf backup.
5. Launch the game; the original save and account login are restored.

The full reasoning, tested behavior, and limitations are in
[`analysis/save-preservation.md`](analysis/save-preservation.md) and the step-by-step guide in
[`INSTALL-AND-SAVE.md`](INSTALL-AND-SAVE.md). Do not share a MIUI backup or the game's
`shared_prefs` XML: the game stores its account password and tokens there.

## What the patch changes

**Coffee Golf Unlock** applies 27 byte-validated native edits to
`lib/arm64-v8a/libil2cpp.so`. All options default to on:

- Unlimited Play; hearts report 5 and do not decrease.
- Forced end-of-run ads and Pro Tour ads removed.
- Rewarded ad buttons trigger their reward callbacks immediately; ads are treated as loaded and
  timed cooldowns are bypassed.
- Replays, heart refills, extra shots, and powerups cost 0.
- Coins and gems report 999,999.
- All hats, skins, trails, and player icons show as owned.
- 99 of every powerup; powerup progression locks removed.
- Trophy gates ignored; locked tournaments can be started.

The package name, save format, score computation, leaderboards, and account registration are not
modified. See [`patch/README.md`](patch/README.md) for the full option table and build/apply
commands.

## Research

- [Coffee Golf 2.5.3 reverse-engineering map](analysis/coffee-golf-map.md) — APK inventory,
  IL2CPP layout, economy/hearts/ads/cosmetics/shop mapping, exact native offsets, patch targets,
  risks, and runtime test notes.
- [Morphe research](analysis/morphe-research.md) — patch-bundle structure, split APK handling,
  native patching support, and the custom patch workflow.
- [Save preservation research](analysis/save-preservation.md) — Android signature enforcement,
  failed `pm uninstall -k` / `adb backup` / Google restore approaches, and the verified MIUI
  Backup route.
- [Machine-readable target list](analysis/coffee-golf-targets.json)
- [IAP catalog](analysis/iap-product-catalog.json)
- [Generated type map](analysis/generated/coffee-golf-types.tsv) and
  [method map](analysis/generated/coffee-golf-methods.tsv)
- [Upstream research index](research/README.md) — pinned Morphe repositories and documentation
  used for the tooling/patch-format research.

### Evidence

The safe screenshots, logs, and AndroidManifest are in [`evidence/`](evidence/); the evidence
README notes which screenshots were kept and which personal screens were deliberately excluded.

| Original state | Restored Saga progress |
|---|---|
| ![Original home screen with 2,600 coins and 350 gems](evidence/screenshots/before-original.png) | ![Saga map at level 198 with 999,999 coins and gems](evidence/screenshots/after-saga-restored.png) |

The original 1-day Classic streak was also present after restore; the patched shop, cosmetics,
powerups, and tournament-gate checks are shown in the other evidence screenshots.

## Repository layout

```text
coffee-golf/         this app's folder in android-apk-patches
  analysis/          reverse-engineering and save-preservation notes + generated maps
  assets/            Add to Morphe badge and Coffee Golf app icon
  dist/              prebuilt patches-1.1.0.mpp
  evidence/          AndroidManifest, safe screenshots, and build/patch logs
  patch/             Gradle Morphe patch project source
  research/          pinned upstream research references
  tools/             disassembly and xref helper scripts
  INSTALL-AND-SAVE.md  source import, installation, and save migration
  README.md          this overview
../patches-bundle.json  Morphe source metadata (v1.2.0 combined release asset)
../patches-list.json    generated patch/target metadata for source consumers
```

## Reproduction

Input APKs and full IL2CPP dumps are not redistributed. To reproduce the research, obtain your
own Coffee Golf 2.5.3 arm64 splits, dump the IL2CPP metadata, and use the method/offset tables
under `analysis/` plus the patch source under `patch/`. The native patch verifies every original
byte sequence before writing, so it will refuse a different game version or an already-modified
library.

Build the patch (JDK 17+, Android SDK API 36) from the repository root:

```bash
cd coffee-golf/patch
ANDROID_HOME="$HOME/Android/Sdk" \
ANDROID_SDK_ROOT="$HOME/Android/Sdk" \
./gradlew buildAndroid
```

The output is `coffee-golf/patch/patches/build/libs/patches-1.1.0.mpp`.

## Notes and limits

- Tested on a Xiaomi tablet running Android 16 / HyperOS 3.
- The original game's in-app account login and cloud-save components are present, but a full
  fresh-install cloud restore was not verified here.
- Modified builds are re-signed and cannot use the Play Store signing identity; Play Billing and
  competitive leaderboard behavior are outside the tested scope.
- Do not use this patch in public competitive leaderboards, for purchases, or in ways that
  violate the game's terms. Support the developers.
- The patch bundle is a Morphe-format patch; the Morphe name/logo belong to the Morphe project.

## License

GPLv3 for the patch source and the repository's original research notes. See
[LICENSE](../LICENSE) and [NOTICE](../NOTICE).

Coffee Golf, its game content, the app icon in `assets/`, and the game screenshots in `evidence/`
belong to Shallot Games and are included only as research commentary; they are not relicensed by
this repository.
Morphe is a separate project; its name and tooling are used only as the patching tool. The
repository title intentionally does not use "Morphe" as its primary name.

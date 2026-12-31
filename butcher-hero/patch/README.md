# Butcher Hero Patch (android-apk-patches)

Custom [Morphe](https://github.com/MorpheApp/morphe-patcher) patch for
**Butcher Hero** (`com.multicastgames.butcher`) version **2.2.5**, versionCode
62, arm64-v8a.

This project is not authored by or affiliated with the Morphe project. It uses
Morphe’s public patch API and Gradle plugin. The game is Unity IL2CPP; the
patch edits `lib/arm64-v8a/libil2cpp.so` at exact native file offsets.

## Patch

**Butcher Hero Unlock**

Targets `lib/arm64-v8a/libil2cpp.so`. All options are enabled by default.

| Option | Default | Effect |
|---|---|---|
| `infiniteCurrencies` | on | `CurrencyModel.Get` returns 999999.0, `HasEnough` and `TrySpend` return true |
| `infiniteGems` | on | `PlayerModel.get_Gems` returns 999999.0; `set_Gems` becomes a no-op |
| `godMode` | on | Forces the inlined `CheatsModel.GodMode` reads in incoming damage and enemy reflection |
| `oneHitMode` | on | Forces the inlined `CheatsModel.OneHitMode` reads in enemy damage resolution and outgoing-hit tracking |
| `dropMultiplier` | on | Sets the built-in `CheatsModel.DropMultiplier` default to 10 |
| `enableDebugConsole` | on | Branches `CheatsPanel.Awake` to `CheatsPanel.Setup` instead of self-destructing; experimental |
| `skipBackendConnection` | on | Forces `MainSceneInitializer.SkipBackendConnection` true; experimental |
| `bypassSaveSignature` | on | Forces `SaveSignatures.Verify` to return `SaveIntegrity.Valid`; offline/save-editing aid |

The patch validates every selected original byte sequence before writing any
edit. It refuses any other version, versionCode, ABI, or already-modified
library.

## Build

Prerequisites: JDK 17+, Android SDK with an API 36 platform, and network access
for Gradle dependencies. From the repository root:

```bash
cd butcher-hero/patch
ANDROID_HOME="$HOME/Android/Sdk" \
ANDROID_SDK_ROOT="$HOME/Android/Sdk" \
./gradlew buildAndroid
```

Output: `patches/build/libs/patches-1.0.0.mpp`.

`./gradlew generatePatchesList` regenerates the app-local metadata at
`../dist/patches-list.json`. It intentionally does not replace the repository
root `patches-list.json`, which still describes the Coffee Golf release.

The prebuilt bundle is
[`../dist/patches-1.0.0.mpp`](../dist/patches-1.0.0.mpp).

## Apply

Use an APKM/APKS bundle containing the base split and the arm64-v8a split, or
a merged arm64 APK:

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p butcher-hero/dist/patches-1.0.0.mpp \
  -e "Butcher Hero Unlock" \
  -o butcher-hero-2.2.5-patched.apk \
  butcher-hero-2.2.5.apkm
```

Options can be disabled with `-O key=false`, for example:

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p butcher-hero/dist/patches-1.0.0.mpp \
  -e "Butcher Hero Unlock" \
  -O enableDebugConsole=false \
  -O skipBackendConnection=false \
  -O bypassSaveSignature=false \
  -o butcher-hero-2.2.5-patched.apk \
  butcher-hero-2.2.5.apkm
```

## Verification performed

The bundle was applied with the Morphe Desktop 2.9.0 CLI to a local two-split
APKM built from the pulled `base.apk` and `split_config.arm64_v8a.apk`.

- All options enabled: all 13 byte-verified sites were patched in the output
  APK; the original/patched library sizes were identical (40,332,408 bytes),
  and every other byte was unchanged.
- Three experimental options disabled: the other 10 sites were patched and the
  `enableDebugConsole`, `skipBackendConnection`, and `bypassSaveSignature` sites
  remained untouched.
- The output APK passed `apksigner verify` (APK Signature Scheme v2, test
  Morphe signer).

The patched APK has **not** been installed on the phone or runtime-tested. The
phone’s Play-installed copy has a device-bound Android Keystore save key; see
[`../INSTALL-AND-SAVE.md`](../INSTALL-AND-SAVE.md) before uninstalling it.

## Important caveats

- `enableDebugConsole` restores the hidden `CheatsPanel` by branching
  `Awake` to `Setup`. Static scene inspection shows `CheatRoot` and `TabRoot`
  inactive; the full console may still require UI-root activation. This option
  is experimental and should be tested on a disposable install.
- `skipBackendConnection` bypasses backend login/cloud paths and can break
  profile or cloud features.
- `bypassSaveSignature` accepts edited local saves. It does not move a save
  between installs and does not disable cloud or shared-save trust checks.
- The game’s save key is an Android Keystore key under alias
  `devour_save_signature`. A re-signed APK cannot update the Play install in
  place. Uninstalling deletes the old private data and key.
- This repository’s root `patches-bundle.json` still points at the Coffee Golf
  v1.1.0 release. The Butcher bundle is a standalone prebuilt bundle under
  `butcher-hero/dist/`; a combined repository release is not published yet.

## Research

The full map is in
[`../analysis/butcher-hero-map.md`](../analysis/butcher-hero-map.md), with the
byte-verified candidate manifest in
[`../analysis/patch-candidates.json`](../analysis/patch-candidates.json).

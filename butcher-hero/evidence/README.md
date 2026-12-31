# Butcher Hero evidence

## Device and package

- Device: Pixel 9 Pro XL (`komodo`), Android 17 / SDK 37.
- ADB: `/home/nils/Android/Sdk/platform-tools/adb` 1.0.41
  (platform-tools 37.0.1).
- Package: `com.multicastgames.butcher`.
- Version: `2.2.5` (versionCode `62`).
- SDKs: `minSdk=24`, `targetSdk=36`, `compileSdk=36`.
- Installer: `com.android.vending`.
- First install: 2026-12-06 21:14:31.
- Last update: 2026-12-29 04:00:12.
- Installed APK paths:
  - `/data/app/~~SjY-_8uznDxrZVrzU9YSDw==/com.multicastgames.butcher-ceQqFfuFc_Yzzpnm_Q5_gQ==/base.apk`
  - `/data/app/~~SjY-_8uznDxrZVrzU9YSDw==/com.multicastgames.butcher-ceQqFfuFc_Yzzpnm_Q5_gQ==/split_config.arm64_v8a.apk`

## Pulled APKs

The original APKs are local research artifacts under `../apk/` and are ignored
by the repository’s `*.apk` rule.

```text
150,779,076 bytes  base.apk
  SHA-256 fcb4da568a4225d6d83286828a48e7c5f4ca5f52e06efcbda99333e5a55c3378

27,191,687 bytes   split_config.arm64_v8a.apk
  SHA-256 b84c3a37be98db71bbe9c794040f4b62850669761bba13e296be17c09e1441a7
```

APK signer certificate SHA-256:
`2b69f9da3d5f081e497b2545c0215fbfd6fb5b1083a5e4b78c3816dbc88f2c3e`.
The signing certificate chain reports
`CN=Android, OU=Android, O=Google Inc., L=Mountain View, ST=California, C=US`.
A patched APK with a different certificate will not update this install in
place.

## Manifest

[`AndroidManifest.xml`](AndroidManifest.xml) is the decoded manifest from the
base APK, generated with Apktool `3.0.3` (`apktool d -f -s`). The bulky decoded
resource/source tree was removed after extracting the manifest and app icon.

Manifest facts of interest:

- Application class: `com.safedk.android.SafeDKApplication`.
- Main activity: `com.unity3d.player.UnityPlayerActivity`.
- 20 declared permissions; see the manifest and the map document.
- `extractNativeLibs=true`.
- Label resource: `app_name` = “Butcher hero: hook'n'chew RPG”.
- Backup/data-extraction rules: `devour_backup_rules`,
  `devour_data_extraction_rules`.

The app icon is retained at
[`../assets/butcher-hero-icon.png`](../assets/butcher-hero-icon.png).

## Native / metadata artifacts

The `arm64-v8a` split contains:

```text
lib/arm64-v8a/libil2cpp.so      40,332,408 bytes
  SHA-256 ca6cf6540a6c56fe6f83f368da4c78833807b8df594868e73f88161976544815
  ELF build ID d88158564723a2ba8781c587ca99489936e83ead

lib/arm64-v8a/libunity.so       22,137,584 bytes
```

From the base APK:

```text
assets/bin/Data/Managed/Metadata/global-metadata.dat
  11,372,140 bytes
  SHA-256 c9f17ba7847c65b5b5dcf5b8590f2f2010383b85c1999a48318c59a380b72272

assets/bin/Data/data.unity3d
  2,582,103 bytes
  SHA-256 a1967e7e4b54434af0fc221d9547328e3eeb8b1a7696117de84f4b4c26e76e9a
```

The raw Cpp2IL output and dummy DLLs were kept outside the tracked repository.

## REA evidence

- Base APK complete archive inspection:
  `ev_b094fe2fe19303e0bd186d7349bfc51eb8a10e3b03fbfe2d86cbd0ef521258e8`.
- Base APK summary:
  `ev_e282deb7328263cf5ded5ec249df8c205aa3a7778d2777835834715386ecf3ca`.
- Arm64 split complete archive inspection:
  `ev_c04368973f88a07a496adafc295cea79c88fa5915d9f4ecf3430c9f6a9600958`.
- Arm64 split summary:
  `ev_4555f41e35f12bfb2442364415702cbab04edc03f62e5664e159c59dc977c0d1`.
- Base extraction receipt:
  `ev_d13d5c4eca52ebf15729674e327d8be4e5bea6aeb31c7bb760c222a32156b4aa`.
- Arm64 split extraction receipt:
  `ev_71529201309bd78efb59324607068202969d9cb9bacdd0383b407be8346a58a5`.

REA inspected the archive graphs and extracted the entries; the manifest was
decoded separately with Apktool. The IL2CPP metadata/code analysis used
Cpp2IL and independent Capstone verification, as described in the map.

## Patch implementation evidence

- [`patch-result-1.0.0.json`](patch-result-1.0.0.json) — Morphe CLI result for
  the all-options patch run.
- [`patch-result-options-1.0.0.json`](patch-result-options-1.0.0.json) — Morphe
  CLI result for the reduced-options run.
- [`patch-verification-1.0.0.txt`](patch-verification-1.0.0.txt) — native
  comparison for the all-options and reduced-options APKs.
- [`logs/gradle-build-1.0.0.log`](logs/gradle-build-1.0.0.log) — bundle build.
- [`logs/gradle-patchlist-1.0.0.log`](logs/gradle-patchlist-1.0.0.log) — local
  patch-list generation.
- [`logs/morphe-patch-all-1.0.0.log`](logs/morphe-patch-all-1.0.0.log) — apply
  run with all options.
- [`logs/morphe-patch-options-1.0.0.log`](logs/morphe-patch-options-1.0.0.log)
  — apply run with `enableDebugConsole`, `skipBackendConnection`, and
  `bypassSaveSignature` disabled.

Test APK outputs remain ignored under `butcher-hero/work/`. The all-options
patched APK has not been installed or runtime-tested.

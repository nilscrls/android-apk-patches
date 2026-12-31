# Morphe research — patch architecture and custom-patch workflow

Research date: 2026-12-29. This note is based on shallow local clones of the authoritative
repositories plus the official documentation. The clones are under `research/morphe/`; the
online repositories are linked below.

## 1. What Morphe is

Morphe is a hard fork of the ReVanced patching stack:

- The patcher README says it is based on prior ReVanced work and that the changes can be found
  in its Git history: [morphe-patcher README](https://github.com/MorpheApp/morphe-patcher).
- The patch repository says its patches are based on the prior work of ReVanced:
  [morphe-patches README](https://github.com/MorpheApp/morphe-patches).
- The documentation is a hard fork of `ReVanced/revanced-documentation`:
  [morphe-documentation README](https://github.com/MorpheApp/morphe-documentation).
- The shared patch library contains code forked from ReVanced and ReVanced Extended:
  [morphe-patches-library](https://github.com/MorpheApp/morphe-patches-library).

Authoritative repositories:

| Repository | Role |
|---|---|
| [MorpheApp/morphe-patcher](https://github.com/MorpheApp/morphe-patcher) | Patch execution engine, Smali and resource APIs, fingerprinting, APK merge/sign support |
| [MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches) | Official app patches (primarily YouTube, YouTube Music, Reddit, plus universal patches) |
| [MorpheApp/morphe-patches-template](https://github.com/MorpheApp/morphe-patches-template) | Scaffold for third-party patch repositories |
| [MorpheApp/morphe-patches-library](https://github.com/MorpheApp/morphe-patches-library) | Shared patch helpers and extensions, including native `hexPatch` |
| [MorpheApp/morphe-manager](https://github.com/MorpheApp/morphe-manager) | Android Manager app |
| [MorpheApp/morphe-desktop](https://github.com/MorpheApp/morphe-desktop) | Desktop GUI and CLI |

The project has a branding restriction: the name "Morphe" cannot be used as the name or primary
mark of a modified project. A custom patch repository should have its own name. This workspace
uses **android-apk-patches** for its repository and **Creep Fatheads** for patch bundles for that reason.

## 2. Patch package and execution model

The patch language is Kotlin. Since patcher 2.3.0 the old split patch types were replaced by one
`patch { }` builder that can mix bytecode, resource, and raw-file operations
(`morphe-patcher/docs/5_patcher_changes.md`). A patch repository produces an **`.mpp`** bundle, which
is a JAR/DEX container loaded by the manager or desktop CLI. Precompiled Java/Kotlin extension
code is shipped separately as an **`.mpe`** and merged into the target app before patching
(`morphe-patcher/docs/2_2_patch_anatomy.md`).

Typical lifecycle:

```kotlin
val patches = loadPatchesFromJar(setOf(File("patches.mpp")))
Patcher(PatcherConfig(apkFile = File("app.apk"))).use { patcher ->
    patcher += patches
    runBlocking { patcher().collect { /* patch results */ } }
    patcher.get()
}
```

The engine decodes DEX, manifest, and resources lazily. Files not touched by a patch are copied
unchanged. Patch metadata and options are declared in the same Kotlin builder:

```kotlin
val patch = patch(
    name = "Example",
    description = "...",
    default = true,
) {
    compatibleWith(
        Compatibility(
            name = "App",
            packageName = "com.example",
            apkFileType = ApkFileType.APK,
            targets = listOf(AppTarget(version = "1.2.3")),
        ),
    )

    val enabled by booleanOption(
        key = "enabled",
        default = true,
        title = "Feature",
        description = "What the option does.",
    )

    execute {
        // bytecode/resource/native work
    }
}
```

Patch declaration and option behavior are documented in
`morphe-patcher/docs/2_2_patch_anatomy.md`; the exact option constructors are in
`morphe-patcher/src/main/kotlin/app/morphe/patcher/patch/Option.kt`.

Important metadata fields:

- `name`, `description`, `default`
- `compatibleWith(Compatibility(...))`
- `Compatibility(name, packageName, apkFileType, appIconColor, targets)`
- `AppTarget(version, isExperimental, minSdk, versionCodes)` — use exact version/versionCode for a
  build-specific patch.
- `dependsOn(...)` — internal dependency patches are unnamed and hidden from the manager.
- `extendWith("extensions/name.mpe")` — inject compiled extension code.
- `execute { }` / `finalize { }` — patch logic.

The patcher's `--validate` mode checks that fingerprints match exactly one method and that
`minSdk` declarations agree with the target APK. A missing `minSdk` produces a validation warning;
it should be set for a public patch.

## 3. How existing patches modify apps

The official patch repository contains two broad families:

1. **Bytecode/smali patches** for Java/Kotlin apps. Common operations are:
   - `Fingerprint.method.returnEarly(true/false/0)` for premium/unlock/paywall methods.
   - `method.addInstructions(0, "... smali ...")` to insert a call to an extension.
   - `replaceInstruction`, `matchAllMethodIndicesForEach` for framework call-site rewriting.
   - `addMethod`, `addPatchInterface` for injected code.
2. **Manifest/resource patches**:
   - `resourceXml("AndroidManifest.xml")` and `res/xml` edits.
   - `resourceXml("res/values/strings.xml").resource("name").text = ...`.
   - `resourceFile(path, copy)` and `deleteResource(path)` for raw entries.

Representative examples in the local clone:

- `morphe-patches/patches/src/main/kotlin/app/morphe/patches/youtube/ad/HideAdsPatch.kt`
- `morphe-patches/patches/src/main/kotlin/app/morphe/patches/shared/ad/HideFullscreenAdsPatch.kt`
- `morphe-patches/patches/src/main/kotlin/app/morphe/patches/all/misc/debugging/EnableAndroidDebuggingPatch.kt`
- `morphe-patches/patches/src/main/kotlin/app/morphe/patches/all/misc/network/OverrideCertificatePinningPatch.kt`
- `morphe-patches/patches/src/main/kotlin/app/morphe/patches/all/misc/signature/SpoofSignaturePatch.kt`
- `morphe-patches/patches/src/main/kotlin/app/morphe/patches/all/misc/installer/ChangeInstallerSource.kt`

The official README lists YouTube Music, YouTube, Reddit, and universal patches. There is no
Coffee Golf patch and no official Unity/IL2CPP-specific patch in `morphe-patches`. A recursive
search of the five cloned repositories for `coffee`, `shallot`, `il2cpp`, and `pairip` found no
Coffee Golf or IL2CPP-specific implementation.

## 4. Native-file patching is supported

The official patch repo is Java/Smali-centric, but Morphe's shared library has a public native
file patcher:

`research/morphe/morphe-patches-library/patch-library/src/main/kotlin/app/morphe/patches/all/misc/hex/HexPatchBuilder.kt`

It exposes:

```kotlin
hexPatch {
    "AA BB ..." asPatternTo "CC DD ..." inFile "lib/arm64-v8a/libil2cpp.so"
}
```

Implementation facts:

- It opens the target entry with `resourceFile(path, true)`.
- It searches for the **first** occurrence with a buffered Boyer-Moore-style search.
- If the pattern is absent it throws `PatchException`.
- Replacement bytes are zero-padded to the original pattern length, so a patch cannot grow a file.
- It is not in the official patch bundle by default; a custom repo must depend on
  `app.morphe:morphe-patches-library` or implement its own raw-file edit. Our Coffee Golf patch
  implements the latter with explicit file offsets and byte validation.

For a version-specific game patch, direct offsets plus validation is safer than a short pattern
search: an ambiguous pattern can match the wrong method. The Coffee Golf patch validates each
method's original bytes before writing anything.

## 5. Split APK handling

Morphe supports `.apks`, `.apkm`, and `.xapk` bundles. `SplitArchive`:

- Treats root-level `.apk` entries as modules.
- Finds the base module by conventional name or by inspecting its manifest.
- Determines the split modules a device needs.
- Merges the modules into one installable APK via `ApkMerger`.

Relevant files:

- `morphe-patcher/src/main/kotlin/app/morphe/patcher/apk/SplitArchive.kt`
- `morphe-patcher/src/main/kotlin/app/morphe/patcher/apk/ApkMerger.kt`

This matters for Coffee Golf: the installed package is a base split plus
`split_config.arm64_v8a.apk`. A patch input must be an `.apkm`/`.apks`/`.xapk` containing both
modules, or the already-merged APK. Patching only the 104 MB base APK is insufficient because the
base contains no native libraries.

The Coffee Golf custom patch declares `ApkFileType.APKM` and an arm64 version code. The desktop
CLI merged the two splits, applied the patch, rebuilt the APK, and signed it successfully.

## 6. Manager, desktop CLI, and signing

`morphe-desktop` provides both a GUI and a command-line patcher. The tested CLI form is:

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p patches-1.0.0.mpp \
  -o coffee-golf-patched.apk \
  coffee-golf-2.5.3.apkm
```

Useful flags:

- `--validate` for fingerprint/minSdk validation.
- `-e "Patch Name"` to enable a specific patch; required when setting options.
- `-O key=value` to set patch options.
- `-i [serial]` to install through ADB.
- `-o path` for output.
- `--unsigned`, `--keystore`, `--signer` for signing control.

Desktop writes a signed APK with a default keystore (`morphe.keystore` under the data root).
That changes the Android package signature. The original app must be uninstalled before a
signature-mismatched install unless the patch keeps the original signature (which this game does
not require; see the main Coffee Golf map for the app's observed checks).

Manager consumes patch repositories through release metadata and supports signed bundles.
Bundle signing is separate from the patched app's APK signature.

## 7. Practical constraints for a custom game patch

- **Exact build gating:** pin package, version, versionCode, ABI, and `minSdk`. Native offsets
  are build-specific.
- **Re-signing:** the patched app is signed by Morphe/your key. Apps that check their own
  signature may need `retainOriginalV1Signature()` or `retainOriginalV2Signature()`; Coffee Golf's
  observed game code does not contain an app-specific signature gate.
- **Splits:** use a complete split archive; `arm64-v8a` is required for Coffee Golf.
- **Native/IL2CPP:** Morphe does not offer a high-level IL2CPP type/method API. You must map
  methods externally (Il2CppDumper), then patch raw ELF bytes. A future game update can move every
  offset; do not broaden `AppTarget.version` without re-verifying.
- **App-store billing:** a re-signed APK will not have the Play Store signature; Google Play
  billing may refuse purchases. The Coffee Golf patch bypasses the two non-consumable entitlements
  locally rather than trying to make billing work.
- **Online state:** Coffee Golf uses Unity Cloud Save, Authentication, Leaderboards, Friends, and
  Cloud Code. Locally forced balances may sync or be overwritten by cloud data; leaderboard
  integrity is a separate server-side concern.
- **No PairIP:** the APK has no `com.google.android.apps.pairip` or `libpairipcore.so`. The
  "IntegrityManager" found in the Java layer belongs to Facebook App Events, not Play Integrity.

## 8. Build and release workflow

The template uses the `software.morphe.patches` Gradle plugin 2.3.1 and Morphe patcher 2.9.2:

```bash
./gradlew buildAndroid
# output: patches/build/libs/patches-<version>.mpp
```

The template's `release.yml` generates release metadata and performs optional bundle signing.
The custom Coffee Golf project was built with:

```bash
cd android-apk-patches/coffee-golf/patch
ANDROID_HOME="$HOME/Android/Sdk" \
ANDROID_SDK_ROOT="$HOME/Android/Sdk" \
JAVA_HOME="/usr/lib/jvm/temurin-25-jdk-amd64" \
./gradlew buildAndroid
```

Build result: `patches-1.0.0.mpp`, 35,680 bytes, SHA-256
`e8905346df3925ed7c286b145d2dfcce6f2070cc6c7f0e84531d1b68bff79f81`.

## 9. Source snapshot

Shallow clone commits used for this research:

| Repository | Commit |
|---|---|
| morphe-patcher | `f6c415db98ae` |
| morphe-patches | `99002f12e624` |
| morphe-patches-template | `e36d198ed05e` |
| morphe-documentation | `b3bc42410330` |
| morphe-patches-library | `2f57b25a39e9` |

Key references:

- [Patcher docs: introduction](https://github.com/MorpheApp/morphe-patcher/blob/main/docs/1_patcher_intro.md)
- [Patcher docs: patch anatomy](https://github.com/MorpheApp/morphe-patcher/blob/main/docs/2_2_patch_anatomy.md)
- [Patcher docs: APIs](https://github.com/MorpheApp/morphe-patcher/blob/main/docs/4_apis.md)
- [Patcher docs: changes](https://github.com/MorpheApp/morphe-patcher/blob/main/docs/5_patcher_changes.md)
- [Patch template README](https://github.com/MorpheApp/morphe-patches-template)
- [Desktop documentation](https://github.com/MorpheApp/morphe-desktop/blob/main/docs/documentation.md)
- [Manager repository](https://github.com/MorpheApp/morphe-manager)

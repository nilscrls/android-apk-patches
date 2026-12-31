# Install and save handling — Butcher Hero

This repository contains the patch, not a pre-patched game APK. Use it on your
own Butcher Hero 2.2.5 (versionCode 62, arm64-v8a) split bundle.

## Apply the patch

The prebuilt bundle is
[`dist/patches-1.0.0.mpp`](dist/patches-1.0.0.mpp) (37,687 bytes,
SHA-256 `93f05971f6f3875614626708499d58359a2cb3e73135d51e133c1fe03bc2e656`).

### Morphe Manager (Android, local source)

1. Open **Morphe Manager**.
2. Go to **Sources** → **+** → **Local**.
3. Select `patches-1.0.0.mpp` and tap **Add**.
4. Enable the source. It appears as **Creep Fatheads (Butcher Hero)**, version
   **1.0.0**.
5. Open **Butcher Hero**, enable **Butcher Hero Unlock**, and patch.

The repository root remote source is now the `v1.2.0` combined release and
includes **Butcher Hero Unlock** alongside Coffee Golf Unlock. The standalone
`patches-1.0.0.mpp` in this folder remains available for local use.

### Morphe Desktop

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p butcher-hero/dist/patches-1.0.0.mpp \
  -e "Butcher Hero Unlock" \
  -o butcher-hero-2.2.5-patched.apk \
  butcher-hero-2.2.5.apkm
```

The input can be an APKM/APKS containing the base and arm64-v8a splits, or a
merged arm64 APK. The patch fails if the expected original bytes are absent.

### Options

All eight options are enabled by default. To reduce risk for a first test,
disable the experimental backend and save edits while retaining the gameplay
changes:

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

| Option | Default | Notes |
|---|---|---|
| `infiniteCurrencies` | on | Soft-currency getter/affordability/spend edits |
| `infiniteGems` | on | Gem getter plus no-op setter |
| `godMode` | on | Removes incoming damage and reflection |
| `oneHitMode` | on | Forces the One Hit flag reads |
| `dropMultiplier` | on | Starts the drop multiplier at 10 |
| `enableDebugConsole` | on | Experimental; the scene may still need UI-root activation |
| `skipBackendConnection` | on | Experimental; skips backend/cloud login |
| `bypassSaveSignature` | on | For offline edited/restored saves; cloud checks remain |

## Save preservation is the hard part

The game’s own save-integrity key is an Android Keystore key with alias
`devour_save_signature`. It is not exportable. A patched APK must be signed
with a different certificate, so Android will treat it as a different app;
it cannot update the Play Store installation in place.

Consequences:

- A normal uninstall deletes the old app data and the old keystore alias.
- A plain `pm uninstall -k` is not sufficient: retained data still has the old
  signature record, and a differently signed update is rejected.
- A fresh patched install creates fresh keys and saves.
- Copying only the old save files to a patched install normally leaves them
  signed by the old, now-missing key. The `bypassSaveSignature` option can
  accept those local files, but the files still have to be copied into the new
  app’s private data directory first.

### If the device is rooted

This is the cleanest local path if you have root/privileged backup access:

1. Before uninstalling, back up the app’s private data directory
   (`/data/user/0/com.multicastgames.butcher`, especially its `files` and
   `shared_prefs` data) with a root-aware backup tool.
2. Uninstall the Play Store build.
3. Install the patched APK, ideally with `bypassSaveSignature` enabled.
4. Before first launch, restore the backed-up app data into the new install.
5. Launch and check the save.

The old Android Keystore key does not need to be preserved if
`bypassSaveSignature` is enabled. Restoring the old keystore service state is
not a supported or portable route.

### If the device is not rooted

On stock Android, there is no verified way to move an app’s private data to a
differently signed package. The available options are:

- Use a separate test device or emulator for the patched install, preserving
  the phone’s original save.
- If the game’s account/cloud-save system can recover progress after a fresh
  install, use that account path. This has not been end-to-end verified here.
- The hidden developer console contains save-export/cloud-save actions, but it
  is disabled in the shipped build and cannot be used before patching.

Do not uninstall the only copy of your progress until one of these routes is
confirmed.

## Verification status

The bundle was successfully applied to a temporary two-split APKM and all 13
native sites were verified in the output. The output APK passed `apksigner
verify`. The patched game has **not** been installed on the phone or
runtime-tested because of the save-key/signature implications above.

## Notes and limits

- Intended build: `2.2.5`, versionCode `62`, arm64-v8a.
- Modified builds are re-signed and cannot use the Play Store signing identity.
  Play Billing and cloud/backend behavior are outside the tested scope.
- Do not use the patch for purchases, public competitive modes, or in ways that
  violate the game’s terms. Support the developers.
- The patch bundle is Morphe format; Morphe names and tooling belong to the
  Morphe project.

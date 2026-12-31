# Prebuilt patch bundle

`patches-1.0.0.mpp` is the compiled **Butcher Hero Unlock** patch for Butcher
Hero 2.2.5 (versionCode 62, arm64-v8a).

- SHA-256: `93f05971f6f3875614626708499d58359a2cb3e73135d51e133c1fe03bc2e656`
- Size: 37,687 bytes
- Manifest name: **Creep Fatheads (Butcher Hero)**
- Bundle version: **1.0.0**
- Patcher version: **2.9.2**

The matched source is in [`../patch/`](../patch/). App-local patch metadata is
in [`patches-list.json`](patches-list.json). The patch has eight options, all
enabled by default:

```text
infiniteCurrencies
infiniteGems
godMode
oneHitMode
dropMultiplier
enableDebugConsole
skipBackendConnection
bypassSaveSignature
```

The bundle was applied to a temporary APKM from the pulled base and arm64
splits; all 13 native patches were verified in the output. It has not been
installed or runtime-tested. See
[`../INSTALL-AND-SAVE.md`](../INSTALL-AND-SAVE.md) for the Android Keystore
save-key caveat and the experimental options.

This repository does not include the game APK or pre-patched game APK. The
root [`../../patches-bundle.json`](../../patches-bundle.json) still points at
the Coffee Golf v1.1.0 release; this Butcher bundle is distributed separately
until a combined release is published.

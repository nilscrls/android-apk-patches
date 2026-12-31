# Combined Morphe patch source

Builds the repository-root Morphe bundle containing:

- **Coffee Golf Unlock** — Coffee Golf 2.5.3 (versionCode 76, arm64-v8a)
- **Butcher Hero Unlock** — Butcher Hero 2.2.5 (versionCode 62, arm64-v8a)

This project does not duplicate the app patch implementations. It compiles the
two app patch sources directly:

```text
../../coffee-golf/patch/patches/src/main/kotlin/app/nils/coffeegolf
../../butcher-hero/patch/patches/src/main/kotlin/app/nils/butcherhero
```

The combined bundle is versioned independently from the per-app bundles. The
root source metadata is [`../patches-bundle.json`](../patches-bundle.json); the
current combined release is `v1.2.0`.

## Build

Prerequisites: JDK 17+, Android SDK with an API 36 platform, and network access
for Gradle dependencies. From the repository root:

```bash
cd patch
ANDROID_HOME="$HOME/Android/Sdk" \
ANDROID_SDK_ROOT="$HOME/Android/Sdk" \
./gradlew buildAndroid
```

Output: `patches/build/libs/patches-1.2.0.mpp`.

Regenerate the root metadata with:

```bash
./gradlew generatePatchesList
```

That updates [`../patches-list.json`](../patches-list.json) with both patches.

## Release asset

The prebuilt combined bundle is in [`../dist/`](../dist/). The release metadata
points to `patches-1.2.0.mpp` at the repository's `v1.2.0` release.

The per-app bundles remain available from
[`../coffee-golf/dist/`](../coffee-golf/dist/) and
[`../butcher-hero/dist/`](../butcher-hero/dist/) for local/offline use.

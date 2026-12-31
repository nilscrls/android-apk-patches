# android-apk-patches

Reverse-engineering notes and [Morphe](https://github.com/MorpheApp/morphe-patcher) patches for
Android apps. Each app has its own folder so more apps can be added over time.

This is an unofficial research project and is **not** affiliated with Morphe, Shallot Games,
Multicast Games, or any other app developer.

## Apps

| App | Folder | Patch |
|---|---|---|
| Coffee Golf 2.5.3 (`com.shallotgames.coffeegolf`) | [`coffee-golf/`](coffee-golf/) | [Coffee Golf Unlock](coffee-golf/README.md) |
| Butcher Hero 2.2.5 (`com.multicastgames.butcher`) | [`butcher-hero/`](butcher-hero/) | [Butcher Hero Unlock](butcher-hero/README.md) |

### Add to Morphe

| Coffee Golf | Butcher Hero |
|---|---|
| <a href="https://morphe.software/add-source?github=nilscrls/android-apk-patches&amp;app=com.shallotgames.coffeegolf&amp;appName=Coffee%20Golf&amp;appIcon=https%3A%2F%2Fraw.githubusercontent.com%2Fnilscrls%2Fandroid-apk-patches%2Fmain%2Fcoffee-golf%2Fassets%2Fcoffee-golf-icon.png"><img src="coffee-golf/assets/add-to-morphe.svg" alt="Add Coffee Golf to Morphe" height="48"></a> | <a href="https://morphe.software/add-source?github=nilscrls/android-apk-patches&amp;app=com.multicastgames.butcher&amp;appName=Butcher%20Hero&amp;appIcon=https%3A%2F%2Fraw.githubusercontent.com%2Fnilscrls%2Fandroid-apk-patches%2Fmain%2Fbutcher-hero%2Fassets%2Fbutcher-hero-icon.png"><img src="butcher-hero/assets/add-to-morphe.svg" alt="Add Butcher Hero to Morphe" height="48"></a> |

These buttons open Morphe with this repository scoped to the selected app. The
root `v1.2.0` source bundle contains both Coffee Golf Unlock and Butcher Hero
Unlock.

## Morphe source

The repository root stays the Morphe source:

- [`patches-bundle.json`](patches-bundle.json) — source metadata pointing at the latest release
  bundle.
- [`patches-list.json`](patches-list.json) — generated patch and target metadata.

Each app folder contains its own patch source, prebuilt bundle, research, evidence, and
installation notes. For Coffee Golf, see [`coffee-golf/README.md`](coffee-golf/README.md) and
[`coffee-golf/INSTALL-AND-SAVE.md`](coffee-golf/INSTALL-AND-SAVE.md). For Butcher Hero, see
[`butcher-hero/README.md`](butcher-hero/README.md) and
[`butcher-hero/INSTALL-AND-SAVE.md`](butcher-hero/INSTALL-AND-SAVE.md).

The root `patches-bundle.json` points at the `v1.2.0` combined release containing both patches.
The per-app bundles remain available under [`coffee-golf/dist/`](coffee-golf/dist/) and
[`butcher-hero/dist/`](butcher-hero/dist/) for local/offline use.

## Repository layout

```text
coffee-golf/         Coffee Golf research, patch source, evidence, and prebuilt bundle
  analysis/          reverse-engineering and save-preservation notes + generated maps
  assets/            Add to Morphe badge and Coffee Golf app icon
  dist/              prebuilt patches-1.1.0.mpp
  evidence/          AndroidManifest, safe screenshots, and build/patch logs
  patch/             Gradle Morphe patch project source
  research/          pinned upstream research references
  tools/             disassembly and xref helper scripts
  INSTALL-AND-SAVE.md  source import, installation, and save migration
  README.md          Coffee Golf patch and research overview
butcher-hero/        Butcher Hero research, patch source, and prebuilt bundle
  analysis/          subsystem map, IAP catalog, generated maps, patch candidates
  apk/               pulled base + arm64 split APKs (ignored by Git)
  assets/            app icon
  dist/              prebuilt patches-1.0.0.mpp
  evidence/          AndroidManifest, pull notes, build/patch logs, verification
  patch/             Gradle Morphe patch project source
  tools/             IL2CPP map generator and notes
  INSTALL-AND-SAVE.md  source import, installation, and save handling
  README.md          Butcher Hero patch and research overview
dist/                 combined prebuilt patches-1.2.0.mpp for the root source
patch/                combined Gradle project compiling both app patch sources
patches-bundle.json  Morphe source metadata (v1.2.0 combined release)
patches-list.json    generated patch/target metadata for both apps
```

## License

GPLv3 for the patch source and original research notes. See [LICENSE](LICENSE) and
[NOTICE](NOTICE). App names, game content, icons, and screenshots belong to their respective
owners and are included only as research commentary.

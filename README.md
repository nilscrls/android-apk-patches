# android-apk-patches

Reverse-engineering notes and [Morphe](https://github.com/MorpheApp/morphe-patcher) patches for
Android apps. Each app has its own folder so more apps can be added over time.

This is an unofficial research project and is **not** affiliated with Morphe, Shallot Games, or
any other app developer.

## Apps

| App | Folder | Patch |
|---|---|---|
| Coffee Golf 2.5.3 (`com.shallotgames.coffeegolf`) | [`coffee-golf/`](coffee-golf/) | [Coffee Golf Unlock](coffee-golf/README.md) |

## Morphe source

The repository root stays the Morphe source:

- [`patches-bundle.json`](patches-bundle.json) — source metadata pointing at the latest release
  bundle.
- [`patches-list.json`](patches-list.json) — generated patch and target metadata.

Each app folder contains its own patch source, prebuilt bundle, research, evidence, and
installation notes. For Coffee Golf, see [`coffee-golf/README.md`](coffee-golf/README.md) and
[`coffee-golf/INSTALL-AND-SAVE.md`](coffee-golf/INSTALL-AND-SAVE.md).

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
patches-bundle.json  Morphe source metadata (points at the latest release asset)
patches-list.json    generated patch/target metadata for source consumers
```

## License

GPLv3 for the patch source and original research notes. See [LICENSE](LICENSE) and
[NOTICE](NOTICE). App names, game content, icons, and screenshots belong to their respective
owners and are included only as research commentary.

# Coffee Golf reverse-engineering deliverables

- [Coffee Golf 2.5.3 map and patch plan](coffee-golf-map.md) — APK inventory, IL2CPP
  architecture, IAP/economy/ads/hearts mapping, exact native patch targets, risks, and test
  notes.
- [Morphe research](morphe-research.md) — how Morphe patches are packaged and applied, native
  patching support, split-APK handling, and custom-patch workflow.
- [Save-preservation research](save-preservation.md) — Android signature rules, `adb backup` /
  Google restore behavior, and the verified Xiaomi local backup/restore route.
- [Machine-readable patch targets](coffee-golf-targets.json)
- [IAP product catalog](iap-product-catalog.json)
- [Serialized HeartManager and BundleData values](serialized-values.txt)
- [Generated app type map](generated/coffee-golf-types.tsv)
- [Generated app method map](generated/coffee-golf-methods.tsv)

Patch project: [patch/](../patch).

Prebuilt patch bundle: [patches-1.1.0.mpp](../dist/patches-1.1.0.mpp).

Install and save-migration instructions: [INSTALL-AND-SAVE.md](../INSTALL-AND-SAVE.md).

The original game APKs, raw IL2CPP dump files, device backups, and patched APKs are not
included in this repository. The analysis above records the hashes, offsets, and evidence from
the local research workspace; see [evidence/](../evidence/) for the retained screenshots, logs,
and Android manifest.

# Upstream research references

The patch project uses the public Morphe patch API and Gradle plugin. The upstream repositories
were inspected while researching patch format, native patching, and patch-manager behavior. They
are **not vendored** in this repository; use the pinned links below if you need the source.

| Project | Inspected revision | Used for |
|---|---|---|
| [morphe-patcher](https://github.com/MorpheApp/morphe-patcher) | v2.9.2, `f6c415d` | Patch API, native patch targets, patch-bundle loading |
| [morphe-patches-gradle-plugin](https://github.com/MorpheApp/morphe-patches-gradle-plugin) | v2.3.1, `bd6d385` | Building the `.mpp` bundle |
| [morphe-patches-template](https://github.com/MorpheApp/morphe-patches-template) | `e36d198` | Project layout and patch boilerplate |
| [morphe-patches](https://github.com/MorpheApp/morphe-patches) | v2.8.0, `99002f1` | Existing patch examples and conventions |
| [morphe-patches-library](https://github.com/MorpheApp/morphe-patches-library) | `2f57b25` | Patch helpers / common extensions |
| [morphe-documentation](https://github.com/MorpheApp/morphe-documentation) | `b3bc424` | Patching and development documentation |
| [Morphe Manager](https://github.com/MorpheApp/morphe-manager) | 2.13.0 installed on the test device | Local patch-source behavior; [patch sources guide](https://github.com/MorpheApp/morphe-manager/blob/main/docs/patch-sources.md) |
| [Morphe Desktop](https://github.com/MorpheApp/morphe-desktop) | 2.9.0 | Applying the patch on a computer |

The local findings are summarized in
[`../analysis/morphe-research.md`](../analysis/morphe-research.md). The patch-specific mapping
and targets are in [`../analysis/coffee-golf-map.md`](../analysis/coffee-golf-map.md) and
[`../analysis/coffee-golf-targets.json`](../analysis/coffee-golf-targets.json).

No upstream project's code is claimed as original work in this repository. The Coffee Golf
patch source is GPLv3 and is based on the Morphe patches template/API.

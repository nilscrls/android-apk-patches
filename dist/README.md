# Prebuilt combined patch bundle

`patches-1.2.0.mpp` is the repository-root Morphe source bundle for this
release. It contains both app patches:

- **Coffee Golf Unlock** — Coffee Golf 2.5.3 (versionCode 76, arm64-v8a)
- **Butcher Hero Unlock** — Butcher Hero 2.2.5 (versionCode 62, arm64-v8a)

| Field | Value |
|---|---|
| Bundle version | `1.2.0` |
| Manifest name | `Creep Fatheads` |
| SHA-256 | `2a4648c38857f2aebdc0390995f15c6a9cd7723e211ce005f404dfbbba4efe23` |
| Size | `52,306` bytes |
| Patcher version | `2.9.2` |

The matched combined source is in [`../patch/`](../patch/), which compiles the
two app patch implementations directly from:

- [`../coffee-golf/patch/`](../coffee-golf/patch/)
- [`../butcher-hero/patch/`](../butcher-hero/patch/)

The per-app bundles remain available in
[`../coffee-golf/dist/`](../coffee-golf/dist/) and
[`../butcher-hero/dist/`](../butcher-hero/dist/).

The root source metadata is
[`../patches-bundle.json`](../patches-bundle.json), which points at this
release's `patches-1.2.0.mpp` asset. The generated patch metadata is
[`../patches-list.json`](../patches-list.json).

The combined bundle was applied with Morphe Desktop 2.9.0 to local Coffee Golf
2.5.3 and Butcher Hero 2.2.5 APKMs; both patch operations succeeded.

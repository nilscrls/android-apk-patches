# Butcher Hero patch and research

Reverse-engineering map and custom Morphe patch for **Butcher hero:
hook'n'chew RPG** (`com.multicastgames.butcher`), version **2.2.5**
(versionCode **62**, arm64-v8a). The APK set was pulled from a USB-connected
Pixel 9 Pro XL.

**Status:** the **Butcher Hero Unlock** Morphe patch is built and has been
applied to a temporary APKM. It has not been installed on the phone or
runtime-tested yet.

The game is Unity 6000.2.6f2 **IL2CPP**, so the game logic is native code in
`lib/arm64-v8a/libil2cpp.so`. The base APK contains the UI/assets and payment
bridges; the arm64 split contains the Unity and IL2CPP native libraries.

<a href="https://morphe.software/add-source?github=nilscrls/android-apk-patches&amp;app=com.multicastgames.butcher&amp;appName=Butcher%20Hero&amp;appIcon=https%3A%2F%2Fraw.githubusercontent.com%2Fnilscrls%2Fandroid-apk-patches%2Fmain%2Fbutcher-hero%2Fassets%2Fbutcher-hero-icon.png">
  <img src="assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

Click the button to open Morphe and add this repository as a patch source
scoped to Butcher Hero. The root source currently points at the Coffee Golf
release; until a combined release is published, the local
[`dist/patches-1.0.0.mpp`](dist/patches-1.0.0.mpp) is the bundle containing
**Butcher Hero Unlock**.

## Start here

- [Install and save-handling guide](INSTALL-AND-SAVE.md)
- [Prebuilt patch bundle](dist/patches-1.0.0.mpp)
- [Patch source and options](patch/README.md)
- [Architecture, subsystem, save, IAP, and patch-target map](analysis/butcher-hero-map.md)
- [Machine-readable native patch candidates](analysis/patch-candidates.json)
- [IAP product catalog](analysis/iap-product-catalog.json)
- [Generated type map](analysis/generated/butcher-hero-types.tsv)
- [Generated method map with exact RVAs and file offsets](analysis/generated/butcher-hero-methods.tsv)
- [Generated assembly inventory](analysis/generated/butcher-hero-assemblies.tsv)
- [Evidence notes](evidence/README.md)
- [Map-generation tool](tools/README.md)

## Key findings

- **Package:** `com.multicastgames.butcher`, version 2.2.5 (62), installer
  `com.android.vending`.
- **Engine:** Unity `6000.2.6f2`, IL2CPP metadata `31.1`, only `arm64-v8a`.
- **Code size:** 3,942 app-owned types and 23,389 methods across
  `Assembly-CSharp` and the `Multicast.*` libraries; 83,664 methods across all
  134 IL2CPP assemblies.
- **Patch:** `Butcher Hero Unlock` — 8 options and 13 byte-validated native
  edits, in [`dist/patches-1.0.0.mpp`](dist/patches-1.0.0.mpp).
- **Currency split:** premium gems are held directly in `PlayerUd.Gems` and
  read/written through `PlayerModel.get_Gems` / `set_Gems`; other currencies
  use `CurrencyModel` and its `CurrencyUd.Balances` dictionary.
- **Built-in developer console:** the scene contains `CheatsPanel`, a
  `CheatsModel` with GodMode/OneHitMode/DropMultiplier/etc., and a hidden
  `Cheats` HUD object. `CheatsPanel.Awake` normally deactivates the object and
  destroys itself, so the console is disabled in the shipped build.
- **Saves:** MessagePack user-data snapshots in a custom signed container.
  The signature is HMAC-SHA256 using Android Keystore alias
  `devour_save_signature`. `SaveIntegrity` and `SaveSignatures` are the
  game-level save-integrity layer.
- **IAP:** product keys and values are serialized in a Unity asset; the 17
  product keys include gem packs, event boosts, NoAds, island passes, SoulPass,
  CrystalPass, and ChaoticSoulOffer. Storefront IDs and payment processing are
  resolved at runtime through the payment providers.
- **Protection:** `SafeDKApplication` is the Android application class;
  PGL/ByteDance security libraries and Adjust/Google license-checking strings
  are present. No PairIP package or app-owned Java integrity gate was found.
  Re-signing still needs a real-device smoke test.

![Butcher Hero app icon](assets/butcher-hero-icon.png)

## Repository note

The original APKs, raw Cpp2IL output, Cpp2IL dummy DLLs, and test-patched APK
are local research artifacts and are not intended to be published. The local
working copy has the two pulled APKs under [`apk/`](apk/), which is ignored by
the repository’s `*.apk` rule. The map, generated indexes, patch candidates,
patch source, and prebuilt `.mpp` bundle are tracked.

Butcher Hero, its game content, and the app icon in `assets/` belong to
Multicast Games and are included only as research commentary. Morphe is a
separate project; its name and tooling are used only as the patching tool. The
repository’s original research and patch source are GPLv3.

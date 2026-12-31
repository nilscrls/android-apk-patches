# Coffee Golf 2.5.3 — REA inventory and custom-patch map

Analysis date: 2026-12-29 (Europe/Paris). Target pulled from a USB-connected tablet.

> **Repository scope:** this is a cleaned public copy of the research workspace. Original game
> APKs, raw IL2CPP dump files, device backups, account data, third-party decompiled files, and
> pre-patched APKs are intentionally not included. References to paths such as `work/...` or
> `apk/...` identify the original local research workspace. Retained evidence is under
> [`../evidence/`](../evidence/).

## 1. Executive summary

- **Package:** `com.shallotgames.coffeegolf` (Coffee Golf, Shallot Games).
- **Installed build:** version `2.5.3`, versionCode `76`, minSdk `32`, targetSdk `36`, installer
  `com.android.vending`.
- **Distribution:** split APK — a 104 MiB base split and a 39 MiB `arm64-v8a` config split. The
  base split contains no native libraries; the game code is in the config split.
- **Engine:** Unity `6000.3.30f1`, IL2CPP, metadata version `39`.
- **App code location:** there are no meaningful app-owned Java/Kotlin classes (only generated
  `R` classes); game logic is compiled into `lib/arm64-v8a/libil2cpp.so`.
- **Existing public Morphe patch:** none found in the official `morphe-patches` repository for
  Coffee Golf, and no Unity/IL2CPP-specific patch in that repository.
- **Protection:** no PairIP / `libpairipcore.so`; no app-specific signature gate found in the
  IL2CPP code. The Java `IntegrityManager` is Facebook App Events, not Play Integrity.
- **Custom patch:** a ten-option, 27-edit Morphe patch was written, built, applied to the
  split bundle, installed on the tablet, and runtime-tested. The original save/progress was
  restored from a Xiaomi local backup after the re-signed APK was installed. The patch source
  is under [`../patch/`](../patch/) and the prebuilt bundle is
  [`../dist/patches-1.1.0.mpp`](../dist/patches-1.1.0.mpp).

## 2. Device pull

| Item | Observed value |
|---|---|
| Device | Xiaomi tablet (Android 16 / HyperOS 3) |
| Package | `com.shallotgames.coffeegolf` |
| Version | `2.5.3` (`versionCode=76`) |
| SDKs | `minSdk=32`, `targetSdk=36` |
| Installer | `com.android.vending` |
| Install / update time | `2026-12-23 17:32:14` |
| Pulled files | `base.apk` and `split_config.arm64_v8a.apk` |

Input artifact identities (not redistributed; listed for reproducibility):

| File | Size (bytes) | SHA-256 | Role |
|---|---:|---|---|
| `coffee-golf-2.5.3-base.apk` | 108,223,264 | `7cf022bd26adc56c5f9c1f1a9e5be2e4321f40b5a788688195704ea48dbf6387` | DEX, resources, Unity data, metadata, SDK assets |
| `coffee-golf-2.5.3-arm64_v8a.apk` | 38,995,130 | `201d98812b3299952983f98ba3995577345c6cb94862806d75534b2693337eb6` | arm64 native libraries, including `libil2cpp.so` |

The generated split archive and merged patched result used during testing are not included in
this repository.

## 3. APK composition and identity

### Android manifest

Observed in [AndroidManifest.xml](../evidence/AndroidManifest.xml):

- Package `com.shallotgames.coffeegolf`; split declaration types `base__abi`.
- Main launcher activity `com.unity3d.player.UnityPlayerActivity`, portrait.
- Deep links under `https://shallotgames.com/coffeegolf/addfriend` and
  `https://shallotgames.com/coffeegolf/openfeature`.
- Billing/ads permissions, including `com.android.vending.BILLING` and
  `com.android.vending.CHECK_LICENSE`.
- Google Play Billing client metadata version `9.0.0`.
- Facebook SDK, Firebase, AppLovin MAX, Google Mobile Ads, Unity Ads, ironSource, Vungle,
  BidMachine, Mintegral/MBridge, Fyber, and Facebook Audience Network components.
- Unity `extractNativeLibs=true`.

### Base split

- Unity payload:
  - `assets/bin/Data/data.unity3d` (UnityFS, engine version `6000.3.30f1`)
  - `assets/bin/Data/Managed/Metadata/global-metadata.dat` (metadata version `39`)
  - `assets/bin/Data/Managed/Resources/*.dll-resources.dat`
  - `assets/aa/` Addressables catalog and bundles, including localization bundles
- DEX: `classes.dex` through `classes7.dex` plus the Audience Network DEX under
  `assets/audience_network/`.
- No `lib/` directory in the base split.

### Arm64 split

- `lib/arm64-v8a/libil2cpp.so` — 100,728,528 bytes, SHA-256
  `a125f409420b9c1c02598b94535b5b8090b5ca65a991da12978017f731361e1a`.
- `lib/arm64-v8a/libunity.so` (23.5 MB), `libmain.so`, `libunitycoherencenative.so`,
  `lib_burst_generated.so`, Firebase C++ libraries, AppLovin crash reporter, Lofelt haptics,
  `libswappywrapper.so`, and supporting native libraries.

### IL2CPP image inventory

The metadata dump reports these application-relevant assemblies, among others:

- `Assembly-CSharp.dll` (game code)
- `Unity.Purchasing.dll`, `Unity.Purchasing.Stores.dll`, `Unity.Purchasing.PaymentProviderService.dll`
- `Unity.Services.CloudSave.dll`, `Unity.Services.Authentication.dll`,
  `Unity.Services.Leaderboards.dll`, `Unity.Services.CloudCode.dll`
- `Unity.Localization.dll`, `Unity.Addressables.dll`, `Unity.ResourceManager.dll`
- `Firebase.*`, `Facebook.Unity.*`, `MaxSdk.Scripts.dll`, `Lofelt.NiceVibrations.dll`

The full parsed class list contains **266 top-level types** in the `Shallot*` namespaces and
**2,269 methods**; the generated tables are in
[coffee-golf-types.tsv](generated/coffee-golf-types.tsv) and
[coffee-golf-methods.tsv](generated/coffee-golf-methods.tsv).

## 4. Game subsystems relevant to a custom patch

### 4.1 Currencies and economy

`Shallot.CoffeeGolf.TournamentManager` is the wallet facade:

| Method | RVA | File offset | Observed behavior |
|---|---|---|---|
| `GetCoins()` | `0x29EBB2C` | `0x29E7B2C` | Reads the `Coins_PRE0` save key through `SaveManager.GetInt` |
| `IncrementCoins(int)` | `0x29EBBB4` | `0x29E7BB4` | Reads current coins, writes current + amount |
| `DecrementCoins(int)` | `0x29EBCB8` | `0x29E7CB8` | Subtracts and clamps at 0 |
| `GetGems()` | `0x29EBDE8` | `0x29E7DE8` | Reads the `Gems` save key |
| `IncrementGems(int)` | `0x29EBE70` | `0x29E7E70` | Writes current + amount |
| `DecrementGems(int)` | `0x29EBF70` | `0x29E7F70` | Subtracts and clamps at 0 |

`Shallot.CoffeeGolf.Economy` centralizes costs:

| Method | RVA | File offset | Observed behavior |
|---|---|---|---|
| `ClassicReplayCost()` | `0x29B0DA4` | `0x29ACDA4` | Directly returns 20 |
| `RefillHeartsCost()` | `0x29B0DAC` | `0x29ACDAC` | Delegates to a remote-config value |
| `ExtraShotsCost()` | `0x29B0DFC` | `0x29ACDFC` | Delegates to a remote-config value |
| `PowerupCost()` | `0x29B0E4C` | `0x29ACE4C` | Delegates to a remote-config value |

`RemoteConfig` owns the related keys
(`Economy_Cost_RefillHearts`, `Economy_Cost_ExtraShots`, `Economy_Cost_Powerup`,
`Economy_Cost_ClassicReplay`) plus reward and gating keys.

### 4.2 Hearts

`Shallot.CoffeeGolf.HeartManager`:

- Serialized scene values in `data.unity3d` / `level1`:
  - `_heartIncrementFrequency = 1800` seconds
  - `_heartIncrementAmount = 1`
  - `_maxHearts = 5`

- `GetHearts()` at `0x29C5CB8` returns the current `_hearts` field.
- `HasMaxHearts()` at `0x29CD3B8` compares `_hearts` to `_maxHearts`.
- `DecrementHearts(int)` at `0x29C4834` is called from:
  - `GameManager.TriggerStartSagaLevel` (unconditionally, before a Saga level)
  - `GameManager.TriggerResetTournament` (when a tournament is entered)
- `GameManager.StartGame` (`0x29C4190`) and `ScorecardPanel.PlayAgain` consult
  `SaveManager.HasUnlimitedPlay`.

The observed `UnlimitedPlay` entitlement therefore does not by itself patch every heart-spending
path; the custom patch additionally makes `GetHearts` report 5, makes `HasMaxHearts` true, and
makes `DecrementHearts` return without changing the stored value.

### 4.3 Unlocks and entitlements

`SaveManager` (TypeDefIndex 7571) defines these persistent keys:

| Key | Purpose |
|---|---|
| `UnlimitedPlay` | Unlimited Play IAP entitlement |
| `RemoveForcedAds` | Remove Forced Ads IAP entitlement |
| `PurchasedBundle1` | Persistent marker for Bundle 1 |
| `HasMadeAnyPurchase` | Analytics/purchase-state marker |

Predicate methods:

| Method | RVA | File offset |
|---|---|---|
| `SaveManager.HasUnlimitedPlay()` | `0x29D9F04` | `0x29D5F04` |
| `SaveManager.RemoveForcedAds()` | `0x29DA6F8` | `0x29D66F8` |
| `SaveManager.HasPurchasedBundle1()` | `0x29DA7A8` | `0x29D67A8` |

Each predicate checks `HasKey(key)` and then `GetInt(key) == 1`.

Callers map (direct calls) for the two IAP predicates:

- `HasUnlimitedPlay`: `GameManager.StartGame`, `CalendarPanel.UpdateDisplay`,
  `ScorecardPanel.PlayAgain`, `ShopPanel.UpdateBundlesDisplay`, `ResetButton.Trigger`,
  and the legacy `SaveManager.TryMigrateRemoveForcedAds` path.
- `RemoveForcedAds`: `AdManager.ShowSagaAds`, `MatchPanel.TriggerReturnHome`,
  `ShopPanel.UpdateBundlesDisplay`.

### 4.4 Store products

The Unity IAP catalog is embedded as `TextAsset` `IAPProductCatalog` in `data.unity3d` and saved
as [iap-product-catalog.json](iap-product-catalog.json). Products:

| Product ID | Type | Meaning / observed flow |
|---|---|---|
| `unlimitedplay` | Non-consumable | Grants `UnlimitedPlay` |
| `removeforcedads` | Non-consumable | Grants `RemoveForcedAds` |
| `bundle1` | Consumable | Grants gems/powerups; sets `PurchasedBundle1` |
| `bundle2` | Consumable | Grants gems/powerups |
| `coins1`...`coins5` | Consumable | Coin packs |
| `buyin1`...`buyin4`, `buyin3.5` | Consumable | Tournament buy-ins |
| `gems1`...`gems5` | Consumable | Gem packs |

`iAPRestorer.OnPurchase(Product)` (`0x2A32B0C`) handles the two non-consumables by setting the
`UnlimitedPlay` and `RemoveForcedAds` save keys. `GameManager.OnPurchase(Product)` (`0x29C3968`)
also handles the non-consumables and the bundle products after a successful store callback.

`ShopPanel.PurchaseBundle` (`0x2A241B8`) grants the bundle contents. Both serialized `BundleData`
assets have the same values:

- 400 gems
- 1 DeadBounce powerup
- 1 PowerShot powerup
- 1 Chainsaw powerup
- 1 LilyPad powerup

The raw serialized evidence is in [serialized-values.txt](serialized-values.txt).

### 4.5 Forced ads vs rewarded ads

`AdManager` (`0x29B9FAC` onward) uses AppLovin MAX.

- `AdManager.ShowSagaAds()` at `0x29BA3B4` checks `RemoteConfig.SagaForcedAds`, the last shown
  time, the day/level thresholds, and `SaveManager.RemoveForcedAds`. If `RemoveForcedAds` is true,
  the method exits with a false result. The forced-ad call is then skipped.
- `GameManager.ShowGameEndUI` calls `ShowSagaAds`; when it is true, it may call
  `ShowInterstitialAd` (`0x29BA6C0`). Thus making `RemoveForcedAds` true also bypasses that
  forced end-of-run interstitial path.
- Rewarded ads are separate: `ShowRewardedVideoAd` (`0x29BA54C`) and the reward callback are not
  gated by `RemoveForcedAds`. The patch now redirects the three ad-button entry points
  (`AdButton.Trigger`, `TimedAdButton.Trigger`, `DailyUseAdButton.Trigger`) to their existing
  completion callbacks, so reward buttons fire immediately without an ad. The timed-button
  cooldown is forced off, the daily-use cap is raised to 9999, and `IsRewardedAdLoaded` /
  `IsInterstitialAdLoaded` report true so the buttons remain available offline.
- The direct `AdManager.ShowRewardedVideoAd` and `ShowInterstitialAd` methods are not patched
  globally. Direct callers were mapped: the three button entry points above, the forced
  `GameManager.ShowGameEndUI` path (gated by `RemoveForcedAds`), `MatchPanel.TriggerReturnHome`
  (gated by `RemoveForcedAds` and `RemoteConfig.ShowProTourAds`), and the ad manager's own
  fallback paths. `RemoteConfig.get_ShowProTourAds` is forced false by `removeProTourAds`.
- Runtime test: an Mocha Classic tournament was started despite 0/80 trophies, and its defeat
  screen did not show an interstitial ad, demonstrating the trophy-gate and forced-ad results.

### 4.6 Shop display and entitlement visibility

`ShopPanel.UpdateBundlesDisplay` at `0x2A23DB4` calls `HasPurchasedBundle1`, `HasUnlimitedPlay`,
and `RemoveForcedAds` to decide which purchase buttons to hide. Granting the two IAP predicates
therefore updates the UI as if those entitlements were owned.

### 4.7 Game modes

The app namespace includes the classic, tournament, Saga, Gator Quest, daily challenge,
leaderboard, cloud-save, localization, social, and cosmetic systems. The key classes are present
in the generated type map. The custom patch targets local entitlements, heart usage, costs,
balances, cosmetics, powerups, tournament gates, and ad-button behavior; it does not modify
leaderboard submission, cloud-save validation, or score computation.

## 5. Patch target map

All offsets below are **file offsets inside `lib/arm64-v8a/libil2cpp.so`**, derived from the
IL2CPP method RVA and verified against the ELF `PT_LOAD` mapping and the original bytes. The
machine-readable version is [coffee-golf-targets.json](coffee-golf-targets.json).

| Option | Method | File offset | Original bytes | Replacement | Effect |
|---|---|---:|---|---|---|
| `unlimitedPlay` | `SaveManager.HasUnlimitedPlay` | `0x29D5F04` | `FE 0F 1E F8 F4 4F 01 A9` | `20 00 80 52 C0 03 5F D6` | force true |
| `unlimitedPlay` | `HeartManager.GetHearts` | `0x29C1CB8` | `FE 0F 1E F8 F4 4F 01 A9` | `A0 00 80 52 C0 03 5F D6` | return 5 |
| `unlimitedPlay` | `HeartManager.HasMaxHearts` | `0x29C93B8` | `FE 0F 1E F8 F4 4F 01 A9` | `20 00 80 52 C0 03 5F D6` | force true |
| `unlimitedPlay` | `HeartManager.DecrementHearts` | `0x29C0834` | `FF C3 00 D1 FE 57 01 A9` | `C0 03 5F D6 1F 20 03 D5` | return without changing hearts |
| `removeForcedAds` | `SaveManager.RemoveForcedAds` | `0x29D66F8` | `FE 0F 1E F8 F4 4F 01 A9` | `20 00 80 52 C0 03 5F D6` | force true |
| `freeShopActions` | `Economy.ClassicReplayCost` | `0x29ACDA4` | `80 02 80 52 C0 03 5F D6` | `00 00 80 52 C0 03 5F D6` | return 0 |
| `freeShopActions` | `Economy.RefillHeartsCost` | `0x29ACDAC` | `FE 0F 1E F8 F4 4F 01 A9` | `00 00 80 52 C0 03 5F D6` | return 0 |
| `freeShopActions` | `Economy.ExtraShotsCost` | `0x29ACDFC` | `FE 0F 1E F8 F4 4F 01 A9` | `00 00 80 52 C0 03 5F D6` | return 0 |
| `freeShopActions` | `Economy.PowerupCost` | `0x29ACE4C` | `FE 0F 1E F8 F4 4F 01 A9` | `00 00 80 52 C0 03 5F D6` | return 0 |
| `infiniteCoins` | `TournamentManager.GetCoins` | `0x29E7B2C` | `FE 0F 1E F8 F4 4F 01 A9 94 B1 01 90` | `E0 47 88 52 E0 01 A0 72 C0 03 5F D6` | return 999999 |
| `infiniteGems` | `TournamentManager.GetGems` | `0x29E7DE8` | `FE 0F 1E F8 F4 4F 01 A9 94 B1 01 90` | `E0 47 88 52 E0 01 A0 72 C0 03 5F D6` | return 999999 |
| `unlockAllCosmetics` | `CosmeticsManager.OwnsCosmetic` | `0x29B90D8` | `FE 57 BE A9 F4 4F 01 A9` | `20 00 80 52 C0 03 5F D6` | force true |
| `unlockAllCosmetics` | `CosmeticsManager.GetOwnedHats` | `0x29BB4AC` | `FF 43 02 D1 FE 23 00 F9` | `00 1C 40 F9 C0 03 5F D6` | return the full hats list |
| `unlockAllCosmetics` | `CosmeticsManager.GetOwnedSkins` | `0x29BB714` | `FF 43 02 D1 FE 23 00 F9` | `00 20 40 F9 C0 03 5F D6` | return the full skins list |
| `unlockAllCosmetics` | `CosmeticsManager.GetOwnedTrails` | `0x29BB97C` | `FF 43 02 D1 FE 23 00 F9` | `00 24 40 F9 C0 03 5F D6` | return the full trails list |
| `unlockAllCosmetics` | `PlayerIconManager.GetOwnedPlayerIcons` | `0x29CB870` | `FF 83 02 D1 FE 6F 05 A9 FA 67 06 A9 F8 5F 07 A9 F6 57 08 A9 F4 4F 09 A9 75 B2 01 90` | `88 94 01 B0 08 45 46 F9 08 01 40 F9 08 5D 40 F9 08 01 40 F9 00 19 40 F9 C0 03 5F D6` | return the full player-icon list |
| `maxPowerups` | `PowerupManager.GetPowerupUnlockLevel` | `0x29CC1CC` | `08 04 00 51 1F 0D 00 71` | `00 00 80 52 C0 03 5F D6` | return 0 (unlocked) |
| `maxPowerups` | `PowerupManager.GetPowerupCount` | `0x29CC544` | `FF 43 01 D1 FE 13 00 F9` | `60 0C 80 52 C0 03 5F D6` | return 99 |
| `unlockTournaments` | `RemoteConfig.get_IgnoreTrophyGates` | `0x29CD10C` | `FE 0F 1E F8 F4 4F 01 A9` | `20 00 80 52 C0 03 5F D6` | force true |
| `instantAdRewards` | `AdButton.Trigger` | `0x29A21BC` | `FE 0F 1E F8` | `60 00 00 14` | branch to InvokeOnButtonPress |
| `instantAdRewards` | `TimedAdButton.Trigger` | `0x29A3CF8` | `FE 0F 1E F8` | `48 00 00 14` | branch to InvokeOnButtonPress |
| `instantAdRewards` | `DailyUseAdButton.Trigger` | `0x29A2F28` | `FE 0F 1E F8` | `6A 00 00 14` | branch to InvokeOnAdSuccess |
| `instantAdRewards` | `TimedAdButton.IsOnCooldown` | `0x29A3BE4` | `FE 4F BF A9 F3 03 00 AA` | `00 00 80 52 C0 03 5F D6` | return false |
| `instantAdRewards` | `DailyUseAdButton.GetMaxDailyUses` | `0x29A2BB8` | `FE 0F 1E F8 F4 4F 01 A9` | `E0 E1 84 52 C0 03 5F D6` | return 9999 |
| `instantAdRewards` | `AdManager.IsRewardedAdLoaded` | `0x29B60E0` | `FE 0F 1E F8 F4 4F 01 A9` | `20 00 80 52 C0 03 5F D6` | treat rewarded ad as loaded |
| `instantAdRewards` | `AdManager.IsInterstitialAdLoaded` | `0x29B6194` | `FE 0F 1E F8 F4 4F 01 A9` | `20 00 80 52 C0 03 5F D6` | treat interstitial ad as loaded |
| `removeProTourAds` | `RemoteConfig.get_ShowProTourAds` | `0x29CCE60` | `FE 0F 1E F8 F4 4F 01 A9` | `00 00 80 52 C0 03 5F D6` | force false |

Instruction notes:

- `20 00 80 52 C0 03 5F D6` = `mov w0, #1 ; ret`.
- `00 00 80 52 C0 03 5F D6` = `mov w0, #0 ; ret`.
- `A0 00 80 52 C0 03 5F D6` = `mov w0, #5 ; ret`.
- `60 0C 80 52 C0 03 5F D6` = `mov w0, #99 ; ret`.
- `E0 E1 84 52 C0 03 5F D6` = `mov w0, #9999 ; ret`.
- `C0 03 5F D6 1F 20 03 D5` = `ret ; nop`.
- `60 00 00 14`, `48 00 00 14`, and `6A 00 00 14` are unconditional branches from the ad
  button entry points to their existing reward/completion callbacks.
- `E0 47 88 52 E0 01 A0 72 C0 03 5F D6` = `movz w0, #0x423f ; movk w0, #0xf, lsl #16 ; ret`
  (999999).
- The `PlayerIconManager.GetOwnedPlayerIcons` stub follows the same IL2CPP singleton chain as
  the original `GetPlayerIcon`: global pointer, class/static structure, `_playerIcons` at
  `+0x30`. The initial attempt omitted one dereference and crashed when the profile UI opened; the
  28-byte replacement above is the corrected version that was re-tested on the tablet.

The patch refuses to apply if a target's original bytes do not match. This protects against a
different Coffee Golf version or an already-modified library. The final patch contains **27**
byte-validated native edits.

## 6. Remaining unpatched targets and out-of-scope behavior

| Area | Candidate | Why it is not patched |
|---|---|---|
| Bundle marker | `SaveManager.HasPurchasedBundle1` (`0x29DA7A8`) | Flipping it only hides Bundle 1 UI and does not grant the bundle contents; misleading |
| Bundle grants | `ShopPanel.PurchaseBundle` / `PurchaseBundle1/2` | These are post-purchase grant methods, not the store trigger; grant behavior needs its own product-flow patch |
| Direct ad entry points | `AdManager.ShowRewardedVideoAd` (`0x29BA54C`) and `ShowInterstitialAd` (`0x29BA6C0`) | The button entry points are redirected to their completion callbacks and the forced paths are gated; patching the global ad methods would affect every caller and needs separate callback synthesis |
| Remaining trophy config | `RemoteConfig.get_MaxTrophyLock` (`0x29D119C`) | The trophy gate is already bypassed at `get_IgnoreTrophyGates`; no need to force the lock value |
| Play Billing / IAP flow | purchase buttons, restore, server callbacks | The re-signed package does not have the original Play signing identity; purchases are not expected to work and are intentionally left unmodified |
| Cloud save and leaderboards | `SaveManager.SyncUnityCloud`, leaderboard submission, score computation | Server-side behavior is outside local static analysis; this patch does not alter score, leaderboard, or anti-cheat logic |
| Server-side account data | MochaService/account sync | The patch does not alter account registration, login, or remote state |

## 7. Constraints, risks, and unknowns

### Observed constraints

- **Split APK:** the base split alone cannot be patched; the arm64 split is required.
- **Re-signing:** Morphe output is signed with the Morphe/default key. It cannot install over the
  Play Store build without uninstalling the original. Uninstalling may remove local game data
  unless cloud save restores it.
- **Play Billing:** the patched package loses the original store signature; Google Play Billing
  purchases are not expected to work. This patch grants the two non-consumables locally and
  leaves store purchase paths present.
- **Cloud save:** the game uses Unity Cloud Save and Unity Authentication. Local save values
  may sync to/from the cloud; forced getter behavior is not the same as persisted balances.
- **Leaderboards:** scores are submitted to Unity Leaderboards. The patch does not alter score
  or leaderboard code; server-side checks were not investigated.
- **Protection:** no PairIP, no app-specific signature check found. `CHECK_LICENSE` is declared,
  and the ad SDKs include their own third-party checks, but no game-side license/signature gate
  was identified in the IL2CPP image.
- **Version fragility:** native file offsets are tied to build `2.5.3` / versionCode `76`.
  Any update requires a fresh dump and offset verification.

### Runtime-tested observations and remaining unknowns

Runtime-tested on the tablet (Android 16, HyperOS 3, patched 2.5.3 / versionCode 76):

- Wallet UI reported 999,999 coins and 999,999 gems. The shop showed all four powerups at
  "99 Owned" and 0 cost; the visible shop cosmetics showed "OWNED"; the profile player-icon
  grid opened without crashing and showed the full icon grid.
- Hearts displayed 5 and remained full after opening shop/profile/league and after a tournament
  was started and forfeited.
- A 0/80-trophy "Mocha Classic" tournament was playable and matched an opponent, confirming the
  trophy-gate bypass. Its defeat screen skipped the interstitial forced-ad path.
- The original save was restored through Xiaomi Backup after installing the re-signed APK; the
  original Saga map (level 198 and surrounding nodes), 1-day Classic streak, display name, and
  logged-in account were present.
- An initial `PlayerIconManager.GetOwnedPlayerIcons` stub crashed the Unity thread when the
  profile opened. The corrected singleton-chain stub was installed (same signing key) and the
  profile retest no longer crashed. No game data was lost.

Not fully established by the tablet test:

- Whether every game mode honors `UnlimitedPlay`; the direct heart-spending patch covers the
  known Saga/tournament callers, but a complete level-heart-spend cycle was not played.
- Whether all rewarded-ad button surfaces are reachable in normal UI and whether every direct ad
  caller is covered; the three button entry points and availability checks were patched and
  statically verified, and the forced-ad path was runtime-exercised.
- Whether cloud save accepts or overwrites the forced getter values, and whether server-side
  leaderboards/account history record any test actions.
- Whether all hats/skins/trails (not just the daily shop entries and player-icon grid) display
  and equip correctly.
- Whether the game's Play Store / authentication path imposes any additional signature or
  Integrity check not exercised in offline/local play.

## 8. Custom patch implementation

The prepared patch project is [patch/](../patch). It is based on the Morphe template and uses
the available Morphe Desktop 2.9.0 patcher. The implemented patch file is
[CoffeeGolfPatch.kt](../patch/patches/src/main/kotlin/app/nils/coffeegolf/patches/CoffeeGolfPatch.kt).

Patch options (all default to `true`):

| Option key | Effect |
|---|---|
| `unlimitedPlay` | Grants the UnlimitedPlay entitlement, keeps hearts full, and prevents hearts from being spent. |
| `removeForcedAds` | Grants the RemoveForcedAds entitlement so the forced end-of-run ad flow is skipped. |
| `freeShopActions` | Makes classic replays, heart refills, extra shots, and powerups cost 0. |
| `infiniteCoins` | Makes the coin balance always report 999999. |
| `infiniteGems` | Makes the gem balance always report 999999. |
| `unlockAllCosmetics` | Shows all hats, skins, trails, and player icons as owned. |
| `maxPowerups` | Shows 99 of every powerup and removes progression locks on powerups. |
| `unlockTournaments` | Ignores trophy gates when displaying and starting tournaments. |
| `instantAdRewards` | Skips ad playback on ad buttons while firing their reward/completion callbacks, keeps ad buttons available offline, removes the timed cooldown, and raises the daily-use cap. |
| `removeProTourAds` | Disables Pro Tour advertising surfaces in the shop and match UI. |

The patch validates all 27 original byte sequences before writing. It edits only
`lib/arm64-v8a/libil2cpp.so`; DEX, resources, and manifest are left untouched.

Build and apply:

```bash
cd coffee-golf/patch
ANDROID_HOME="$HOME/Android/Sdk" \
ANDROID_SDK_ROOT="$HOME/Android/Sdk" \
JAVA_HOME="/usr/lib/jvm/temurin-25-jdk-amd64" \
./gradlew buildAndroid
```

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p coffee-golf/dist/patches-1.1.0.mpp \
  -o coffee-golf-2.5.3-patched.apk \
  --validate \
  coffee-golf-2.5.3.apkm
```

To disable one option:

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p coffee-golf/dist/patches-1.1.0.mpp \
  -e "Coffee Golf Unlock" \
  -O infiniteCoins=false \
  -o coffee-golf-no-coins.apk \
  coffee-golf-2.5.3.apkm
```

## 9. Build and verification results

| Result | Value |
|---|---|
| Patch bundle | [patches-1.1.0.mpp](../dist/patches-1.1.0.mpp) — 39,838 bytes |
| Bundle SHA-256 | `d513741de08fc10fed502230e53cc05199c5ba26d6b4980b9452980f41f3d7b7` |
| Patched APK | not included in this repository (produced during testing) |
| Patched APK SHA-256 | `05033c191e46dfb712d66611bb9df545edf395ac683fc3785e69c6bca810f755` |
| Patched `libil2cpp.so` SHA-256 | `15c4adb6e06fbeb3dba65e42c803288179ed46482104f603eeb6ef5e4208cb7d` |
| Signature verification | `apksigner verify --verbose --print-certs` passed, APK Signature Scheme v2, signer `CN=Morphe` (RSA 4096) |
| Static disassembly | All 27 methods decode to the expected instructions |
| Device install | package base APK on the test tablet matched the final artifact digest |
| Save restore | Xiaomi Backup restore restored the pre-uninstall progress onto the patched app |
| Runtime | profile, shop, cosmetics, powerups, tournament gate, wallet, hearts, and forced-ad skip exercised |

Morphe reported successful split merge, patch completion, rebuild, and signing. The build applied
27 byte-validated native edits; the installed package's APK digest matched the final build.

Option-test evidence for 1.1.0: patching with `-O infiniteCoins=false` left `GetCoins` at its
original instructions while `GetGems` received the 999999 replacement. The test output APK is not
included in this repository.

Save-import research was performed against a private MIUI backup containing account credentials
and tokens; that backup is intentionally **not** included here. The restore method and findings
are documented in [save-preservation.md](save-preservation.md).

## 10. Remaining follow-ups

1. **Test the remaining modes:** play a full Saga/classic level to exhaustion and a full
   tournament round, and check heart counts, ad-button rewards, and all hat/skin/trail equip
   screens. The partial UI tests are listed in section 7.
2. **Watch logs during extended use:** filter `Unity`, `Morphe`, `CoffeeGolf`, and `billing`
   logs. The one crash found during testing (the first player-icon stub) is fixed and the
   correction was re-tested.
3. **Do not use the patched build for purchases or competitive leaderboard testing** without
   deciding how you want to handle the server-side consequences.
4. **If publishing a Morphe patch source:** add release metadata/workflows, decide whether to
   sign the patch bundle, and verify the official Coffee Golf distribution type so `ApkFileType`
   matches the Manager download link. This repository is a research/patch share, not a hosted
   patch source.
5. **For a future game update:** re-pull the APK, re-run the IL2CPP dump, re-check every target
   RVA/file offset, and keep a separate patch or version-gated `AppTarget` per build.

## 11. Evidence files

- [APK manifest](../evidence/AndroidManifest.xml)
- [IAP catalog](iap-product-catalog.json)
- [Serialized HeartManager and BundleData values](serialized-values.txt)
- [Generated type map](generated/coffee-golf-types.tsv)
- [Generated method map](generated/coffee-golf-methods.tsv)
- [Machine-readable patch targets](coffee-golf-targets.json)
- [Morphe research notes](morphe-research.md)
- [Morphe patch log (1.1.0)](../evidence/logs/morphe-patch-1.1.0.log)
- [Gradle build log (1.1.0)](../evidence/logs/gradle-build-1.1.0.log)
- [Patch-list generation log (1.1.0)](../evidence/logs/gradle-patchlist-1.1.0.log)
- [Runtime screenshots](../evidence/screenshots/)
- [Save-preservation research](save-preservation.md)
- [Upstream research index](../research/README.md)

The raw IL2CPP dump, patched native library, decompiled third-party app files, crash log, MIUI
backup, and all screenshots showing the player's display name or account email are deliberately
excluded from this public repository.

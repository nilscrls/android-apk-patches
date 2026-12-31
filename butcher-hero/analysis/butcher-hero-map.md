# Butcher Hero 2.2.5 — reverse-engineering and custom-patch map

Analysis date: 2026-12-31 (Europe/Paris). Target pulled from a USB-connected
Pixel 9 Pro XL running Android 17.

> **Scope:** this is a reverse-engineering map and patch-implementation
> document. The patch bundle has been built and applied to a temporary APKM;
> it has not been installed on the phone or runtime-tested. The pulled APKs are
> local research artifacts and are ignored by Git.

## 1. Executive summary

- **Package:** `com.multicastgames.butcher` — “Butcher hero: hook'n'chew RPG”.
- **Installed build:** version `2.2.5`, versionCode `62`, minSdk `24`,
  targetSdk `36`, installer `com.android.vending`.
- **Distribution:** split APK — base split plus `split_config.arm64_v8a.apk`.
  Only `arm64-v8a` native code is installed.
- **Engine:** Unity `6000.2.6f2`, IL2CPP, metadata version `31.1`.
- **Code location:** game logic is in `lib/arm64-v8a/libil2cpp.so` in the
  arm64 split. The Java/DEX layer is mostly Unity, billing, ads, and storage
  bridges; there is no app-owned Java game logic.
- **Code volume:** 139 IL2CPP assemblies and 83,664 methods overall;
  `Assembly-CSharp` has 3,430 types and 21,517 methods. App-owned assemblies
  (`Assembly-CSharp` plus all `Multicast.*`) contain 3,942 types and 23,389
  methods.
- **Currency:** two different stores exist. Premium gems live in
  `PlayerUd.Gems`, accessed by `PlayerModel.get_Gems` / `set_Gems`. Other
  currencies use `CurrencyModel` over `CurrencyUd.Balances`.
- **Built-in cheats:** the scene contains a full developer console,
  `CheatsPanel`, backed by `CheatsModel` (God Mode, One Hit, drop multiplier,
  playtest controls, item/currency granters, progression unlocks, save export,
  etc.). `CheatsPanel.Awake` disables the object and destroys itself in the
  shipped build, so the console is hidden.
- **Save integrity:** saves are MessagePack-backed user-data snapshots wrapped
  in a custom signed format. HMAC-SHA256 keys live in Android Keystore under
  alias `devour_save_signature`. The HMAC input combines a header carrying the
  owner/user id and payload length with the payload and local metadata.
- **IAP:** 17 product keys are serialized in `IAPProductsConfig`. Payments are
  routed through a provider abstraction (Google Play/Unity IAP, RuStore,
  Xsolla, Yandex Pay, web checkout, confirmation-only). Storefront product IDs
  are resolved at runtime by the payment provider.
- **Protection:** `SafeDKApplication` is the Android application class; PGL /
  ByteDance security libraries and third-party root/signature checks are
  present, but no PairIP package and no app-owned Java signature gate were
  found. A re-signed build still needs a real-device smoke test.
- **Patch implementation:** 13 byte-verified native edits are implemented as
  the `Butcher Hero Unlock` patch (8 options) in
  [`../dist/patches-1.0.0.mpp`](../dist/patches-1.0.0.mpp). They cover infinite
  soft currencies, infinite gems, God Mode, One Hit mode, drop multiplier,
  hidden cheat-console restoration, offline/backend skip, and save-signature
  bypass. The complete candidate manifest is
  [`patch-candidates.json`](patch-candidates.json).

## 2. Device pull

| Item | Value |
|---|---|
| Device | Pixel 9 Pro XL (`komodo`) |
| Android | 17, SDK 37 |
| ADB | `/home/nils/Android/Sdk/platform-tools/adb` 1.0.41 (37.0.1) |
| Package | `com.multicastgames.butcher` |
| Version | `2.2.5` (`versionCode=62`) |
| SDKs | `minSdk=24`, `targetSdk=36`, `compileSdk=36` |
| Installer | `com.android.vending` |
| First install | 2026-12-06 21:14:31 |
| Last update | 2026-12-29 04:00:12 |
| Pulled base | `base.apk`, 150,779,076 bytes |
| Pulled split | `split_config.arm64_v8a.apk`, 27,191,687 bytes |

SHA-256:

```text
fcb4da568a4225d6d83286828a48e7c5f4ca5f52e06efcbda99333e5a55c3378  base.apk
b84c3a37be98db71bbe9c794040f4b62850669761bba13e296be17c09e1441a7  split_config.arm64_v8a.apk
```

The installed package was `com.multicastgames.butcher`; the only matching
package name was resolved with `pm list packages`. The two installed APK paths
were read with `pm path`, then pulled with `adb pull`.

## 3. APK composition and identity

### Android manifest

- Application class: `com.safedk.android.SafeDKApplication`.
- Label: `Butcher hero: hook'n'chew RPG`.
- Icon: `@mipmap/app_icon` (kept as `../assets/butcher-hero-icon.png`).
- `extractNativeLibs=true`, `hardwareAccelerated=true`, OpenGL ES 3.0.
- 20 permissions, including `INTERNET`, `ACCESS_NETWORK_STATE`,
  `com.android.vending.BILLING`, `com.google.android.gms.permission.AD_ID`,
  `POST_NOTIFICATIONS`, `WAKE_LOCK`, `ACCESS_WIFI_STATE`,
  `com.android.vending.CHECK_LICENSE`, and Android ad-services permissions.
  No `READ/WRITE_EXTERNAL_STORAGE` permission is declared.
- The manifest has backup/data-extraction rules (`devour_backup_rules`,
  `devour_data_extraction_rules`) and a `web_checkout_network_security_config`.
- The main activity is `com.unity3d.player.UnityPlayerActivity`; additional
  components come from Facebook Unity, Yandex Pay, RuStore, Playgap, Unity Ads,
  AppLovin MAX, Google Play Billing, and Play Games Services.

### Split contents

| Split | Size | Relevant content |
|---|---:|---|
| `base.apk` | 150,779,076 B | 9 DEX files (63,727,328 B), Android resources, 93,412,985 B of assets, no `lib/` |
| `split_config.arm64_v8a.apk` | 27,191,687 B | 26 native libraries (76,595,888 B), including Unity/IL2CPP and SDK libraries |

Key native artifacts:

| File | Size | SHA-256 |
|---|---:|---|
| `lib/arm64-v8a/libil2cpp.so` | 40,332,408 B | `ca6cf6540a6c56fe6f83f368da4c78833807b8df594868e73f88161976544815` |
| `lib/arm64-v8a/libunity.so` | 22,137,584 B | not needed for the patch map |
| `assets/bin/Data/Managed/Metadata/global-metadata.dat` | 11,372,140 B | `c9f17ba7847c65b5b5dcf5b8590f2f2010383b85c1999a48318c59a380b72272` |
| `assets/bin/Data/data.unity3d` | 2,582,103 B | `a1967e7e4b54434af0fc221d9547328e3eeb8b1a7696117de84f4b4c26e76e9a` |

The `libil2cpp.so` ELF build ID is
`d88158564723a2ba8781c587ca99489936e83ead`.

### App-owned code inventory

| Assembly | Types | Methods |
|---|---:|---:|
| `Assembly-CSharp` | 3,430 | 21,517 |
| `Multicast.Backend` | 215 | 537 |
| `Multicast.CloudSave` | 71 | 355 |
| `Multicast.Payments` | 29 | 171 |
| `Multicast.Foundation` | 17 | 166 |
| `Multicast.Payments.RuStore` | 34 | 121 |
| `Multicast.Payments.UnityIap` | 22 | 86 |
| `Multicast.Payments.Xsolla` | 20 | 84 |
| `Multicast.Payments.YandexPay` | 20 | 79 |
| `Multicast.Core` | 19 | 76 |
| `Multicast.Payments.Eto` | 14 | 64 |
| `Multicast.GameServer` | 23 | 44 |
| `Multicast.Backend.Auth.PlayGames` | 11 | 31 |
| `Multicast.Payments.WebCheckout` | 9 | 24 |
| `Multicast.Payments.AppMetrica` | 2 | 12 |
| `Multicast.Backend.Auth.GameCenter` | 4 | 11 |
| `Multicast.RewardsInbox` | 2 | 11 |
| **App-owned total** | **3,942** | **23,389** |

The full 134-assembly inventory is in
[`generated/butcher-hero-assemblies.tsv`](generated/butcher-hero-assemblies.tsv);
all app-owned type/method rows are in
[`generated/butcher-hero-types.tsv`](generated/butcher-hero-types.tsv) and
[`generated/butcher-hero-methods.tsv`](generated/butcher-hero-methods.tsv).

Largest `Assembly-CSharp` areas by method count:

```text
Codebase.UI                 5,967
Codebase.Player             1,235
Codebase.Events               967
Codebase.Abilities            960
Codebase.Core                 911
Codebase.Amulet               829
Codebase.Analytics            563
CodeBase.Services             556
Codebase.Blacksmith           484
Codebase.Enemy                483
Codebase.BossTower            479
Codebase.Services             465
Codebase.Crystals             456
Codebase.Location             440
Codebase.Quests               391
Codebase.EventGraph           377
Codebase.Simulation           372
Codebase.Integrations         332
Codebase.AdOffers             304
Codebase.ABTests              290
```

### Asset bundles

- Addressables `2.7.6`, local catalog at `assets/aa/catalog.bin`.
- 27 bundles under `assets/aa/Android`, totaling 67,643,403 bytes.
- Largest bundles: `main_scenes` 30.9 MB, `ui_assets` 10.8 MB,
  `shared_assets` 10.8 MB.
- The `boot_scenes` bundle contains the serialized `IAPProducts Config`
  (`Codebase.In_apps.IAPProductsConfig`), object path ID 18.
- Game music is bundled as individual Ogg/Opus bundles.

## 4. Engine and code architecture

### Unity / IL2CPP

- Unity `6000.2.6f2`.
- IL2CPP metadata version `31.1`.
- `libil2cpp.so` is an AArch64 ELF shared object with `.text` at virtual
  `0xE91E60`, file offset `0xE8DE60` (a `0x4000` delta).
- Cpp2IL `2022.1.0-pre-release.21` resolved 83,664 method definitions.
- Method addresses in the generated map are ELF virtual addresses. The exact
  file offset must be derived through `PT_LOAD`; do not assume a fixed delta
  for other builds.

### Java/DEX layer

The app’s Java layer is a bridge/SDK layer, not the game runtime. App-specific
classes found in DEX include:

- `com.multicastgames.devour.DevourStorage` — internal files directory and
  Android Keystore HMAC bridge.
- `com.multicastgames.payments.xsolla.*` — Xsolla checkout WebView bridge.
- `com.multicastgames.payments.yandexpay.*` — Yandex Pay return activity.
- `com.multicastgames.payments.unityiap.*` — Play Billing country helper.
- `com.multicastgames.backend.AdvertisingIdHelper` and
  `TrustedTimeHelper`.

`DevourStorage` is important for save debugging:

```java
private static final String SIGNATURE_KEY_ALIAS = "devour_save_signature";
// KeyStore provider: AndroidKeyStore
// KeyGenerator algorithm: HmacSHA256
```

It exposes `getInternalFilesDirectory()`, `hasSignatureKey()`, and
`sign(byte[])` to Unity.

### Runtime programming model

- ECS framework: `Scellecs.Morpeh` (`SystemBase`, stashes, systems, events).
- Reactive state: `UniMob` (`Model`, `ComputedAtom`, `Lifetime`).
- Serialization: `MessagePack` with generated resolvers/formatters.
- DI attributes: custom `[Inject]`, `[StaticReset]`.
- Game code is split into:
  - `Codebase.*` — gameplay, UI, economy, progression, events, saving.
  - `CodeBase.*` — services, framework glue, cheat tooling.
  - `Multicast.*` — backend, cloud save, payments, foundation.
- `PlayerModel` is the central player state facade; `GameUserData` is the
  serialized save root with 39 sub-objects.

## 5. Gameplay subsystem map

### 5.1 Player and currency state

`PlayerModel` (`Codebase.Player.Models.PlayerModel`) exposes the player view,
loadout, stats, and computed properties. `PlayerUd` contains the persisted
fields:

| Field | Use |
|---|---|
| `CurrentLocationNumber`, `UnlockedLocationNumber` | current/unlocked island progression |
| `BossProgressLocationNumber` | boss progression |
| `PortalGemsCollected` | portal gem progress |
| `Gems` | **premium gem balance** |
| `DeathsCount` | death counter |
| `Items`, `ItemSlots`, `Stats`, `Loadout`, `FilterLoadouts` | inventory and loadout |
| tutorial/seen flags | tutorial and onboarding state |
| `ItemsReworkMigrated` | save migration marker |

The two currency surfaces are distinct and both matter:

1. **Premium gems** — `PlayerModel.get_Gems` at RVA `0x12F66FC`
   (file `0x12F26FC`) and `set_Gems` at `0x12F685C` (file `0x12F285C`).
   `ShopLotModel` and the gem HUD read these directly.
2. **General currencies** — `CurrencyModel` at RVAs in the `0x146Exxxx` range:
   `Get`, `Set`, `Add`, `TrySpend`, `HasEnough`. Its balance dictionary is
   `CurrencyUd.Balances`. Keys include `gems`, `boss_tower.tickets`,
   `crystal.magic_dust`, `crystal.geodes`, `crystal.enchantment_stones`,
   `blacksmith.coins`, `soul.*`, quest currencies, and event currencies.

`CurrencyKeys` constants observed:

```text
gems
boss_tower.tickets
crystal.magic_dust
crystal.geodes
crystal.enchantment_stones
blacksmith.coins
soul.
empty_amulet
quest.dynamite / quest.helmet / quest.pickaxe / quest.mine_cart / quest.gas_mask
```

The UI currency view special-cases `"gems"` and reads `PlayerModel.Gems`;
other keys go through `CurrencyModel`.

### 5.2 Shop and upgrades

- `Codebase.Shop.ShopLotModel` — gem/currency/stat/chest/soul shop lots.
  - `get_CanPurchase` RVA `0x125EE68` (file `0x125AE68`).
  - `get_GemCost` RVA `0x125EFCC` (file `0x125AFCC`).
  - `Purchase` RVA `0x125FC9C` (file `0x125BC9C`).
  - Uses `PlayerModel.get_Gems`/`set_Gems` for gem lots.
- `Codebase.Meta.Upgrades.UpgradeModel` — meta upgrades.
  - `CanAfford` RVA `0x1364E48` (file `0x1360E48`).
  - `TryUpgrade` RVA `0x1365050` (file `0x1361050`), with a `forFree`
    parameter.
  - Costs use `CurrencyModel`.
- `BossTowerModel` — boss tower floors, tickets, raid rewards.
  - `get_Tickets` RVA `0x14DD9E0`, `get_MaxTickets` RVA `0x14DDB44`.
  - `TrySpendTickets` RVA `0x14DEBC0`, `HasEnoughTickets` RVA `0x14DEC1C`.
  - `RestoreTicketsToMax` RVA `0x14DEC78`.
- Amulet, blacksmith, and crystal systems have their own models and spend
  through `CurrencyModel`.

With `CurrencyModel.Get`/`HasEnough`/`TrySpend` and the gem getter patched,
the soft-currency shop, upgrades, amulet, blacksmith, crystal, boss-tower
ticket, and quest-currency flows should all see effectively unlimited funds.

### 5.3 Combat and units

- `Codebase.Unit.Systems.UnitDamageSystem` handles damage, crits, lifesteal,
  reflection, death, and the inlined cheat flags.
- God Mode and One Hit Mode are `CheatsModel` booleans read inline at
  specific damage-system sites rather than through a virtual property call:
  - God Mode: `ApplyDamageToPlayer` RVA `0x1428350`, file `0x1424350`;
    `ApplyEnemyReflection` RVA `0x142A424`, file `0x1426424`.
  - One Hit: `ResolveDamageToEnemy` RVA `0x142AE08`, file `0x1426E08`;
    `TrackOutgoingHit` RVA `0x142BFE8`, file `0x1427FE8`.
- `CheatsModel` field layout (`CheatsModel` has base fields before these):

| Offset | Field | Default |
|---:|---|---|
| `0x38` | `DropMultiplier` | `1` set in constructor |
| `0x3C` | `GodMode` | false |
| `0x40` | `MythicAccessoryProcs` | enum |
| `0x44` | `StopBossTowerTimer` | false |
| `0x45` | `OneHitMode` | false |
| `0x46` | `OneDamageMode` | false |
| `0x47` | `SkipLocalPurchaseDelivery` | false |
| `0x48` | `HideShaderWarmupOverlay` | false |
| `0x49` | `SkipAnimations` | false |
| `0x54` | `PlaytestTimeScale` | `1.0` set in constructor |
| `0x60` | `Arena` | `CheatArenaRecorder` |

`CheatsModel..ctor` is at RVA `0x128A564` (file `0x1286564`). It writes the
default `DropMultiplier=1` at RVA `0x128A5A4` with
`mov w8,#1 ; str w8,[x20,#0x38]`.

### 5.4 Progression, items, and content

- `Codebase.Player` contains item, slot, stat, loadout, accessory, and
  evolution models.
- `PlayerModel` has dozens of computed getters for combat stats and temporary
  modifiers.
- `Codebase.Amulet`, `Codebase.Blacksmith`, `Codebase.Crystals`,
  `Codebase.BossTower`, `Codebase.Events`, `Codebase.Quests`, `Codebase.Mines`,
  `Codebase.LevelPass`, `Codebase.VIP`, and `Codebase.Achievements` are the
  main metagame subsystems.
- The hidden cheat panel wires actions to many of these models. In particular:
  `GiveAllItems`, `GiveAllMythics`, `GiveAllEquipment`, `GiveSouls`,
  `UpgradeAllItems`, `UpgradeAllAccessories`, `EvolveAllItems`,
  `UnlockAllGates`, `UnlockPortal`, `UnlockAllBosses`,
  `IncreaseAllBossFloors`, `UnlockAllCrystalSlots`, `MaxAllAmuletUpgrades`,
  `MaxAllEventGraphUpgrades`, `DiscoverAllAchievements`,
  `FullClearCurrentIsland`, `SkipCurrentQuestToLastStep`.

## 6. Save, cloud save, and integrity

### Save files

`GameDataService` (`Codebase.Core.UserData.GameDataService`) is the save
facade. Important constants and files:

```text
SAVE_FILE_NAME      = game_data.bin
TEMP_FILE_NAME      = game_data_temp.bin
PRE_CLOUD_FILE_NAME = game_data_pre_cloud.bin
LEGACY_BACKUP_FILE  = game_data_backup.bin
USERS_FOLDER        = users
OFFLINE_FOLDER      = _offline
PARTIAL_FILE_SUFFIX = .moving
AUTO_SAVE_INTERVAL_SECONDS = 5
```

`SavePlatform.GetRootDirectory()` obtains the app’s internal files directory
from `com.multicastgames.devour.DevourStorage.getInternalFilesDirectory()`
(Android `Context.getFilesDir()`).
`GameSaveFiles.For(userId)` builds a per-user save directory below that root;
the code also has shared and `_offline` directories. The exact on-device
directory names are visible in `GameSaveFiles`, but the base is the app’s
private internal files directory.

The save payload is MessagePack. The generated MessagePack formatters under
`Codebase/Core/UserData/Generated` and the imported `MessagePack` assembly
confirm the codec. `GameUserData` contains 39 sub-objects; the notable ones
are `Player`, `User`, `Vip`, `Shop`, `BossTower`, `Amulet`, `EventGraph`,
`Crystals`, `Currency`, `MetaStats`, `Quests`, `Blacksmith`, `Mines`,
`Achievements`, `AdOffers`, and `Freecash`.

### Signed save container

`SignedSaveFile` is a wrapper around:

```text
payload     (MessagePack user data)
local       (per-device local metadata)
signature   (HMAC-SHA256)
footer      (10 bytes; footer version 1; footer magic 1179866692 = 0x46535644)
```

`SaveSignatures` computes the HMAC with a device key over the header, payload,
and local metadata. `EncodeHeader` includes the owner/user id and payload
length. `SaveIntegrity` has these values:

```text
Valid = 0
PlatformUnsupported = 1
Rejected = 2
KeyMissing = 3
SignatureMissing = 4
SignatureMismatch = 5
KeyUnavailable = 6
```

`SaveSignatures.Verify` is at RVA `0x14B63A4` (file `0x14B23A4`). Its
return value is the integrity enum. `GameDataService.CheckLoadedSaveIntegrity`
is at RVA `0x14AE76C` (file `0x14AA76C`); it calls `Verify` and can raise
`OnSaveTampered`.

`GameSaveFiles` also remembers trusted shared-save hashes in the preference
key `shared_saves_trusted_v1`, and contains logic for adopting offline files
and moving shared files. Those checks are separate from the per-user HMAC.

### Important save-preservation implication

The HMAC key is an Android Keystore key with alias
`devour_save_signature`. It is not exportable. A patched APK must be signed
with a different certificate, so Android will treat it as a different
application and will not update the Play-installed package in place. A normal
uninstall/reinstall also removes the old app data and keystore alias.

That means:

- A fresh patched install can create new saves with a new keystore key.
- Existing local saves may not load on a patched install unless they can be
  copied into the new data directory and the signature either validates with
  the old key (not portable) or the verification path is bypassed.
- Cloud saves may provide a migration route, but cloud sync and the shared-save
  trust logic must be considered.
- The built-in cheat panel has `ExportSaveFile` and `UploadCloudSaves` actions,
  but the console itself is disabled in the shipped build.

This is a major caveat for any custom patch that expects to retain the
current account progress.

## 7. IAP, products, and entitlements

### Product catalog

`IAPProductsConfig` is serialized in the `boot_scenes` bundle as asset
`IAPProducts Config` (object path ID 18), script
`Codebase.In_apps.IAPProductsConfig`. It contains 17 `ProductConfig` entries:

| ProductKey | ID | `inAppValue` |
|---|---:|---:|
| `Gems1` | 1 | 20 |
| `Gems2` | 2 | 50 |
| `Gems3` | 3 | 100 |
| `Gems4` | 4 | 200 |
| `Gems5` | 5 | 500 |
| `Gems6` | 6 | 1000 |
| `EventBoost1` | 10 | 30 |
| `EventBoost2` | 11 | 250 |
| `NoAds` | 20 | 290 |
| `IslandPass1` | 30 | 120 |
| `IslandPass2` | 31 | 200 |
| `IslandPass3` | 32 | 300 |
| `IslandPass4` | 33 | 450 |
| `IslandPass5` | 34 | 600 |
| `SoulPass` | 40 | 180 |
| `CrystalPass` | 41 | 180 |
| `ChaoticSoulOffer` | 42 | 300 |

The `inAppValue`’s exact gameplay meaning is not established by the inspected
code; it is the raw serialized field in `ProductConfig`. The full JSON is at
[`iap-product-catalog.json`](iap-product-catalog.json).

Storefront product IDs are not in this config. `IAPManager.GetStoreId`
(`Codebase.In_apps.IAPManager`, RVA `0x13C33F0`, file `0x13BF3F0`) converts the
product key and delegates to `IPaymentsService.GetStoreSpecificProductId`.
`IAPManager.GetProductConfig` is at RVA `0x13C3370`, file `0x13BF370`;
`IsAvailableToPurchase` is at RVA `0x13C3618`, file `0x13BF618`.

### Payment providers

The app has a provider abstraction under `Multicast.Payments` and concrete
implementations for:

- Google Play Billing / Unity IAP (`UnityIapPaymentsProvider`)
- RuStore
- Xsolla
- Yandex Pay
- web checkout
- Eto
- confirmation-only mode

The manifest also declares Play Billing and the relevant payment SDK
activities. `com.google.android.play.billingclient.version` is `8.3.0`.

### Purchase flow

`PurchaseProcessingService` is the app-level purchase coordinator:

- `StartPurchase(ProductKey)` — RVA `0x1260C74`, file `0x125CC74`.
- `StartPurchaseInternalAsync(ProductKey)` — RVA `0x1270480`,
  file `0x126C480`.
- `BuildPurchaseRewards(ProductKey)` — RVA `0x12705DC`,
  file `0x126C5DC`.
- `DeliverOrderAsync(PurchaseArgs)` — RVA `0x1270A80`, file `0x126CA80`.

The flow creates a payment through the provider, handles pending/restore
paths, then builds and grants rewards. Product-specific behavior is supplied
by handlers:

```text
EventBoosterProductHandler
GemsProductHandler
LevelPassProductHandler
NoAdsProductHandler
OfferProductHandler
```

For custom-patch work, the important distinction is:

- Soft-currency purchases inside the game are easiest to patch at the currency
  layer.
- Store purchases are tied to payment-provider orders, `ProductKey` values,
  and server/entitlement state. There is no simple static store ID table to
  edit.
- The cheat panel contains a `SkipLocalPurchaseDelivery` toggle and recovery
  mail/purchase helpers, but those are debug paths and must be verified.

### Entitlement state

One-time purchase flags are `UdValue<bool>` fields in `UserDataUd`:

| Field | Offset | Getter in `UserModel` | RVA / file |
|---|---:|---|---|
| `NoAdsPurchased` | `0x1B8` | `get_NoAdsPurchased` | `0x1527B10` / `0x1523B10` |
| `SoulPassPurchased` | `0x1C0` | `get_SoulPassPurchased` | `0x1527B58` / `0x1523B58` |
| `CrystalPassPurchased` | `0x1C8` | `get_CrystalPassPurchased` | `0x1527BA0` / `0x1523BA0` |
| `ChaoticSoulOfferPurchased` | `0x1E8` | `get_ChaoticSoulOfferPurchased` | `0x1527CC0` / `0x1523CC0` |

The getters return pointers to `UdValue<bool>`, not raw booleans. Entitlement
checks read the `.Value` of that object. Reward handlers include
`GrantRewardCommandRunner.HandleNoAdsReward`, `HandleSoulPassReward`, and
`HandleCrystalPassReward`. Directly forcing a getter to a boolean would be
type-wrong; a patch must either redirect to a true `UdValue<bool>` instance,
force the relevant checks/consumers, or deliver the corresponding reward.

## 8. Ads and reward flows

- `Codebase.Integrations.Ads.AdsInitialize` is the central ad controller.
  It tracks completion, cooldown, rewarded offers, and reward weights.
- `ShowRewardedAd(string)` — RVA `0x13BD8C0`, file `0x13B98C0`.
- `OnRewardedAdReceivedRewardEvent` — RVA `0x13BACF4`, file `0x13B6CF4`.
- `GrantAdReward()` — RVA `0x13BB134`, file `0x13B7134`.
- `GrantAdReward(string,double,double)` — RVA `0x13BB578`,
  file `0x13B7578`.
- `AdView` is the HUD ad control. `AdView.GrantRewardWithoutAd` is at RVA
  `0x13BE720`, file `0x13BC720`, and is used for the no-ads reward path.
- `AdOffers` adds offer modeling, probability/diagnostics, cooldowns, and
  offer history.
- The app integrates Playgap, Unity Ads, AppLovin MAX, Tapjoy, and other ad
  SDKs; the game’s rewarded-ad controller uses Playgap directly.
- `NoAdsPurchased` is read in `AdView`, `AdsInitialize`, `AdOfferSnapshotBuilder`,
  `NoAdsBannerView`, and `GrantRewardCommandRunner`. Those are the places to
  inspect before attempting a “remove ads” patch.
- `AdsInitialize.get_IsRewardedAdReady` — RVA `0x13B9548`,
  file `0x13B5548`.

## 9. Built-in developer cheat console

The scene contains a complete developer UI under the HUD:

```text
UiCanvas/HudContainer/HudButtons/Cheats
  CheatsPanel component
  Icon
  TabRoot       (inactive)
  CheatRoot     (inactive)
  Button        (panelButton)
  Text (TMP)
  Framerate
```

- The `Cheats` GameObject itself is active; `CheatsPanel` is enabled.
- `CheatsPanel.Awake` at RVA `0x130B104` (file `0x1307104`) normally calls
  `GameObject.SetActive(false)` on its own object and `Object.Destroy(this)`.
  That is why the console is not reachable in the shipped build.
- `CheatsPanel.Setup` at RVA `0x130B17C` (file `0x130717C`) registers the
  button listener and tail-calls `RegisterCheats` at RVA `0x130B230`
  (file `0x1307230`).
- The serialized tab names are: `Debug`, `Player`, `Items`, `Quests`, `Events`,
  `Amulet`, `Blacksmith`, `Crystals`, `Boss Tower`, and `Playtest Mode`.
- The cheat model exposes the flags listed in §5.3 and many progression,
  currency, item, event, save, and debug actions. The cheat panel is therefore
  the most complete single target for future custom-patch work.

A candidate patch replaces `CheatsPanel.Awake` with a branch to `Setup`
(`1E 00 00 14` at file offset `0x1307104`). This is **experimental**: the
static scene data shows `TabRoot` and `CheatRoot` inactive, and
`CheatsPanel.SwitchPanel` toggles only `tabsRoot`. The full UI may additionally
need scene activation or a small re-routing patch. Runtime/UI verification is
required before treating this as a usable feature.

This console is valuable for exploration: it can grant currencies/items,
unlock gates/bosses, modify progression, and export/upload saves without
shipping multiple independent native edits. A production patch should use a
narrow, tested set of options rather than exposing every debug action.

## 10. Protection and anti-tamper observations

- Application class is `com.safedk.android.SafeDKApplication`.
- Present native libraries include `libpglarmor.so`, `libsigner.so`,
  `libnms.so`, `libbuffer_pgl.so`, and `libfile_lock_pgl.so` (PGL/ByteDance
  security components), plus adjust, AppLovin, AppMetrica, Playgap, Tapjoy,
  and other SDK libraries.
- No PairIP library or package was found. No app-owned Java signature gate was
  found in the DEX classes.
- Java strings include Google LVL/license-verification classes and generic
  signature/root checks from third-party SDKs (notably Adjust/preinstall and
  Play Services). Their presence does not establish that the game blocks
  re-signed builds.
- The game-level integrity mechanism that definitely matters is the signed
  save format described in §6.
- The device’s `SaveSignatures` key is an Android Keystore key and is not
  portable. `SaveSignatures.Verify` can be bypassed in a candidate patch, but
  this does not by itself move an old save into a new install’s private files
  directory.

## 11. Native patch implementation

All entries below are implemented in the `Butcher Hero Unlock` patch and are in
`lib/arm64-v8a/libil2cpp.so`. `file_offset` is derived from the ELF `PT_LOAD`
mapping. The JSON contains the complete original and replacement byte strings
and group metadata: [`patch-candidates.json`](patch-candidates.json).

| Group | Method | RVA | File offset | Effect |
|---|---|---:|---:|---|
| Infinite soft currency | `CurrencyModel.Get` | `0x146EC04` | `0x146AC04` | return `999999.0` |
| Infinite soft currency | `CurrencyModel.HasEnough` | `0x146EDD4` | `0x146ADD4` | return `true` |
| Infinite soft currency | `CurrencyModel.TrySpend` | `0x146ED24` | `0x146AD24` | return `true` without charge |
| Infinite gems | `PlayerModel.get_Gems` | `0x12F66FC` | `0x12F26FC` | return `999999.0` |
| Infinite gems | `PlayerModel.set_Gems` | `0x12F685C` | `0x12F285C` | no-op setter |
| God Mode | `UnitDamageSystem.ApplyDamageToPlayer` | `0x1428350` | `0x1424350` | force inlined God Mode read |
| God Mode | `UnitDamageSystem.ApplyEnemyReflection` | `0x142A424` | `0x1426424` | force inlined God Mode read |
| One Hit | `UnitDamageSystem.ResolveDamageToEnemy` | `0x142AE08` | `0x1426E08` | force inlined One Hit read |
| One Hit | `UnitDamageSystem.TrackOutgoingHit` | `0x142BFE8` | `0x1427FE8` | force inlined One Hit read |
| Drop multiplier | `CheatsModel..ctor` | `0x128A5A4` | `0x12865A4` | initial `DropMultiplier=10` |
| Cheat console | `CheatsPanel.Awake` | `0x130B104` | `0x1307104` | branch to `Setup` |
| Offline/debug | `MainSceneInitializer.get_SkipBackendConnection` | `0x1495A60` | `0x1491A60` | return `true` |
| Save editing | `SaveSignatures.Verify` | `0x14B63A4` | `0x14B23A4` | return `SaveIntegrity.Valid` |

Representative replacement encodings (little-endian file bytes):

```text
return double 999999.0
00 00 80 D2 C0 8F D0 F2 C0 25 E8 F2 00 00 67 9E C0 03 5F D6

return bool true
20 00 80 52 C0 03 5F D6

no-op setter
C0 03 5F D6 1F 20 03 D5

return SaveIntegrity.Valid
00 00 80 52 C0 03 5F D6

CheatsPanel.Awake -> Setup (from RVA 0x130B104 to 0x130B17C)
1E 00 00 14

force inlined GodMode read true
28 00 80 52

force inlined OneHitMode read true
28 00 80 52 or 29 00 80 52 (see JSON for the exact register)
```

Before applying any candidate, verify the original bytes at the file offset.
The build is version-specific; all offsets are for `2.2.5` (`versionCode 62`)
and the exact `libil2cpp.so` SHA-256 above.

### Patch bundle and verification

The patch source is in [`../patch/`](../patch/) and the built bundle is
[`../dist/patches-1.0.0.mpp`](../dist/patches-1.0.0.mpp)
(37,687 bytes; SHA-256
`93f05971f6f3875614626708499d58359a2cb3e73135d51e133c1fe03bc2e656`). It is
built with Morphe Gradle plugin 2.3.1 and patcher 2.9.2.

Verification performed during implementation:

- Built `patches-1.0.0.mpp` with all eight options defaulting to true.
- Applied it with the Morphe Desktop 2.9.0 CLI to a two-split APKM assembled
  from the pulled base and arm64 splits.
- Extracted the patched `libil2cpp.so` and confirmed all 13 expected byte
  changes were present, no unexpected bytes changed, and the library size was
  unchanged (40,332,408 bytes). Patched library SHA-256:
  `e794ed56b464e73d06390ac44c6d628507c57f389677eb4985f7cd368602ea38`.
- Built a second APK with `enableDebugConsole`, `skipBackendConnection`, and
  `bypassSaveSignature` disabled; confirmed those three sites retained their
  original bytes while the other ten were patched.
- Confirmed the output APK passes `apksigner verify` (APK Signature Scheme v2,
  test Morphe signer).

The output APK has **not** been installed or runtime-tested. In particular,
the cheat-console UI activation and all backend/save behavior remain
unverified at runtime.

### Deliveries that are not implemented here

- Full store-purchase bypass / fake receipt delivery.
- A robust entitlement bypass for `NoAds`, `SoulPass`, `CrystalPass`, or the
  chaotic soul offer.
- An all-items/all-mythics grant on startup. The best current route is the
  hidden developer console; the direct cheat model methods are mapped but no
  startup call site has been injected.
- Scene/UI activation for the hidden console.

## 12. Constraints, risks, and unknowns

- **No runtime verification.** All byte offsets were checked against the
  shipped ELF, but the patched APK has not been installed or exercised.
- **Version pinning.** Unity/IL2CPP updates will move RVAs. The supported
  build is only `2.2.5` / `62` / arm64-v8a.
- **Re-signing and saves.** A patched build cannot update the Play-installed
  app in place. The Android Keystore save key is install-bound. Preserve or
  migrate saves before uninstalling; do not assume the old HMAC key can be
  reused.
- **Cloud/backend interaction.** The game has backend login, cloud save,
  purchase providers, and analytics. A patched local balance may be overwritten
  by cloud sync or reflected in cloud-save/validation paths. The
  `SkipBackendConnection` candidate is experimental and may break profile or
  cloud features.
- **Cheat console is disabled at startup.** The scene assets and script are
  present, but `Awake` destroys the component. The `Awake -> Setup` branch is a
  research candidate, not a completed feature.
- **One Hit Mode semantics.** The code path is present and wired into damage
  resolution, but its exact effect on every enemy/boss type has not been
  runtime-tested.
- **Award amounts.** Returning `999999.0` may be below very late-game costs in
  some systems. The constant can be raised to `1e9` or another double.
- **SDK protection.** SafeDK/PGL/Adjust/Google libraries and the Google LVL
  class exist in the APK. A smoke test is required to confirm that a re-signed
  build launches and reaches the hub normally.
- **No root assumption.** The device was used over standard ADB; no root-only
  extraction or app-data access was attempted.

## 13. Recommended next steps

1. Choose a save strategy before touching the phone install. A root-aware
   app-data backup plus `bypassSaveSignature` is the cleanest local route; a
   stock device otherwise needs cloud/account recovery or a fresh start.
2. Install the patched APK on a disposable device/emulator and confirm it
   launches with the re-signed manifest and reaches the hub.
3. Test the gameplay options: gem/shop spend, a soft-currency purchase,
   incoming damage, One Hit, and drop multiplier.
4. Test `enableDebugConsole`. If the HUD button appears but the console has no
   content, inspect `CheatRoot`/`TabRoot` activation or add the small scene/UI
   fix that is still missing.
5. Test save creation, reload, and (if available) cloud save with the
   experimental options both on and off.
6. If all of that holds, decide whether to merge the Butcher patch into the
   root Coffee Golf bundle and publish a combined repository release.

## 14. Evidence and reproducibility

- Pulled APKs and hashes are recorded in §2 and
  [`../evidence/README.md`](../evidence/README.md).
- The base APK archive graph was inspected with REA
  (`inspect_artifact` parent `ev_b094fe2fe19303e0bd186d7349bfc51eb8a10e3b03fbfe2d86cbd0ef521258e8`,
  summary `ev_e282deb7328263cf5ded5ec249df8c205aa3a7778d2777835834715386ecf3ca`).
- The arm64 split archive graph was inspected with REA
  (`inspect_artifact` parent `ev_c04368973f88a07a496adafc295cea79c88fa5915d9f4ecf3430c9f6a9600958`,
  summary `ev_4555f41e35f12bfb2442364415702cbab04edc03f62e5664e159c59dc977c0d1`).
- REA extraction receipts:
  - base: `ev_d13d5c4eca52ebf15729674e327d8be4e5bea6aeb31c7bb760c222a32156b4aa`
  - arm64 split: `ev_71529201309bd78efb59324607068202969d9cb9bacdd0383b407be8346a58a5`
- The decoded manifest is [`../evidence/AndroidManifest.xml`](../evidence/AndroidManifest.xml),
  generated from `base.apk` with Apktool `3.0.3`.
- IL2CPP metadata and code maps were generated with Cpp2IL
  `2022.1.0-pre-release.21+58fc404ac503f4e512055cafc48c03088fc6e224`;
  the portable binary’s SHA-256 is
  `526998e593c52c029c5a6215c5c6c9f9d963706bfc409fc9ff80a95c4c500349`.
- Cpp2IL’s ISIL dump supplied method RVAs. Its printed disassembly blocks did
  not reflect the ELF `PT_LOAD` mapping for this target, so every patch byte was
  re-derived from the shipped ELF at the mapped file offset and disassembled
  with Capstone.
- Generated maps:
  - [`generated/butcher-hero-types.tsv`](generated/butcher-hero-types.tsv)
  - [`generated/butcher-hero-methods.tsv`](generated/butcher-hero-methods.tsv)
  - [`generated/butcher-hero-assemblies.tsv`](generated/butcher-hero-assemblies.tsv)
- Patch build/apply evidence:
  - [`../dist/patches-1.0.0.mpp`](../dist/patches-1.0.0.mpp)
  - [`../dist/patches-list.json`](../dist/patches-list.json)
  - [`../evidence/patch-result-1.0.0.json`](../evidence/patch-result-1.0.0.json)
  - [`../evidence/patch-result-options-1.0.0.json`](../evidence/patch-result-options-1.0.0.json)
  - [`../evidence/patch-verification-1.0.0.txt`](../evidence/patch-verification-1.0.0.txt)
  - [`../evidence/logs/`](../evidence/logs/)
- Raw APKs, Cpp2IL output, dummy DLLs, and test-patched APKs are not included
  in the tracked repository.

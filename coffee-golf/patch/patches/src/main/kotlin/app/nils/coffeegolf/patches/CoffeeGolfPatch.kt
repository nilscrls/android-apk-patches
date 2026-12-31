/*
 * Custom Coffee Golf patch for Morphe.
 *
 * The game is Unity IL2CPP (metadata v39). Its economy and entitlement logic is
 * compiled into lib/arm64-v8a/libil2cpp.so, so this patch edits the native
 * methods at their exact file offsets for the supported build.
 */

package app.nils.coffeegolf.patches

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import java.io.RandomAccessFile

private const val LIBRARY_PATH = "lib/arm64-v8a/libil2cpp.so"

private const val COFFEE_GOLF = "Coffee Golf"
private const val PACKAGE_NAME = "com.shallotgames.coffeegolf"
private const val VERSION_NAME = "2.5.3"
private const val VERSION_CODE_ARM64 = 76

private class NativeEdit(
    val description: String,
    val offset: Long,
    val original: ByteArray,
    val replacement: ByteArray,
)

private fun hexBytes(hex: String): ByteArray =
    hex.trim().split(Regex("\\s+")).map { it.toInt(16).toByte() }.toByteArray()

// ARM64: mov w0, #0 ; ret
private fun returnZero() = hexBytes("00 00 80 52 C0 03 5F D6")

// ARM64: mov w0, #1 ; ret
private fun returnTrue() = hexBytes("20 00 80 52 C0 03 5F D6")

// ARM64: mov w0, #5 ; ret
private fun returnFive() = hexBytes("A0 00 80 52 C0 03 5F D6")

// ARM64: ret ; nop
private fun returnVoid() = hexBytes("C0 03 5F D6 1F 20 03 D5")

// ARM64: movz w0, #0x423f ; movk w0, #0xf, lsl #16 ; ret  (999999)
private fun returnCurrency() = hexBytes("E0 47 88 52 E0 01 A0 72 C0 03 5F D6")

// ARM64: mov w0, #99 ; ret
private fun returnNinetyNine() = hexBytes("60 0C 80 52 C0 03 5F D6")

// ARM64: mov w0, #9999 ; ret
private fun returnNineNineNineNine() = hexBytes("E0 E1 84 52 C0 03 5F D6")

// ARM64: ldr x0, [x0, #0x38] ; ret  (CosmeticsManager._hatDatas)
private fun returnAllHats() = hexBytes("00 1C 40 F9 C0 03 5F D6")

// ARM64: ldr x0, [x0, #0x40] ; ret  (CosmeticsManager._skinDatas)
private fun returnAllSkins() = hexBytes("00 20 40 F9 C0 03 5F D6")

// ARM64: ldr x0, [x0, #0x48] ; ret  (CosmeticsManager._trailDatas)
private fun returnAllTrails() = hexBytes("00 24 40 F9 C0 03 5F D6")

// ARM64: return PlayerIconManager.instance._playerIcons.
private fun returnAllPlayerIcons() =
    hexBytes("88 94 01 B0 08 45 46 F9 08 01 40 F9 08 5D 40 F9 08 01 40 F9 00 19 40 F9 C0 03 5F D6")

private val PROLOGUE = "FE 0F 1E F8 F4 4F 01 A9"
private val CURRENCY_PROLOGUE = "FE 0F 1E F8 F4 4F 01 A9 94 B1 01 90"

@Suppress("unused")
val coffeeGolfPatch = patch(
    name = "Coffee Golf Unlock",
    description = "Grants Unlimited Play, removes forced/Pro Tour ads, skips ad playback for instant rewards, unlocks cosmetics/tournaments/powerups, makes shop actions free, and gives effectively infinite coins and gems.",
    default = true,
) {
    compatibleWith(
        Compatibility(
            name = COFFEE_GOLF,
            packageName = PACKAGE_NAME,
            apkFileType = ApkFileType.APKM,
            appIconColor = 0x6F4E37,
            targets = listOf(
                AppTarget(
                    version = VERSION_NAME,
                    versionCodes = mapOf(SupportedAbi.ARM64_V8A to VERSION_CODE_ARM64),
                    minSdk = 32,
                ),
            ),
        ),
    )

    val unlimitedPlay by booleanOption(
        key = "unlimitedPlay",
        default = true,
        title = "Unlimited play",
        description = "Grants the UnlimitedPlay entitlement, keeps hearts full, and prevents hearts from being spent.",
    )

    val removeForcedAds by booleanOption(
        key = "removeForcedAds",
        default = true,
        title = "Remove forced ads",
        description = "Grants the RemoveForcedAds entitlement so the forced end-of-run ad flow is skipped.",
    )

    val freeShopActions by booleanOption(
        key = "freeShopActions",
        default = true,
        title = "Free replays and powerups",
        description = "Makes classic replays, heart refills, extra shots, and powerups cost 0.",
    )

    val infiniteCoins by booleanOption(
        key = "infiniteCoins",
        default = true,
        title = "Infinite coins",
        description = "Makes the coin balance always report 999999.",
    )

    val infiniteGems by booleanOption(
        key = "infiniteGems",
        default = true,
        title = "Infinite gems",
        description = "Makes the gem balance always report 999999.",
    )

    val unlockAllCosmetics by booleanOption(
        key = "unlockAllCosmetics",
        default = true,
        title = "Unlock all cosmetics",
        description = "Shows all hats, skins, trails, and player icons as owned.",
    )

    val maxPowerups by booleanOption(
        key = "maxPowerups",
        default = true,
        title = "Max powerups",
        description = "Shows 99 of every powerup and removes progression locks on powerups.",
    )

    val unlockTournaments by booleanOption(
        key = "unlockTournaments",
        default = true,
        title = "Unlock all tournaments",
        description = "Ignores trophy gates when displaying and starting tournaments.",
    )

    val instantAdRewards by booleanOption(
        key = "instantAdRewards",
        default = true,
        title = "Instant ad rewards",
        description = "Skips ad playback on ad buttons while firing their reward/completion callbacks, keeps ad buttons available offline, removes the timed cooldown, and raises the daily-use cap.",
    )

    val removeProTourAds by booleanOption(
        key = "removeProTourAds",
        default = true,
        title = "Remove Pro Tour ads",
        description = "Disables Pro Tour advertising surfaces in the shop and match UI.",
    )

    execute {
        val edits = buildList {
            if (unlimitedPlay == true) {
                add(
                    NativeEdit(
                        description = "SaveManager.HasUnlimitedPlay",
                        offset = 0x29D5F04,
                        original = hexBytes(PROLOGUE),
                        replacement = returnTrue(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "HeartManager.GetHearts",
                        offset = 0x29C1CB8,
                        original = hexBytes(PROLOGUE),
                        replacement = returnFive(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "HeartManager.HasMaxHearts",
                        offset = 0x29C93B8,
                        original = hexBytes(PROLOGUE),
                        replacement = returnTrue(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "HeartManager.DecrementHearts",
                        offset = 0x29C0834,
                        original = hexBytes("FF C3 00 D1 FE 57 01 A9"),
                        replacement = returnVoid(),
                    ),
                )
            }

            if (removeForcedAds == true) {
                add(
                    NativeEdit(
                        description = "SaveManager.RemoveForcedAds",
                        offset = 0x29D66F8,
                        original = hexBytes(PROLOGUE),
                        replacement = returnTrue(),
                    ),
                )
            }

            if (freeShopActions == true) {
                add(
                    NativeEdit(
                        description = "Economy.ClassicReplayCost",
                        offset = 0x29ACDA4,
                        original = hexBytes("80 02 80 52 C0 03 5F D6"),
                        replacement = returnZero(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "Economy.RefillHeartsCost",
                        offset = 0x29ACDAC,
                        original = hexBytes(PROLOGUE),
                        replacement = returnZero(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "Economy.ExtraShotsCost",
                        offset = 0x29ACDFC,
                        original = hexBytes(PROLOGUE),
                        replacement = returnZero(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "Economy.PowerupCost",
                        offset = 0x29ACE4C,
                        original = hexBytes(PROLOGUE),
                        replacement = returnZero(),
                    ),
                )
            }

            if (infiniteCoins == true) {
                add(
                    NativeEdit(
                        description = "TournamentManager.GetCoins",
                        offset = 0x29E7B2C,
                        original = hexBytes(CURRENCY_PROLOGUE),
                        replacement = returnCurrency(),
                    ),
                )
            }

            if (infiniteGems == true) {
                add(
                    NativeEdit(
                        description = "TournamentManager.GetGems",
                        offset = 0x29E7DE8,
                        original = hexBytes(CURRENCY_PROLOGUE),
                        replacement = returnCurrency(),
                    ),
                )
            }

            if (unlockAllCosmetics == true) {
                add(
                    NativeEdit(
                        description = "CosmeticsManager.OwnsCosmetic",
                        offset = 0x29B90D8,
                        original = hexBytes("FE 57 BE A9 F4 4F 01 A9"),
                        replacement = returnTrue(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "CosmeticsManager.GetOwnedHats",
                        offset = 0x29BB4AC,
                        original = hexBytes("FF 43 02 D1 FE 23 00 F9"),
                        replacement = returnAllHats(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "CosmeticsManager.GetOwnedSkins",
                        offset = 0x29BB714,
                        original = hexBytes("FF 43 02 D1 FE 23 00 F9"),
                        replacement = returnAllSkins(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "CosmeticsManager.GetOwnedTrails",
                        offset = 0x29BB97C,
                        original = hexBytes("FF 43 02 D1 FE 23 00 F9"),
                        replacement = returnAllTrails(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "PlayerIconManager.GetOwnedPlayerIcons",
                        offset = 0x29CB870,
                        original = hexBytes(
                            "FF 83 02 D1 FE 6F 05 A9 FA 67 06 A9 F8 5F 07 A9 F6 57 08 A9 F4 4F 09 A9 75 B2 01 90",
                        ),
                        replacement = returnAllPlayerIcons(),
                    ),
                )
            }

            if (maxPowerups == true) {
                add(
                    NativeEdit(
                        description = "PowerupManager.GetPowerupUnlockLevel",
                        offset = 0x29CC1CC,
                        original = hexBytes("08 04 00 51 1F 0D 00 71"),
                        replacement = returnZero(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "PowerupManager.GetPowerupCount",
                        offset = 0x29CC544,
                        original = hexBytes("FF 43 01 D1 FE 13 00 F9"),
                        replacement = returnNinetyNine(),
                    ),
                )
            }

            if (unlockTournaments == true) {
                add(
                    NativeEdit(
                        description = "RemoteConfig.get_IgnoreTrophyGates",
                        offset = 0x29CD10C,
                        original = hexBytes(PROLOGUE),
                        replacement = returnTrue(),
                    ),
                )
            }

            if (instantAdRewards == true) {
                add(
                    NativeEdit(
                        description = "AdButton.Trigger",
                        offset = 0x29A21BC,
                        original = hexBytes("FE 0F 1E F8"),
                        replacement = hexBytes("60 00 00 14"),
                    ),
                )
                add(
                    NativeEdit(
                        description = "TimedAdButton.Trigger",
                        offset = 0x29A3CF8,
                        original = hexBytes("FE 0F 1E F8"),
                        replacement = hexBytes("48 00 00 14"),
                    ),
                )
                add(
                    NativeEdit(
                        description = "DailyUseAdButton.Trigger",
                        offset = 0x29A2F28,
                        original = hexBytes("FE 0F 1E F8"),
                        replacement = hexBytes("6A 00 00 14"),
                    ),
                )
                add(
                    NativeEdit(
                        description = "TimedAdButton.IsOnCooldown",
                        offset = 0x29A3BE4,
                        original = hexBytes("FE 4F BF A9 F3 03 00 AA"),
                        replacement = returnZero(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "DailyUseAdButton.GetMaxDailyUses",
                        offset = 0x29A2BB8,
                        original = hexBytes(PROLOGUE),
                        replacement = returnNineNineNineNine(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "AdManager.IsRewardedAdLoaded",
                        offset = 0x29B60E0,
                        original = hexBytes(PROLOGUE),
                        replacement = returnTrue(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "AdManager.IsInterstitialAdLoaded",
                        offset = 0x29B6194,
                        original = hexBytes(PROLOGUE),
                        replacement = returnTrue(),
                    ),
                )
            }

            if (removeProTourAds == true) {
                add(
                    NativeEdit(
                        description = "RemoteConfig.get_ShowProTourAds",
                        offset = 0x29CCE60,
                        original = hexBytes(PROLOGUE),
                        replacement = returnZero(),
                    ),
                )
            }
        }

        if (edits.isEmpty()) return@execute

        val library = resourceFile(LIBRARY_PATH, copy = true)
        if (!library.isFile || library.length() == 0L) {
            throw PatchException(
                "This patch needs the arm64-v8a split containing $LIBRARY_PATH. " +
                    "Use an arm64 split archive or a merged arm64 APK.",
            )
        }

        RandomAccessFile(library, "rw").use { file ->
            // Verify every target before changing anything.
            edits.forEach { edit ->
                val actual = ByteArray(edit.original.size)
                file.seek(edit.offset)
                file.readFully(actual)
                if (!actual.contentEquals(edit.original)) {
                    throw PatchException(
                        "Unsupported Coffee Golf build: ${edit.description} at 0x${edit.offset.toString(16)} " +
                            "did not match the expected bytes. Supported build: $VERSION_NAME " +
                            "(versionCode $VERSION_CODE_ARM64, arm64-v8a).",
                    )
                }
            }

            edits.forEach { edit ->
                file.seek(edit.offset)
                file.write(edit.replacement)
            }
        }
    }
}

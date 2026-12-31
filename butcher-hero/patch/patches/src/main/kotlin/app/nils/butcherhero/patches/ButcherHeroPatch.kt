/*
 * Custom Butcher Hero patch for Morphe.
 *
 * The game is Unity IL2CPP (metadata v31.1). Gameplay, economy, saving, and
 * debug features are compiled into lib/arm64-v8a/libil2cpp.so, so this patch
 * edits native methods at exact file offsets for the supported build.
 */

package app.nils.butcherhero.patches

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

private const val BUTCHER_HERO = "Butcher Hero"
private const val PACKAGE_NAME = "com.multicastgames.butcher"
private const val VERSION_NAME = "2.2.5"
private const val VERSION_CODE_ARM64 = 62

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

// ARM64: ret ; nop
private fun returnVoid() = hexBytes("C0 03 5F D6 1F 20 03 D5")

// ARM64: return double 999999.0 in d0.
private fun returnLargeDouble() =
    hexBytes("00 00 80 D2 C0 8F D0 F2 C0 25 E8 F2 00 00 67 9E C0 03 5F D6")

// ARM64: force the inlined CheatsModel.GodMode/OneHitMode read to true.
private fun forceW8True() = hexBytes("28 00 80 52")
private fun forceW9True() = hexBytes("29 00 80 52")

// ARM64: mov w8, #10 (initial DropMultiplier).
private fun moveW8Ten() = hexBytes("48 01 80 52")

// ARM64: b 0x130B17C (CheatsPanel.Awake -> CheatsPanel.Setup).
private fun jumpCheatPanelSetup() = hexBytes("1E 00 00 14")

@Suppress("unused")
val butcherHeroPatch = patch(
    name = "Butcher Hero Unlock",
    description = "Gives effectively infinite currencies and gems, enables God Mode and One Hit, raises the drop multiplier, restores the hidden developer cheat console, skips backend login, and accepts edited local saves.",
    default = true,
) {
    compatibleWith(
        Compatibility(
            name = BUTCHER_HERO,
            packageName = PACKAGE_NAME,
            apkFileType = ApkFileType.APKM,
            appIconColor = 0xF2C200,
            targets = listOf(
                AppTarget(
                    version = VERSION_NAME,
                    versionCodes = mapOf(SupportedAbi.ARM64_V8A to VERSION_CODE_ARM64),
                    minSdk = 24,
                ),
            ),
        ),
    )

    val infiniteCurrencies by booleanOption(
        key = "infiniteCurrencies",
        default = true,
        title = "Infinite currencies",
        description = "Reports 999999 and approves spends for crystal dust, geodes, enchantment stones, boss-tower tickets, blacksmith coins, souls, quest currencies, and event currencies.",
    )

    val infiniteGems by booleanOption(
        key = "infiniteGems",
        default = true,
        title = "Infinite gems",
        description = "Makes the player gem balance report 999999 and freezes the persisted gem setter.",
    )

    val godMode by booleanOption(
        key = "godMode",
        default = true,
        title = "God Mode",
        description = "Forces the inlined GodMode checks so incoming damage and enemy reflection are ignored.",
    )

    val oneHitMode by booleanOption(
        key = "oneHitMode",
        default = true,
        title = "One Hit mode",
        description = "Forces the inlined OneHitMode checks used by enemy damage resolution and outgoing-hit tracking.",
    )

    val dropMultiplier by booleanOption(
        key = "dropMultiplier",
        default = true,
        title = "Drop multiplier x10",
        description = "Sets the built-in CheatsModel drop multiplier to 10 instead of 1.",
    )

    val enableDebugConsole by booleanOption(
        key = "enableDebugConsole",
        default = true,
        title = "Enable hidden developer console",
        description = "Bypasses the CheatsPanel.Awake self-destruct and jumps to Setup to register the hidden developer console. Experimental: the shipped scene may still need UI-root activation.",
    )

    val skipBackendConnection by booleanOption(
        key = "skipBackendConnection",
        default = true,
        title = "Skip backend connection",
        description = "Forces MainSceneInitializer.SkipBackendConnection true. Experimental: skips backend/cloud login paths and may break profile or cloud features.",
    )

    val bypassSaveSignature by booleanOption(
        key = "bypassSaveSignature",
        default = true,
        title = "Accept edited local saves",
        description = "Forces SaveSignatures.Verify to return SaveIntegrity.Valid. This is an offline/save-editing aid; cloud-save and shared-save trust checks remain separate.",
    )

    execute {
        val edits = buildList {
            if (infiniteCurrencies == true) {
                add(
                    NativeEdit(
                        description = "CurrencyModel.Get",
                        offset = 0x146AC04,
                        original = hexBytes("FF C3 00 D1 FE 57 01 A9 F4 4F 02 A9 B5 90 00 D0 F3 03 01 AA"),
                        replacement = returnLargeDouble(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "CurrencyModel.HasEnough",
                        offset = 0x146ADD4,
                        original = hexBytes("08 20 60 1E 49 01 00 54"),
                        replacement = returnTrue(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "CurrencyModel.TrySpend",
                        offset = 0x146AD24,
                        original = hexBytes("E8 0F 1D FC FE 57 01 A9"),
                        replacement = returnTrue(),
                    ),
                )
            }

            if (infiniteGems == true) {
                add(
                    NativeEdit(
                        description = "PlayerModel.get_Gems",
                        offset = 0x12F26FC,
                        original = hexBytes("FF C3 00 D1 FE 57 01 A9 F4 4F 02 A9 74 9C 00 B0 F3 03 00 AA"),
                        replacement = returnLargeDouble(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "PlayerModel.set_Gems",
                        offset = 0x12F285C,
                        original = hexBytes("FF C3 00 D1 E8 0B 00 FD"),
                        replacement = returnVoid(),
                    ),
                )
            }

            if (godMode == true) {
                add(
                    NativeEdit(
                        description = "UnitDamageSystem.ApplyDamageToPlayer GodMode read",
                        offset = 0x1424350,
                        original = hexBytes("08 F1 40 39"),
                        replacement = forceW8True(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "UnitDamageSystem.ApplyEnemyReflection GodMode read",
                        offset = 0x1426424,
                        original = hexBytes("08 F1 40 39"),
                        replacement = forceW8True(),
                    ),
                )
            }

            if (oneHitMode == true) {
                add(
                    NativeEdit(
                        description = "UnitDamageSystem.ResolveDamageToEnemy OneHitMode read",
                        offset = 0x1426E08,
                        original = hexBytes("09 15 41 39"),
                        replacement = forceW9True(),
                    ),
                )
                add(
                    NativeEdit(
                        description = "UnitDamageSystem.TrackOutgoingHit OneHitMode read",
                        offset = 0x1427FE8,
                        original = hexBytes("08 15 41 39"),
                        replacement = forceW8True(),
                    ),
                )
            }

            if (dropMultiplier == true) {
                add(
                    NativeEdit(
                        description = "CheatsModel..ctor DropMultiplier initialization",
                        offset = 0x12865A4,
                        original = hexBytes("28 00 80 52"),
                        replacement = moveW8Ten(),
                    ),
                )
            }

            if (enableDebugConsole == true) {
                add(
                    NativeEdit(
                        description = "CheatsPanel.Awake -> Setup",
                        offset = 0x1307104,
                        original = hexBytes("FE 0F 1E F8"),
                        replacement = jumpCheatPanelSetup(),
                    ),
                )
            }

            if (skipBackendConnection == true) {
                add(
                    NativeEdit(
                        description = "MainSceneInitializer.get_SkipBackendConnection",
                        offset = 0x1491A60,
                        original = hexBytes("E0 03 1F 2A C0 03 5F D6"),
                        replacement = returnTrue(),
                    ),
                )
            }

            if (bypassSaveSignature == true) {
                add(
                    NativeEdit(
                        description = "SaveSignatures.Verify",
                        offset = 0x14B23A4,
                        original = hexBytes("FF 03 01 D1 FE 0B 00 F9"),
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
                        "Unsupported Butcher Hero build: ${edit.description} at 0x${edit.offset.toString(16)} " +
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

package com.tdvorak.nothingmodes.nothing

/**
 * Single source of truth for Nothing-family model identification and Glyph hardware.
 *
 * Retail and carrier SKU codes are matched in declaration order, most specific first
 * (P-suffixed variants before their base prefix). Keep this catalog declarative: add a
 * new row instead of growing `when` blocks in the detector, profiler, UI or SDK providers.
 */
data class NothingDeviceSpec(
    val modelId: String,
    val displayName: String,
    val glyphHardware: GlyphHardware,
    val glyphTouch: Boolean,
    val stripeSdkDeviceId: String? = null,
    val matrixSdkDeviceId: String? = null,
    internal val skuPrefix: String,
    internal val excludeContains: String? = null,
) {
    internal fun matches(model: String): Boolean =
        model.startsWith(skuPrefix) && (excludeContains == null || !model.contains(excludeContains))
}

object NothingDeviceCatalog {
    val devices: List<NothingDeviceSpec> =
        listOf(
            // P-suffixed variants must be checked before their base SKU prefix.
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_4A_PRO,
                displayName = "Phone (4a) Pro",
                glyphHardware = GlyphHardware.MATRIX_13,
                glyphTouch = false,
                matrixSdkDeviceId = "DEVICE_25111p",
                skuPrefix = "A063P",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_4B,
                displayName = "Phone (4b)",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = "DEVICE_25111",
                skuPrefix = "A172P",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_2A_PLUS,
                displayName = "Phone (2a) Plus",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = NothingDeviceIds.PHONE_2A_PLUS,
                skuPrefix = "A142P",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_3A,
                displayName = "Phone (3a) Pro",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = NothingDeviceIds.PHONE_3A,
                skuPrefix = "A059P",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_1,
                displayName = "Phone (1)",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = NothingDeviceIds.PHONE_1,
                skuPrefix = "A063",
                excludeContains = "P",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_2,
                displayName = "Phone (2)",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = NothingDeviceIds.PHONE_2,
                skuPrefix = "A065",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_2A,
                displayName = "Phone (2a)",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = NothingDeviceIds.PHONE_2A,
                skuPrefix = "A142",
                excludeContains = "P",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_3A,
                displayName = "Phone (3a)",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = NothingDeviceIds.PHONE_3A,
                skuPrefix = "A059",
                excludeContains = "P",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_3,
                displayName = "Phone (3)",
                glyphHardware = GlyphHardware.MATRIX_25,
                glyphTouch = true,
                matrixSdkDeviceId = "DEVICE_23112",
                skuPrefix = "A024",
            ),
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_4A,
                displayName = "Phone (4a)",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = "DEVICE_25111",
                skuPrefix = "A172",
                excludeContains = "P",
            ),
            // Retail/global Phone (4a) SKU; same light-stripe hardware as A172 (#78).
            NothingDeviceSpec(
                modelId = NothingDeviceIds.PHONE_4A,
                displayName = "Phone (4a)",
                glyphHardware = GlyphHardware.LIGHT_STRIPE,
                glyphTouch = false,
                stripeSdkDeviceId = "DEVICE_25111",
                skuPrefix = "A069",
            ),
        )

    /** Distinct stripe-capable models for UI pickers, keyed by canonical model id. */
    val stripeModels: List<NothingDeviceSpec> by lazy {
        devices.filter { it.glyphHardware.isLightStripe }.distinctBy { it.modelId }
    }

    fun detect(model: String?): NothingDeviceSpec? =
        model?.trim()?.takeIf { it.isNotEmpty() }?.let { sku -> devices.firstOrNull { it.matches(sku) } }

    fun byModelId(modelId: String?): NothingDeviceSpec? =
        modelId?.let { id -> devices.firstOrNull { it.modelId == id } }

    fun matrixSdkDeviceId(hardware: GlyphHardware): String? =
        devices.firstOrNull { it.glyphHardware == hardware && it.matrixSdkDeviceId != null }?.matrixSdkDeviceId
}

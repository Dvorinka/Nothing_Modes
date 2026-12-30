package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationSchema
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.CreatorProfile
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.minimumSchemaVersion
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-protected backup envelope using PBKDF2WithHmacSHA256 + AES-256-GCM.
 * Wire format: `NMENC1:<saltB64>:<ivB64>:<cipherB64>`.
 */
object EncryptedBackupCodec {
    const val PREFIX = "NMENC1:"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    fun isEncrypted(payload: String): Boolean = payload.trimStart().startsWith(PREFIX)

    fun encrypt(
        plaintext: String,
        passphrase: String,
    ): String {
        require(passphrase.isNotEmpty()) { "Passphrase must not be empty" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(rng::nextBytes)
        val iv = ByteArray(IV_BYTES).also(rng::nextBytes)
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val enc = Base64.getEncoder()
        return "$PREFIX${enc.encodeToString(salt)}:${enc.encodeToString(iv)}:${enc.encodeToString(ciphertext)}"
    }

    fun decrypt(
        payload: String,
        passphrase: String,
    ): String {
        val trimmed = payload.trim()
        require(trimmed.startsWith(PREFIX)) { "Not an encrypted Nothing Modes backup" }
        require(passphrase.isNotEmpty()) { "Passphrase must not be empty" }
        val parts = trimmed.removePrefix(PREFIX).split(':')
        require(parts.size == 3) { "Malformed encrypted backup envelope" }
        val dec = Base64.getDecoder()
        val salt = dec.decode(parts[0])
        val iv = dec.decode(parts[1])
        val ciphertext = dec.decode(parts[2])
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun deriveKey(
        passphrase: String,
        salt: ByteArray,
    ): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}

/**
 * Versioned container for exported automations.
 *
 * New fields carry defaults and unknown keys are ignored on decode, so bundles
 * move freely between app versions in both directions.
 */
@Serializable
data class ExportBundle(
    val schemaVersion: Int,
    val exportedAt: Long,
    val automations: List<Automation>,
    /** Version name of the exporting app, e.g. "1.4.0". Empty for older exports. */
    val appVersion: String = "",
    /** Union of capability IDs every automation in this bundle needs. */
    val requiredCapabilities: List<String> = emptyList(),
    /** Optional attribution metadata for published/shared routines. */
    val creatorProfile: CreatorProfile = CreatorProfile(),
    /** Automation id to private fields scrubbed for sharing. Empty in backups. */
    val setupRequirements: Map<String, List<String>> = emptyMap(),
    /** User variables included in full local backups; scrubbed from shared templates. */
    val variables: Map<String, String> = emptyMap(),
)

/** Result of an import operation. */
data class ImportResult(
    val imported: Int,
    val skipped: Int,
    val errors: List<String>,
)

/**
 * Non-destructive look at a bundle before import: parsed automations plus the
 * capability IDs the device must satisfy. Pair with CapabilityResolver for
 * device-specific warnings.
 */
data class ImportPreview(
    val automations: List<Automation>,
    val schemaVersion: Int,
    val appVersion: String,
    val requiredCapabilities: Set<String>,
    val errors: List<String>,
    val creatorProfile: CreatorProfile = CreatorProfile(),
    /** Automation id to private fields the user must fill in after import. */
    val setupRequirements: Map<String, List<String>> = emptyMap(),
    /** User variables carried by a local backup bundle. */
    val variables: Map<String, String> = emptyMap(),
) {
    val isSupported: Boolean get() = errors.isEmpty()

    /** True when any automation in this bundle needs manual setup to work. */
    val requiresSetup: Boolean get() = setupRequirements.values.any { it.isNotEmpty() }
}

/** Result of an export operation. */
data class ExportResult(
    val json: String,
    val count: Int,
)

/** Import/export service for automation backups. Pure Kotlin, testable. */
class ImportExportService(
    private val store: AutomationStore,
    private val appVersion: String = "",
    private val variableStore: VariableStore = NoopVariableStore,
    // now stays last: existing call sites pass it as a trailing lambda
    private val now: () -> Long = System::currentTimeMillis,
) {
    /**
     * Export automations as a shareable template — private fields are
     * scrubbed (Bluetooth MAC/name, Wi-Fi SSID, phone numbers, locations,
     * message content, ...) and replaced by setup requirements.
     *
     * For a full-fidelity local backup use [exportBackup] instead.
     */
    suspend fun export(creator: CreatorProfile = CreatorProfile()): ExportResult {
        val automations = store.all()
        return ExportResult(json = encodeShared(automations, creator), count = automations.size)
    }

    /** Export specific automations by ID — private fields scrubbed. */
    suspend fun export(
        ids: List<AutomationId>,
        creator: CreatorProfile = CreatorProfile(),
    ): ExportResult {
        val automations = ids.mapNotNull { store.get(it) }
        return ExportResult(json = encodeShared(automations, creator), count = automations.size)
    }

    /**
     * One canonical bundle shape for every share/publish path (mode detail,
     * saved templates, library submission): schema version, app version,
     * scrubbed automations, setup requirements, required capabilities, empty
     * variables and sanitized creator attribution. The single community
     * license is pinned by [CreatorProfile.sanitized].
     */
    fun sharedBundle(
        automations: List<Automation>,
        creator: CreatorProfile = CreatorProfile(),
    ): ExportBundle {
        val scrubbed = automations.map(PrivacyScrubber::scrub)
        val out =
            scrubbed.map { (automation, _) ->
                automation.copy(schemaVersion = maxOf(automation.schemaVersion, automation.minimumSchemaVersion))
            }
        return ExportBundle(
            schemaVersion = out.maxOfOrNull { it.schemaVersion } ?: AutomationSchema.supportedVersions.min(),
            exportedAt = now(),
            automations = out,
            appVersion = appVersion,
            requiredCapabilities = capabilitiesOf(out).toList(),
            creatorProfile = creator.sanitized(),
            setupRequirements =
                scrubbed
                    .filter { it.second.isNotEmpty() }
                    .associate { it.first.id.value to it.second },
            variables = emptyMap(),
        )
    }

    fun encodeShared(
        automations: List<Automation>,
        creator: CreatorProfile = CreatorProfile(),
    ): String = EngineJson.json.encodeToString(sharedBundle(automations, creator))

    /** Names of private fields that sharing a list of automations will blank. */
    fun scrubbedFields(automations: List<Automation>): List<String> =
        automations
            .flatMap { PrivacyScrubber.scrub(it).second }
            .distinct()

    /** Full-fidelity export for local backup — nothing is scrubbed. */
    suspend fun exportBackup(creator: CreatorProfile = CreatorProfile()): ExportResult {
        val automations = store.all()
        return ExportResult(json = encode(automations, creator, sanitize = false), count = automations.size)
    }

    /** Full-fidelity export of specific automations for local backup. */
    suspend fun exportBackup(
        ids: List<AutomationId>,
        creator: CreatorProfile = CreatorProfile(),
    ): ExportResult {
        val automations = ids.mapNotNull { store.get(it) }
        return ExportResult(json = encode(automations, creator, sanitize = false), count = automations.size)
    }

    private fun encode(
        automations: List<Automation>,
        creator: CreatorProfile,
        sanitize: Boolean,
    ): String {
        if (sanitize) return encodeShared(automations, creator)
        val out =
            automations.map { automation ->
                automation.copy(schemaVersion = maxOf(automation.schemaVersion, automation.minimumSchemaVersion))
            }
        val bundle =
            ExportBundle(
                schemaVersion = out.maxOfOrNull { it.schemaVersion } ?: AutomationSchema.supportedVersions.min(),
                exportedAt = now(),
                automations = out,
                appVersion = appVersion,
                requiredCapabilities = capabilitiesOf(out).toList(),
                creatorProfile = creator.sanitized(),
                setupRequirements = emptyMap(),
                variables = variableStore.exportable(),
            )
        return EngineJson.json.encodeToString(bundle)
    }

    /**
     * Parse and validate a bundle without persisting anything. Returns the
     * automations, the union of required capabilities, and blocking errors.
     * @param expectedContentHash optional SHA-256 of canonical JSON for integrity checks.
     */
    fun preview(
        json: String,
        expectedContentHash: String? = null,
    ): ImportPreview {
        val bundle =
            try {
                EngineJson.json.decodeFromString(ExportBundle.serializer(), json)
            } catch (e: Exception) {
                return ImportPreview(
                    automations = emptyList(),
                    schemaVersion = 0,
                    appVersion = "",
                    requiredCapabilities = emptySet(),
                    errors = listOf("Failed to parse JSON: ${e.message}"),
                )
            } catch (e: StackOverflowError) {
                return ImportPreview(
                    automations = emptyList(),
                    schemaVersion = 0,
                    appVersion = "",
                    requiredCapabilities = emptySet(),
                    errors = listOf("JSON nesting too deep (possible malformed input)"),
                )
            }

        if (!AutomationSchema.isSupportedVersion(bundle.schemaVersion)) {
            return ImportPreview(
                automations = emptyList(),
                schemaVersion = bundle.schemaVersion,
                appVersion = bundle.appVersion,
                requiredCapabilities = emptySet(),
                errors = listOf("Unsupported schema version: ${bundle.schemaVersion}. Supported: ${AutomationSchema.supportedVersions}"),
                creatorProfile = bundle.creatorProfile,
            )
        }

        // Blank hashes (seed fallback, legacy rows) mean "no hash available",
        // not an expected value — verifying them guarantees a false mismatch.
        if (!expectedContentHash.isNullOrBlank()) {
            val actual =
                com.tdvorak.nothingmodes.engine
                    .jsonSha256(json)
            if (!actual.equals(expectedContentHash, ignoreCase = true)) {
                return ImportPreview(
                    automations = emptyList(),
                    schemaVersion = bundle.schemaVersion,
                    appVersion = bundle.appVersion,
                    requiredCapabilities = emptySet(),
                    errors = listOf("Content hash mismatch — the file may have been modified in transit."),
                    creatorProfile = bundle.creatorProfile,
                )
            }
        }

        return ImportPreview(
            automations = bundle.automations,
            schemaVersion = bundle.schemaVersion,
            appVersion = bundle.appVersion,
            // Trust derive() over the declared field: the exporter may be older.
            requiredCapabilities = capabilitiesOf(bundle.automations),
            errors = emptyList(),
            creatorProfile = bundle.creatorProfile,
            setupRequirements = bundle.setupRequirements,
            variables = bundle.variables,
        )
    }

    private fun capabilitiesOf(automations: List<Automation>): Set<String> =
        automations
            .flatMap {
                CapabilityRequirements.derive(
                    it.trigger,
                    it.actions,
                    it.conditions,
                    it.endActions,
                    it.endTrigger,
                    it.additionalTriggers,
                )
            }.toSet()

    /** Import automations from a JSON string. Validates schema version and deduplicates by ID. */
    suspend fun import(
        json: String,
        overwrite: Boolean = false,
        expectedContentHash: String? = null,
    ): ImportResult {
        val preview = preview(json, expectedContentHash)
        if (!preview.isSupported) {
            return ImportResult(imported = 0, skipped = 0, errors = preview.errors)
        }

        val errors = mutableListOf<String>()
        var imported = 0
        var skipped = 0

        for (automation in preview.automations) {
            try {
                val existing = store.get(automation.id)
                if (existing != null && !overwrite) {
                    skipped++
                    errors.add("Skipped '${automation.name}' (ID ${automation.id.value} already exists)")
                    continue
                }

                val needsSetup = preview.setupRequirements[automation.id.value].orEmpty().isNotEmpty()
                val toSave =
                    automation.copy(
                        createdBy = CreatedBy.IMPORT,
                        enabled = false,
                        status =
                            if (needsSetup) {
                                AutomationStatus.NEEDS_REVIEW
                            } else {
                                automation.status
                            },
                    )
                store.save(toSave)
                imported++
            } catch (e: Exception) {
                errors.add("Failed to import '${automation.name}' (${automation.id.value}): ${e.message}")
            }
        }

        preview.variables.forEach { (key, value) ->
            if (overwrite || variableStore.get(key) == null) {
                variableStore.set(key, value)
            }
        }

        return ImportResult(imported = imported, skipped = skipped, errors = errors)
    }
}

package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.tdvorak.nothingmodes.engine.runtime.VariableStore
import com.tdvorak.nothingmodes.engine.runtime.normalizeVariableName
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Thread-safe [VariableStore] backed by private SharedPreferences. Variables
 * marked secret are encrypted at rest with an Android Keystore AES-GCM key;
 * plaintext never touches the preferences file.
 */
interface VariableSecretCipher {
    fun encrypt(plain: String): String?

    fun decrypt(stored: String): String?
}

class SharedPrefsVariableStore(
    context: Context,
    prefsName: String = PREFS_NAME,
    private val cipher: VariableSecretCipher = KeystoreVariableSecretCipher(),
) : VariableStore {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val metaPrefs: SharedPreferences =
        appContext.getSharedPreferences("${prefsName}_meta", Context.MODE_PRIVATE)
    private val lock = Any()

    override fun get(name: String): String? {
        val key = normalizeVariableName(name) ?: return null
        return synchronized(lock) {
            val stored = prefs.getString(key, null) ?: return null
            if (key in readSecretNames()) cipher.decrypt(stored) else stored
        }
    }

    override fun set(
        name: String,
        value: String,
    ) {
        val key = normalizeVariableName(name) ?: return
        synchronized(lock) {
            if (key in readSecretNames()) {
                writeSecret(key, value)
            } else {
                prefs.edit().putString(key, value).apply()
            }
        }
    }

    override fun setSecret(
        name: String,
        value: String,
    ) {
        val key = normalizeVariableName(name) ?: return
        synchronized(lock) {
            writeSecret(key, value)
        }
    }

    override fun remove(name: String) {
        val key = normalizeVariableName(name) ?: return
        synchronized(lock) {
            prefs.edit().remove(key).apply()
            val secrets = readSecretNames()
            if (key in secrets) {
                metaPrefs.edit().putStringSet(SECRET_NAMES_KEY, secrets - key).apply()
            }
        }
    }

    override fun all(): Map<String, String> =
        synchronized(lock) {
            val secrets = readSecretNames()
            prefs.all.entries
                .mapNotNull { (k, v) ->
                    val stored = v as? String ?: return@mapNotNull null
                    val value = if (k in secrets) cipher.decrypt(stored) else stored
                    value?.let { k to it }
                }.toMap()
        }

    override fun clear() {
        synchronized(lock) {
            prefs.edit().clear().apply()
            metaPrefs.edit().clear().apply()
        }
    }

    override fun secretNames(): Set<String> = synchronized(lock) { readSecretNames() }

    private fun readSecretNames(): Set<String> =
        metaPrefs.getStringSet(SECRET_NAMES_KEY, emptySet()).orEmpty().toSet()

    private fun writeSecret(
        key: String,
        value: String,
    ) {
        val encrypted = cipher.encrypt(value) ?: return
        prefs.edit().putString(key, encrypted).apply()
        val secrets = readSecretNames()
        if (key !in secrets) {
            metaPrefs.edit().putStringSet(SECRET_NAMES_KEY, secrets + key).apply()
        }
    }

    companion object {
        const val PREFS_NAME = "nothing_modes_variables"
        private const val SECRET_NAMES_KEY = "secret_names"
    }
}

/** Android Keystore AES-GCM cipher used for secret variable values. */
class KeystoreVariableSecretCipher : VariableSecretCipher {
    override fun encrypt(plain: String): String? =
        runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + ciphertext.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
            CIPHER_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()

    override fun decrypt(stored: String): String? {
        if (!stored.startsWith(CIPHER_PREFIX)) return null
        return runCatching {
            val combined = Base64.decode(stored.removePrefix(CIPHER_PREFIX), Base64.NO_WRAP)
            if (combined.isEmpty()) return null
            val ivSize = combined[0].toInt() and 0xFF
            if (ivSize !in 1..(combined.size - 2)) return null
            val iv = combined.copyOfRange(1, 1 + ivSize)
            val ciphertext = combined.copyOfRange(1 + ivSize, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec
                .Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    companion object {
        private const val CIPHER_PREFIX = "enc1:"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "nothing_modes_variable_key"
    }
}

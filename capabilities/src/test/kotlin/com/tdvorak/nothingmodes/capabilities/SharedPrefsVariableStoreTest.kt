package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SharedPrefsVariableStoreTest {
    private class FakeCipher : VariableSecretCipher {
        override fun encrypt(plain: String): String =
            "enc1:" + Base64.getEncoder().encodeToString(plain.reversed().toByteArray(Charsets.UTF_8))

        override fun decrypt(stored: String): String? {
            if (!stored.startsWith("enc1:")) return null
            return Base64.getDecoder().decode(stored.removePrefix("enc1:")).toString(Charsets.UTF_8).reversed()
        }
    }

    private lateinit var context: Context
    private lateinit var store: SharedPrefsVariableStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = SharedPrefsVariableStore(context, "variables_secret_test", FakeCipher())
        store.clear()
    }

    @Test
    fun `secret values are encrypted at rest and still readable`() {
        store.set("plain", "hello")
        store.setSecret("api_key", "super-secret-token")

        assertEquals("hello", store.get("plain"))
        assertEquals("super-secret-token", store.get("api_key"))
        assertEquals(setOf("api_key"), store.secretNames())
        assertTrue("api_key" in store.all())
        assertEquals(mapOf("plain" to "hello"), store.exportable())

        val prefs = context.getSharedPreferences("variables_secret_test", Context.MODE_PRIVATE)
        val raw = prefs.getString("api_key", null)
        assertTrue(raw != null && raw.startsWith("enc1:"))
        assertFalse(raw!!.contains("super-secret-token"))

        // Writing through set() keeps an existing secret encrypted.
        store.set("api_key", "rotated-secret")
        assertEquals("rotated-secret", store.get("api_key"))
        assertFalse(prefs.getString("api_key", null)!!.contains("rotated-secret"))

        store.remove("api_key")
        assertEquals(null, store.get("api_key"))
        assertTrue(store.secretNames().isEmpty())
    }
}

package app.atvremote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import app.atvremote.protocol.PasscodeKeypad
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The Apple TV parental-control passcode, kept on the phone encrypted with an AES key that lives
 * in the Android Keystore (it never leaves the secure hardware and is not in backups), plus the
 * layout of the tvOS passcode keypad and the delay before typing.
 */
class ParentalCodeStore(context: Context) {
    private val prefs = context.getSharedPreferences("parental", Context.MODE_PRIVATE)

    var code: String?
        get() = prefs.getString("code", null)?.let { runCatching { decrypt(it) }.getOrNull() }
        set(v) { prefs.edit().apply { if (v.isNullOrEmpty()) remove("code") else putString("code", encrypt(v)) }.apply() }

    val hasCode: Boolean get() = prefs.contains("code")

    var keypad: PasscodeKeypad
        get() = runCatching {
            PasscodeKeypad(prefs.getString("row", null) ?: PasscodeKeypad.DEFAULT_ROW, (prefs.getString("start", null) ?: "0").first())
        }.getOrDefault(PasscodeKeypad())
        set(v) { prefs.edit().putString("row", v.row).putString("start", v.startKey.toString()).apply() }

    /** Wait between launching an app and typing, so the passcode prompt has appeared. */
    var delayMs: Long
        get() = prefs.getLong("delay", 1500L)
        set(v) { prefs.edit().putLong("delay", v).apply() }

    /** Wait between two presses, so tvOS sees each one. */
    var pressGapMs: Long
        get() = prefs.getLong("gap", 150L)
        set(v) { prefs.edit().putLong("gap", v).apply() }

    /** Tapping an app in the Apps sheet also types the code. */
    var autoUnlock: Boolean
        get() = prefs.getBoolean("auto", true)
        set(v) { prefs.edit().putBoolean("auto", v).apply() }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val out = c.iv + c.doFinal(plain.toByteArray())
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val raw = Base64.decode(stored, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw, 0, 12)) }
        return String(c.doFinal(raw, 12, raw.size - 12))
    }

    private companion object { const val ALIAS = "parental-code" }
}

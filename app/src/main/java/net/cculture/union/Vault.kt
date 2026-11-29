package net.cculture.union

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object Vault {
    private const val ANDROID_KS = "AndroidKeyStore"
    private const val ALIAS = "union_identity_v1"
    private const val PREF = "union_vault"
    private const val KEY_IDENTITY = "identity_enc"
    private const val KEY_KEYRING = "keyring_enc"

    fun hasIdentity(ctx: Context): Boolean = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).contains(KEY_IDENTITY)

    fun saveIdentity(ctx: Context, identityJson: String) {
        val encrypted = encrypt(identityJson.toByteArray(Charsets.UTF_8))
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_IDENTITY, encrypted).apply()
    }

    fun loadIdentity(ctx: Context): String? {
        val enc = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_IDENTITY, null) ?: return null
        return runCatching { String(decrypt(enc), Charsets.UTF_8) }.getOrNull()
    }

    fun hasKeyring(ctx: Context): Boolean = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).contains(KEY_KEYRING)

    fun saveKeyring(ctx: Context, keyringJson: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY_KEYRING, encrypt(keyringJson.toByteArray(Charsets.UTF_8))).apply()
    }

    fun loadKeyring(ctx: Context): String? {
        val enc = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_KEYRING, null) ?: return null
        return runCatching { String(decrypt(enc), Charsets.UTF_8) }.getOrNull()
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KS).apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KS)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plain)
        val obj = JSONObject()
        obj.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
        obj.put("ct", Base64.encodeToString(ct, Base64.NO_WRAP))
        return obj.toString()
    }

    private fun decrypt(payload: String): ByteArray {
        val obj = JSONObject(payload)
        val iv = Base64.decode(obj.getString("iv"), Base64.NO_WRAP)
        val ct = Base64.decode(obj.getString("ct"), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }
}

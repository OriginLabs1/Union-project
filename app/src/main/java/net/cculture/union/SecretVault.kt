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

object SecretVault {
    private const val ANDROID_KS = "AndroidKeyStore"
    private const val ALIAS = "union_remote_key_v1"
    private const val PAYMENT_ALIAS = "union_payment_key_v1"
    private const val PREF = "union_secrets"
    private const val KEY = "remote_api_key_enc"
    private const val PAYMENT_KEY = "payment_secret_enc"

    fun hasRemoteKey(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).contains(KEY)

    fun saveRemoteKey(ctx: Context, secret: String) {
        val value = if (secret.isBlank()) "" else encrypt(secret.trim().toByteArray(Charsets.UTF_8))
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, value).apply()
    }

    fun loadRemoteKey(ctx: Context): String {
        val encoded = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return ""
        if (encoded.isBlank()) return ""
        return runCatching { String(decrypt(encoded), Charsets.UTF_8) }.getOrDefault("")
    }

    fun clearRemoteKey(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    fun hasPaymentSecret(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).contains(PAYMENT_KEY)

    fun savePaymentSecret(ctx: Context, secret: String) {
        val value = if (secret.isBlank()) "" else encrypt(secret.trim().toByteArray(Charsets.UTF_8), PAYMENT_ALIAS)
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(PAYMENT_KEY, value).apply()
    }

    fun loadPaymentSecret(ctx: Context): String {
        val encoded = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(PAYMENT_KEY, null) ?: return ""
        if (encoded.isBlank()) return ""
        return runCatching { String(decrypt(encoded, PAYMENT_ALIAS), Charsets.UTF_8) }.getOrDefault("")
    }

    fun clearPaymentSecret(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(PAYMENT_KEY).apply()
    }

    private fun secretKey(alias: String = ALIAS): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KS).apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.secretKey?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KS)
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: ByteArray, alias: String = ALIAS): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey(alias))
        return JSONObject()
            .put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .put("ct", Base64.encodeToString(cipher.doFinal(plain), Base64.NO_WRAP))
            .toString()
    }

    private fun decrypt(payload: String, alias: String = ALIAS): ByteArray {
        val o = JSONObject(payload)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(alias),
            GCMParameterSpec(128, Base64.decode(o.getString("iv"), Base64.NO_WRAP))
        )
        return cipher.doFinal(Base64.decode(o.getString("ct"), Base64.NO_WRAP))
    }
}

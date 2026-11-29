package net.cculture.union

import org.json.JSONObject
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import android.util.Base64

data class ImportReport(
    val ok: Boolean,
    val schema: String?,
    val identityPresent: Boolean,
    val keyringPresent: Boolean,
    val recordsCount: Int,
    val message: String,
    val payloadJson: String? = null,
    val identityJson: String? = null,
    val keyringJson: String? = null,
)

object BackupImport {
    fun inspectOrImport(json: String, passphrase: String): ImportReport {
        return runCatching {
            val envelope = JSONObject(json)
            val schema = envelope.optString("kdf")
            if (envelope.optInt("v") != 1 || schema != "PBKDF2-SHA256") {
                return ImportReport(false, schema, false, false, 0, "Unknown backup format.")
            }
            val salt = Base64.decode(envelope.getString("salt"), Base64.DEFAULT)
            val iv = Base64.decode(envelope.getString("iv"), Base64.DEFAULT)
            val ct = Base64.decode(envelope.getString("ct"), Base64.DEFAULT)
            val iterations = envelope.getInt("iterations")
            val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            val key = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            val plain = String(cipher.doFinal(ct), Charsets.UTF_8)
            val payload = JSONObject(plain)
            val pSchema = payload.optString("schema")
            if (pSchema != "union.backup.v1") {
                return ImportReport(false, pSchema, false, false, 0, "Not a Union v0.1 backup (union.backup.v1).")
            }
            val core = UnionCoreBridge.inspectBackupPayload(plain)
            if (core != null && !core.ok) {
                return ImportReport(false, pSchema, false, false, 0, core.message)
            }
            val records = payload.optJSONArray("records")
            val identity = payload.optJSONObject("identity")
            val keyring = payload.optJSONObject("keyring")
            ImportReport(
                true,
                pSchema,
                core?.identityPresent ?: (identity != null),
                core?.keyringPresent ?: (keyring != null),
                core?.recordsCount ?: (records?.length() ?: 0),
                "Backup decrypted. Ready to import.",
                plain,
                identity?.toString(),
                keyring?.toString(),
            )
        }.getOrElse { e ->
            ImportReport(false, null, false, false, 0, "Import failed: ${e.message ?: "unknown error"}")
        }
    }
}

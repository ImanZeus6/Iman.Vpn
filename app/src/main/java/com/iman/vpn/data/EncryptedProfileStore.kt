
package com.iman.vpn.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.iman.vpn.core.ProxyProfile
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** AES-256-GCM profile storage. The Android Keystore key is non-exportable. */
class EncryptedProfileStore(context: Context) {
    private val file = context.filesDir.resolve("profiles.enc")
    private val alias = "iman-vpn-profile-key"

    @Synchronized
    fun load(): List<ProxyProfile> {
        return try {
            if (!file.exists()) {
                emptyList()
            } else {
                val packed = Base64.decode(file.readText(), Base64.NO_WRAP)
                val iv = packed.copyOfRange(0, 12)
                val cipherText = packed.copyOfRange(12, packed.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    getKey(),
                    GCMParameterSpec(128, iv)
                )
                val json = JSONArray(
                    String(cipher.doFinal(cipherText), Charsets.UTF_8)
                )
                (0 until json.length()).map { i ->
                    val o = json.getJSONObject(i)
                    ProxyProfile(
                        o.getString("id"),
                        o.getString("uri"),
                        o.getString("name"),
                        o.getString("protocol"),
                        o.optString("source", "Manual"),
                        o.optLong("addedAt")
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun save(profiles: List<ProxyProfile>) {
        val array = JSONArray()
        profiles.forEach { p ->
            array.put(
                JSONObject()
                    .put("id", p.id)
                    .put("uri", p.uri)
                    .put("name", p.name)
                    .put("protocol", p.protocol)
                    .put("source", p.source)
                    .put("addedAt", p.addedAt)
            )
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.iv + cipher.doFinal(
            array.toString().toByteArray(Charsets.UTF_8)
        )
        val temp = file.resolveSibling("profiles.enc.tmp")
        temp.writeText(Base64.encodeToString(encrypted, Base64.NO_WRAP))
        if (!temp.renameTo(file)) {
            file.writeText(temp.readText())
            temp.delete()
        }
    }

    private fun getKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }
        (ks.getKey(alias, null) as? SecretKey)?.let {
            return it
        }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}

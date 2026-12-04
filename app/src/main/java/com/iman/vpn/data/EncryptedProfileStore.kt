
package com.iman.vpn.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import com.iman.vpn.core.ProxyProfile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class ProfileStoreException(
    message: String,
    cause: Throwable? = null
) : IOException(message, cause)

/**
 * Encrypted profile storage using AES-256-GCM and Android Keystore.
 *
 * Existing encrypted files retain their original format:
 * Base64(12-byte IV + ciphertext).
 */
class EncryptedProfileStore(context: Context) {

    private val baseFile = File(context.filesDir, "profiles.enc")
    private val atomicFile = AtomicFile(baseFile)
    private val alias = "iman-vpn-profile-key"

    @Synchronized
    fun load(): List<ProxyProfile> {
        if (!baseFile.exists()) {
            return emptyList()
        }

        try {
            val encoded = atomicFile.openRead().bufferedReader().use {
                it.readText()
            }

            val packed = try {
                Base64.decode(encoded, Base64.NO_WRAP)
            } catch (e: IllegalArgumentException) {
                throw ProfileStoreException(
                    "فایل پروفایل قابل خواندن نیست.",
                    e
                )
            }

            // 12-byte IV + at least 16-byte GCM authentication tag
            if (packed.size < 28) {
                throw ProfileStoreException(
                    "فایل پروفایل ناقص یا خراب است."
                )
            }

            val iv = packed.copyOfRange(0, 12)
            val cipherText = packed.copyOfRange(12, packed.size)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")

            cipher.init(
                Cipher.DECRYPT_MODE,
                getExistingKey(),
                GCMParameterSpec(128, iv)
            )

            val plainText = try {
                cipher.doFinal(cipherText)
            } catch (e: AEADBadTagException) {
                throw ProfileStoreException(
                    "اعتبارسنجی رمزگذاری ناموفق بود؛ فایل تغییر نکرده است.",
                    e
                )
            }

            val json = JSONArray(
                String(plainText, Charsets.UTF_8)
            )

            return (0 until json.length()).map { index ->
                val item = json.getJSONObject(index)

                ProxyProfile(
                    id = item.getString("id"),
                    uri = item.getString("uri"),
                    name = item.getString("name"),
                    protocol = item.getString("protocol"),
                    source = item.optString("source", "Manual"),
                    addedAt = item.optLong("addedAt")
                )
            }

        } catch (e: ProfileStoreException) {
            throw e
        } catch (e: Exception) {
            throw ProfileStoreException(
                "بارگذاری پروفایل‌ها ناموفق بود؛ فایل اصلی حفظ شده است.",
                e
            )
        }
    }

    @Synchronized
    fun save(profiles: List<ProxyProfile>) {
        var output: java.io.FileOutputStream? = null

        try {
            val array = JSONArray()

            profiles.forEach { profile ->
                array.put(
                    JSONObject()
                        .put("id", profile.id)
                        .put("uri", profile.uri)
                        .put("name", profile.name)
                        .put("protocol", profile.protocol)
                        .put("source", profile.source)
                        .put("addedAt", profile.addedAt)
                )
            }

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")

            cipher.init(
                Cipher.ENCRYPT_MODE,
                getKeyForSaving()
            )

            val encrypted = cipher.iv + cipher.doFinal(
                array.toString().toByteArray(Charsets.UTF_8)
            )

            val encoded = Base64.encodeToString(
                encrypted,
                Base64.NO_WRAP
            )

            output = atomicFile.startWrite()

            output.write(encoded.toByteArray(Charsets.UTF_8))
            output.flush()

            atomicFile.finishWrite(output)
            output = null

        } catch (e: Exception) {
            output?.let {
                atomicFile.failWrite(it)
            }

            if (e is ProfileStoreException) {
                throw e
            }

            throw ProfileStoreException(
                "ذخیره پروفایل‌ها ناموفق بود؛ تلاش برای حفظ فایل قبلی انجام شد.",
                e
            )
        }
    }

    /**
     * Loading must never silently create a replacement key.
     * If the encrypted file exists but its key is missing,
     * report an error instead of pretending the profile list is empty.
     */
    private fun getExistingKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }

        return keyStore.getKey(alias, null) as? SecretKey
            ?: throw ProfileStoreException(
                "کلید رمزگذاری پیدا نشد؛ فایل قبلی حفظ شده است."
            )
    }

    /**
     * A new key is created only when there is no existing profile file.
     */
    private fun getKeyForSaving(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }

        val existing = keyStore.getKey(alias, null) as? SecretKey

        if (existing != null) {
            return existing
        }

        if (baseFile.exists()) {
            throw ProfileStoreException(
                "کلید رمزگذاری موجود نیست؛ برای جلوگیری از ازدست‌رفتن اطلاعات، کلید جدید ساخته نشد."
            )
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

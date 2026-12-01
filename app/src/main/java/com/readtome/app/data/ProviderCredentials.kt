package com.readtome.app.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class ProviderCredentials(context: Context, private val legacy: SharedPreferences) {
    private val directory = File(context.noBackupFilesDir, "provider-credentials")

    @Synchronized
    fun read(name: String): String {
        val file = credentialFile(name)
        return runCatching {
            if (file.baseFile.exists()) {
                val bytes = file.readFully()
                require(bytes.size > IV_LENGTH)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key(create = false), GCMParameterSpec(128, bytes.copyOfRange(0, IV_LENGTH)))
                cipher.updateAAD(name.toByteArray())
                val plaintext = cipher.doFinal(bytes, IV_LENGTH, bytes.size - IV_LENGTH).decodeToString()
                if (legacy.contains(name)) legacy.edit().remove(name).commit()
                plaintext
            } else {
                val previous = legacy.getString(name, "").orEmpty()
                if (previous.isNotBlank() && !write(name, previous)) "" else previous
            }
        }.getOrDefault("")
    }

    @Synchronized
    fun write(name: String, value: String): Boolean = runCatching {
        val file = credentialFile(name)
        if (value.isBlank()) {
            check(legacy.edit().remove(name).commit())
            file.delete()
            check(!file.baseFile.exists())
        } else {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key(create = true))
            cipher.updateAAD(name.toByteArray())
            check(cipher.iv.size == IV_LENGTH)
            val bytes = cipher.iv + cipher.doFinal(value.trim().toByteArray())
            val stream = file.startWrite()
            try {
                stream.write(bytes)
                file.finishWrite(stream)
            } catch (error: Exception) {
                file.failWrite(stream)
                throw error
            }
            check(file.readFully().contentEquals(bytes))
            check(legacy.edit().remove(name).commit())
        }
        true
    }.getOrDefault(false)

    private fun credentialFile(name: String) = AtomicFile(File(directory, name))

    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        check(create) { "Credential encryption key unavailable." }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            generateKey()
        }
    }

    private companion object {
        const val KEY_ALIAS = "ReadToMeProviderCredentials-v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
    }
}

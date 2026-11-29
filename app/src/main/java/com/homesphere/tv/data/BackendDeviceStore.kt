package com.homesphere.tv.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Stores only the local backend address and its TV bearer credential. No provider key is stored here. */
class BackendDeviceStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("homesphere_backend_device", Context.MODE_PRIVATE)
    init {
        // Remove credentials from the previous direct-to-Claude implementation during upgrade.
        app.getSharedPreferences("homesphere_secure_settings", Context.MODE_PRIVATE).edit().clear().apply()
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("homesphere_tv_anthropic_api_key") }
    }
    fun baseUrl() = prefs.getString("base_url", null)
    fun isEnrolled() = !prefs.getString("credential", null).isNullOrBlank()
    fun saveBaseUrl(url: String) { prefs.edit().putString("base_url", url.trimEnd('/')).apply() }
    fun save(url: String, bearer: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val payload = cipher.iv + cipher.doFinal(bearer.toByteArray(Charsets.UTF_8))
        prefs.edit().putString("base_url", url.trimEnd('/')).putString("credential", Base64.encodeToString(payload, Base64.NO_WRAP)).apply()
    }
    fun credential(): String? = runCatching {
        val payload = Base64.decode(prefs.getString("credential", null), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, payload.copyOfRange(0,12))) }
        String(cipher.doFinal(payload.copyOfRange(12,payload.size)), Charsets.UTF_8)
    }.getOrNull()
    fun clear() { prefs.edit().clear().apply() }
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (ks.containsAlias("homesphere_tv_backend_credential")) return (ks.getEntry("homesphere_tv_backend_credential", null) as KeyStore.SecretKeyEntry).secretKey
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("homesphere_tv_backend_credential", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build()); generateKey()
        }
    }
}

package com.jobdeck.app.core.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONArray
import org.json.JSONObject

@Singleton
class SecureSessionStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences = context.getSharedPreferences("chatgpt_secure_session", Context.MODE_PRIVATE)
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    @Synchronized
    fun readSession(): ChatGptSession? = preferences.getString(SESSION, null)?.let { encrypted ->
        runCatching { sessionFromJson(decrypt(encrypted)) }.getOrNull()
    }

    @Synchronized
    fun writeSession(session: ChatGptSession) {
        preferences.edit().putString(SESSION, encrypt(sessionToJson(session))).apply()
    }

    @Synchronized
    fun clearSession() {
        preferences.edit().remove(SESSION).apply()
    }

    @Synchronized
    fun readRegisteredClientId(): String? = preferences.getString(REGISTERED_CLIENT_ID, null)

    @Synchronized
    fun writeRegisteredClientId(clientId: String) {
        preferences.edit().putString(REGISTERED_CLIENT_ID, clientId).apply()
    }

    @Synchronized
    fun getOrCreateHostId(): String {
        preferences.getString(HOST_ID, null)?.let { return it }
        return "urn:uuid:${UUID.randomUUID()}".also {
            preferences.edit().putString(HOST_ID, it).apply()
        }
    }

    private fun secretKey(): SecretKey {
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ciphertext = Base64.encodeToString(
            cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8)),
            Base64.NO_WRAP,
        )
        return "$iv.$ciphertext"
    }

    private fun decrypt(value: String): String {
        val (iv, ciphertext) = value.split('.', limit = 2)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)),
        )
        return String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), StandardCharsets.UTF_8)
    }

    private fun sessionToJson(session: ChatGptSession) = JSONObject().apply {
        put("subject", session.subject)
        put("email", session.email)
        put("displayName", session.displayName)
        put("clientId", session.clientId)
        put("idToken", session.idToken)
        put("accessToken", session.accessToken)
        put("refreshToken", session.refreshToken)
        put("expiresAt", session.expiresAtEpochSeconds)
        put("scopes", JSONArray(session.scopes.toList()))
    }.toString()

    private fun sessionFromJson(value: String): ChatGptSession {
        val json = JSONObject(value)
        val scopes = json.getJSONArray("scopes")
        return ChatGptSession(
            subject = json.getString("subject"),
            email = json.optString("email").takeIf(String::isNotBlank),
            displayName = json.optString("displayName").takeIf(String::isNotBlank),
            clientId = json.getString("clientId"),
            idToken = json.getString("idToken"),
            accessToken = json.getString("accessToken"),
            refreshToken = json.getString("refreshToken"),
            expiresAtEpochSeconds = json.getLong("expiresAt"),
            scopes = buildSet { for (index in 0 until scopes.length()) add(scopes.getString(index)) },
        )
    }

    private companion object {
        const val SESSION = "session"
        const val HOST_ID = "host_id"
        const val REGISTERED_CLIENT_ID = "registered_client_id"
        const val KEY_ALIAS = "job_deck_chatgpt_session_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

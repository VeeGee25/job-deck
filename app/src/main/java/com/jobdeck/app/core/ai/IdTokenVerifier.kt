package com.jobdeck.app.core.ai

import android.util.Base64
import java.math.BigInteger
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class VerifiedIdentity(val subject: String, val email: String?, val name: String?)

@Singleton
class IdTokenVerifier @Inject constructor(private val client: OkHttpClient) {
    fun verify(idToken: String, audience: String, nonce: String): VerifiedIdentity {
        val segments = idToken.split('.')
        require(segments.size == 3) { "Invalid ID token." }
        val header = JSONObject(String(decode(segments[0])))
        require(header.getString("alg") == "RS256") { "Unsupported ID token algorithm." }
        val key = findKey(header.getString("kid"))
        val modulus = BigInteger(1, decode(key.getString("n")))
        val exponent = BigInteger(1, decode(key.getString("e")))
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, exponent))
        val validSignature = Signature.getInstance("SHA256withRSA").run {
            initVerify(publicKey)
            update("${segments[0]}.${segments[1]}".toByteArray(Charsets.US_ASCII))
            verify(decode(segments[2]))
        }
        require(validSignature) { "ID token signature validation failed." }

        val claims = JSONObject(String(decode(segments[1])))
        require(claims.getString("iss") == OpenAiEndpoints.ISSUER) { "Unexpected ID token issuer." }
        require(audienceMatches(claims, audience)) { "ID token audience did not match." }
        require(claims.getString("nonce") == nonce) { "ID token nonce did not match." }
        require(claims.getLong("exp") > System.currentTimeMillis() / 1000 - 5) { "ID token expired." }
        return VerifiedIdentity(
            subject = claims.getString("sub").also { require(it.isNotBlank()) },
            email = claims.optString("email").takeIf(String::isNotBlank),
            name = claims.optString("name").takeIf(String::isNotBlank),
        )
    }

    private fun findKey(kid: String): JSONObject {
        val response = client.newCall(Request.Builder().url(OpenAiEndpoints.JWKS).build()).execute()
        response.use {
            require(it.isSuccessful) { "Unable to validate OpenAI identity." }
            val keys = JSONObject(checkNotNull(it.body).string()).getJSONArray("keys")
            for (index in 0 until keys.length()) {
                val key = keys.getJSONObject(index)
                if (key.optString("kid") == kid && key.optString("kty") == "RSA") return key
            }
        }
        error("OpenAI signing key was not found.")
    }

    private fun audienceMatches(claims: JSONObject, expected: String): Boolean {
        val audience = claims.get("aud")
        return when (audience) {
            is String -> audience == expected
            else -> (audience as? org.json.JSONArray)?.let { array ->
                (0 until array.length()).any { array.getString(it) == expected }
            } ?: false
        }
    }

    private fun decode(value: String): ByteArray = Base64.decode(value, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
}

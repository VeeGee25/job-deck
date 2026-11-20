package com.jobdeck.app.core.ai

import android.net.Uri
import java.net.InetAddress
import java.net.ServerSocket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

interface ChatGptAuthRepository {
    val session: StateFlow<ChatGptSession?>
    suspend fun prepareSignIn(): AuthLaunch
    suspend fun completeSignIn(): ChatGptSession
    fun cancelSignIn()
    suspend fun validSession(forceRefresh: Boolean = false): ChatGptSession
    suspend fun signOut()
}

@Singleton
class OpenAiChatGptAuthRepository @Inject constructor(
    private val service: OpenAiAuthService,
    private val store: SecureSessionStore,
    private val verifier: IdTokenVerifier,
) : ChatGptAuthRepository {
    private val _session = MutableStateFlow(store.readSession())
    override val session: StateFlow<ChatGptSession?> = _session.asStateFlow()
    private val pending = AtomicReference<PendingAuthorization?>()
    private val refreshMutex = Mutex()

    override suspend fun prepareSignIn(): AuthLaunch = withContext(Dispatchers.IO) {
        pending.getAndSet(null)?.server?.close()
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).apply {
            soTimeout = CALLBACK_TIMEOUT_MILLIS
        }
        val redirectUri = "http://127.0.0.1:${server.localPort}/auth/callback"
        val state = randomUrlSafe(32)
        val nonce = randomUrlSafe(32)
        val verifier = randomUrlSafe(64)
        val challenge = base64Url(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val existing = _session.value
        val registeredClientId = existing?.clientId ?: store.readRegisteredClientId()
        val isNew = registeredClientId == null
        val clientId = registeredClientId ?: DYNAMIC_CLIENT
        val url = Uri.parse(OpenAiEndpoints.AUTHORIZE).buildUpon()
            .appendQueryParameter("client_id", clientId)
            .apply { if (isNew) appendQueryParameter("agent_name_hint", "Job Deck") }
            .appendQueryParameter("ext_agent_host_id", store.getOrCreateHostId())
            .apply {
                existing?.idToken?.let { appendQueryParameter("id_token_hint", it) }
                existing?.email?.let { appendQueryParameter("login_hint", it) }
            }
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("scope", REQUESTED_SCOPES)
            .appendQueryParameter("resource", OpenAiEndpoints.RESOURCE)
            .appendQueryParameter("state", state)
            .appendQueryParameter("nonce", nonce)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .build().toString()
        pending.set(PendingAuthorization(server, redirectUri, state, nonce, verifier, clientId, isNew))
        AuthLaunch(url)
    }

    override suspend fun completeSignIn(): ChatGptSession = withContext(Dispatchers.IO) {
        val attempt = pending.get() ?: error("No sign-in is waiting for completion.")
        try {
            val callback = readCallback(attempt.server)
            require(callback.getQueryParameter("state") == attempt.state) { "Sign-in state validation failed." }
            callback.getQueryParameter("error")?.let { error("ChatGPT sign-in was not completed: $it") }
            val code = callback.getQueryParameter("code") ?: error("The sign-in callback did not include a code.")
            val callbackClientId = callback.getQueryParameter("client_id")
            val issuedClientId = if (attempt.isNew) {
                callbackClientId ?: error("Registration did not return an issued client ID.")
            } else {
                require(callbackClientId == null || callbackClientId == attempt.clientId) {
                    "The sign-in client did not match the selected account."
                }
                attempt.clientId
            }
            store.writeRegisteredClientId(issuedClientId)
            val response = service.exchangeCode(
                clientId = issuedClientId,
                code = code,
                codeVerifier = attempt.codeVerifier,
                redirectUri = attempt.redirectUri,
            )
            val body = response.body()?.string() ?: response.errorBody()?.string().orEmpty()
            require(response.isSuccessful) { oauthError(body, "Token exchange failed") }
            val json = JSONObject(body)
            val idToken = json.getString("id_token")
            val identity = verifier.verify(idToken, issuedClientId, attempt.nonce)
            _session.value?.takeIf { !attempt.isNew }?.let {
                require(it.subject == identity.subject) { "The returned ChatGPT account did not match." }
            }
            val scopes = json.getString("scope").split(' ').filter(String::isNotBlank).toSet()
            require(DIRECT_SCOPE in scopes) { "ChatGPT plan usage was not authorized." }
            ChatGptSession(
                subject = identity.subject,
                email = identity.email,
                displayName = identity.name,
                clientId = issuedClientId,
                idToken = idToken,
                accessToken = json.getString("access_token"),
                refreshToken = json.getString("refresh_token"),
                expiresAtEpochSeconds = nowSeconds() + json.getLong("expires_in"),
                scopes = scopes,
            ).also { session ->
                store.writeSession(session)
                _session.value = session
            }
        } finally {
            runCatching { attempt.server.close() }
            pending.compareAndSet(attempt, null)
        }
    }

    override fun cancelSignIn() {
        pending.getAndSet(null)?.let { attempt -> runCatching { attempt.server.close() } }
    }

    override suspend fun validSession(forceRefresh: Boolean): ChatGptSession = refreshMutex.withLock {
        val current = _session.value ?: throw AiException.Authentication("Continue with ChatGPT first.")
        if (!forceRefresh && current.expiresAtEpochSeconds > nowSeconds() + 60) return@withLock current
        val response = service.refresh(clientId = current.clientId, refreshToken = current.refreshToken)
        val body = response.body()?.string() ?: response.errorBody()?.string().orEmpty()
        if (!response.isSuccessful) {
            if (body.contains("invalid_grant") || response.code() == 401) {
                store.clearSession()
                _session.value = null
            }
            throw AiException.Authentication(oauthError(body, "Your ChatGPT session needs to be renewed."))
        }
        val json = JSONObject(body)
        current.copy(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token").ifBlank { current.refreshToken },
            idToken = json.optString("id_token").ifBlank { current.idToken },
            expiresAtEpochSeconds = nowSeconds() + json.getLong("expires_in"),
            scopes = json.optString("scope").takeIf(String::isNotBlank)
                ?.split(' ')?.toSet() ?: current.scopes,
        ).also {
            store.writeSession(it)
            _session.value = it
        }
    }

    override suspend fun signOut() {
        val current = _session.value
        if (current != null) runCatching {
            val discovery = service.discovery()
            if (discovery.isSuccessful) {
                val endpoint = discovery.body()?.string()?.let(::JSONObject)?.getString("revocation_endpoint")
                if (endpoint != null) {
                    service.revoke(endpoint = endpoint, token = current.refreshToken, clientId = current.clientId)
                }
            }
        }
        store.clearSession()
        _session.value = null
    }

    private fun readCallback(server: ServerSocket): Uri {
        server.accept().use { socket ->
            val requestLine = socket.getInputStream().bufferedReader().readLine().orEmpty()
            val target = requestLine.split(' ').getOrNull(1) ?: error("Invalid sign-in callback.")
            val html = """<!doctype html><html><head><meta name="viewport" content="width=device-width"></head><body><h2>Authorization received</h2><p>Returning to Job Deck…</p><p><a href="jobdeck://auth-complete">Open Job Deck</a></p></body></html>"""
            val response = "HTTP/1.1 302 Found\r\nLocation: jobdeck://auth-complete\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${html.toByteArray().size}\r\nConnection: close\r\n\r\n$html"
            socket.getOutputStream().write(response.toByteArray())
            socket.getOutputStream().flush()
            return Uri.parse("http://127.0.0.1$target")
        }
    }

    private fun randomUrlSafe(bytes: Int): String = ByteArray(bytes).also(SecureRandom()::nextBytes).let(::base64Url)
    private fun base64Url(bytes: ByteArray): String = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    private fun nowSeconds() = System.currentTimeMillis() / 1000
    private fun oauthError(body: String, fallback: String): String = runCatching {
        val json = JSONObject(body)
        json.optString("error_description").ifBlank { json.optString("error") }.ifBlank { fallback }
    }.getOrDefault(fallback)

    private data class PendingAuthorization(
        val server: ServerSocket,
        val redirectUri: String,
        val state: String,
        val nonce: String,
        val codeVerifier: String,
        val clientId: String,
        val isNew: Boolean,
    )

    private companion object {
        const val DYNAMIC_CLIENT = "dynamic_agent_client"
        const val DIRECT_SCOPE = "chatgpt.tokens.use.direct"
        const val REQUESTED_SCOPES = "openid profile email offline_access resource.invoke chatgpt.tokens.use.direct"
        const val CALLBACK_TIMEOUT_MILLIS = 300_000
    }
}

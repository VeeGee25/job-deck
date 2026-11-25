package com.jobdeck.app.core.ai

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

interface AiGenerationRepository {
    suspend fun listModels(): List<ChatGptModel>
    fun generate(
        model: String,
        reasoningLevel: ReasoningLevel,
        instructions: String,
        input: String,
        webSearchRequired: Boolean = false,
    ): Flow<AiStreamEvent>
}

@Singleton
class OpenAiGenerationRepository @Inject constructor(
    private val service: OpenAiApiService,
    private val authRepository: ChatGptAuthRepository,
) : AiGenerationRepository {
    override suspend fun listModels(): List<ChatGptModel> = requestModels(retry = true)

    private suspend fun requestModels(retry: Boolean): List<ChatGptModel> {
        val session = authRepository.validSession()
        val response = service.models("Bearer ${session.accessToken}")
        if (response.code() == 401 && retry) {
            authRepository.validSession(forceRefresh = true)
            return requestModels(retry = false)
        }
        val text = response.body()?.string() ?: response.errorBody()?.string().orEmpty()
        if (!response.isSuccessful) throw mapError(response.code(), text)
        val models = JSONObject(text).getJSONArray("models")
        return buildList {
            for (index in 0 until models.length()) {
                val model = models.getJSONObject(index)
                if (model.optString("visibility") == "list") {
                    add(ChatGptModel(model.getString("slug"), model.optString("display_name").ifBlank { model.getString("slug") }))
                }
            }
        }
    }

    override fun generate(
        model: String,
        reasoningLevel: ReasoningLevel,
        instructions: String,
        input: String,
        webSearchRequired: Boolean,
    ): Flow<AiStreamEvent> = flow<AiStreamEvent> {
        var retry = true
        while (true) {
            val session = authRepository.validSession()
            val json = JSONObject().apply {
                put("model", model)
                put("instructions", instructions)
                put("input", JSONArray().put(JSONObject().put("role", "user").put("content", input)))
                reasoningLevel.apiValue?.let { effort ->
                    put("reasoning", JSONObject().put("effort", effort))
                }
                if (webSearchRequired) {
                    put(
                        "tools",
                        JSONArray().put(
                            JSONObject()
                                .put("type", "web_search")
                                .put("external_web_access", true),
                        ),
                    )
                    put("tool_choice", "required")
                }
                put("store", false)
                put("stream", true)
            }
            val response = service.responses(
                "Bearer ${session.accessToken}",
                json.toString().toRequestBody("application/json".toMediaType()),
            ).execute()
            if (response.code() == 401 && retry) {
                response.body()?.close()
                authRepository.validSession(forceRefresh = true)
                retry = false
                continue
            }
            if (!response.isSuccessful) {
                val error = response.errorBody()?.string().orEmpty()
                val code = response.code()
                response.body()?.close()
                throw mapError(code, error, webSearchRequired = webSearchRequired)
            }
            var completed = false
            val responseBody = response.body() ?: throw IOException("The response stream was empty.")
            responseBody.use {
                val source = responseBody.source()
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isBlank() || payload == "[DONE]") continue
                    val event = JSONObject(payload)
                    when (event.optString("type")) {
                        "response.output_text.delta" -> emit(AiStreamEvent.Delta(event.optString("delta")))
                        "response.completed" -> {
                            completed = true
                            emit(AiStreamEvent.Completed)
                        }
                        "response.failed", "error" -> throw mapStreamError(event, webSearchRequired)
                        "response.incomplete" -> throw AiException.Temporary("The response ended before completion. Please retry.")
                    }
                }
            }
            if (!completed) throw AiException.Temporary("The response stream ended unexpectedly. Please retry.")
            break
        }
    }.flowOn(Dispatchers.IO)

    private fun mapStreamError(event: JSONObject, webSearchRequired: Boolean): AiException {
        val error = event.optJSONObject("error")
            ?: event.optJSONObject("response")?.optJSONObject("error")
        return mapError(
            status = 0,
            body = error?.toString().orEmpty(),
            knownCode = error?.optString("code"),
            webSearchRequired = webSearchRequired,
        )
    }

    private fun mapError(
        status: Int,
        body: String,
        knownCode: String? = null,
        webSearchRequired: Boolean = false,
    ): AiException {
        val code = knownCode ?: runCatching {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("code").orEmpty()
        }.getOrDefault("")
        val message = when (code) {
            "subscription_sharing_usage_limit_exceeded" -> "Your ChatGPT plan usage limit has been reached. Check ChatGPT Settings > Usage."
            "subscription_sharing_user_not_eligible" -> "This ChatGPT account or workspace is not eligible for plan usage."
            "subscription_sharing_usage_unavailable", "subscription_sharing_user_unavailable" -> "ChatGPT plan usage is temporarily unavailable."
            "subscription_sharing_unsupported_capability" -> if (webSearchRequired) {
                "The selected model does not support opening job-posting links. Choose another model or paste the posting text."
            } else {
                "The selected model does not support this request."
            }
            else -> when (status) {
                401 -> "Your ChatGPT session is no longer valid. Sign in again."
                403 -> "ChatGPT plan usage is not available for this account, workspace, or region."
                429 -> "Your ChatGPT plan usage limit has been reached."
                503 -> "ChatGPT plan usage is temporarily unavailable."
                else -> "The AI request could not be completed."
            }
        }
        return when {
            status == 401 -> AiException.Authentication(message)
            status == 429 || code == "subscription_sharing_usage_limit_exceeded" -> AiException.UsageLimit(message)
            status == 403 -> AiException.NotEligible(message)
            status == 503 || code.contains("unavailable") -> AiException.Temporary(message)
            else -> AiException.InvalidRequest(message)
        }
    }
}

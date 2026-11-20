package com.jobdeck.app.core.ai

data class ChatGptSession(
    val subject: String,
    val email: String?,
    val displayName: String?,
    val clientId: String,
    val idToken: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val scopes: Set<String>,
)

data class ChatGptModel(val slug: String, val displayName: String)

enum class ReasoningLevel(val apiValue: String?, val displayName: String) {
    AUTOMATIC(null, "Automatic"),
    LOW("low", "Low"),
    MEDIUM("medium", "Medium"),
    HIGH("high", "High"),
}

data class AuthLaunch(val authorizationUrl: String)

sealed interface AiStreamEvent {
    data class Delta(val text: String) : AiStreamEvent
    data object Completed : AiStreamEvent
}

sealed class AiException(message: String) : Exception(message) {
    class Authentication(message: String) : AiException(message)
    class NotEligible(message: String) : AiException(message)
    class UsageLimit(message: String) : AiException(message)
    class Temporary(message: String) : AiException(message)
    class InvalidRequest(message: String) : AiException(message)
}

package com.jobdeck.app.feature.agent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobdeck.app.core.ai.AiGenerationRepository
import com.jobdeck.app.core.ai.AiStreamEvent
import com.jobdeck.app.core.ai.ChatGptAuthRepository
import com.jobdeck.app.core.ai.ChatGptModel
import com.jobdeck.app.core.ai.ChatGptSession
import com.jobdeck.app.core.ai.ReasoningLevel
import com.jobdeck.app.core.data.GeneratedContentRepository
import com.jobdeck.app.core.data.QuickCopyRepository
import com.jobdeck.app.core.data.ResumeRepository
import com.jobdeck.app.core.database.GeneratedContentEntity
import com.jobdeck.app.core.database.GeneratedContentType
import com.jobdeck.app.core.database.QuickCopyEntity
import com.jobdeck.app.core.database.ResumeEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiAgentUiState(
    val session: ChatGptSession? = null,
    val models: List<ChatGptModel> = emptyList(),
    val selectedModel: String = "",
    val reasoningByModel: Map<String, ReasoningLevel> = emptyMap(),
    val jobTitle: String = "",
    val companyName: String = "",
    val candidateName: String = "",
    val jobPosting: String = "",
    val includePortfolio: Boolean = false,
    val links: List<QuickCopyEntity> = emptyList(),
    val selectedPortfolioLinkId: Long? = null,
    val resumes: List<ResumeEntity> = emptyList(),
    val output: String = "",
    val isGenerating: Boolean = false,
    val error: String? = null,
    val savedMessage: String? = null,
) {
    val selectedReasoningLevel: ReasoningLevel
        get() = reasoningByModel[selectedModel] ?: ReasoningLevel.AUTOMATIC

    val selectedPortfolioLink: QuickCopyEntity?
        get() = links.firstOrNull { it.id == selectedPortfolioLinkId }
}

@HiltViewModel
class AiAgentViewModel @Inject constructor(
    private val authRepository: ChatGptAuthRepository,
    private val aiRepository: AiGenerationRepository,
    private val historyRepository: GeneratedContentRepository,
    resumeRepository: ResumeRepository,
    quickCopyRepository: QuickCopyRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AiAgentUiState(session = authRepository.session.value))
    val state: StateFlow<AiAgentUiState> = _state.asStateFlow()
    private var modelLoadJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                authRepository.session,
                resumeRepository.observeResumes(),
                quickCopyRepository.observeEntries(""),
            ) { session, resumes, links -> Triple(session, resumes, links) }
                .collect { (session, resumes, links) ->
                    _state.update { current ->
                        val defaultResume = resumes.firstOrNull { it.isDefault } ?: resumes.firstOrNull()
                        val selectedPortfolioLinkId = current.selectedPortfolioLinkId
                            ?.takeIf { selectedId -> links.any { it.id == selectedId } }
                            ?: links.firstOrNull()?.id
                        current.copy(
                            session = session,
                            resumes = resumes,
                            links = links,
                            selectedPortfolioLinkId = selectedPortfolioLinkId,
                            candidateName = current.candidateName.ifBlank {
                                defaultResume?.extractedText?.extractCandidateName().orEmpty()
                            },
                            models = if (session == null) emptyList() else current.models,
                            selectedModel = if (session == null) "" else current.selectedModel,
                            reasoningByModel = if (session == null) emptyMap() else current.reasoningByModel,
                        )
                    }
                    if (session != null && _state.value.models.isEmpty()) loadModels()
                }
        }
    }

    fun setJobTitle(value: String) = _state.update { it.copy(jobTitle = value, error = null) }
    fun setCompanyName(value: String) = _state.update { it.copy(companyName = value, error = null) }
    fun setCandidateName(value: String) = _state.update { it.copy(candidateName = value, error = null) }
    fun setJobPosting(value: String) = _state.update { it.copy(jobPosting = value, error = null) }
    fun setIncludePortfolio(value: Boolean) = _state.update {
        it.copy(includePortfolio = value, error = null)
    }
    fun selectPortfolioLink(id: Long) = _state.update {
        it.copy(selectedPortfolioLinkId = id, error = null)
    }
    fun selectModel(value: String) = _state.update { it.copy(selectedModel = value) }
    fun selectReasoningLevel(value: ReasoningLevel) = _state.update { current ->
        current.copy(reasoningByModel = current.reasoningByModel + (current.selectedModel to value))
    }
    fun clearMessage() = _state.update { it.copy(savedMessage = null) }

    fun loadModels() {
        if (modelLoadJob?.isActive == true) return
        modelLoadJob = viewModelScope.launch {
            runCatching { aiRepository.listModels() }
                .onSuccess { models ->
                    _state.update { current ->
                        current.copy(
                            models = models,
                            selectedModel = current.selectedModel
                                .takeIf { selected -> models.any { it.slug == selected } }
                                ?: models.firstOrNull()?.slug.orEmpty(),
                            error = if (models.isEmpty()) "No eligible models are available for this account." else null,
                        )
                    }
                }.onFailure { error -> _state.update { it.copy(error = error.message) } }
        }
    }

    fun generate() {
        val snapshot = _state.value
        val resume = snapshot.resumes.firstOrNull { it.isDefault } ?: snapshot.resumes.firstOrNull()
        when {
            snapshot.session == null -> {
                _state.update { it.copy(error = "Connect ChatGPT from Profile first.") }
                return
            }
            resume == null -> {
                _state.update { it.copy(error = "Add a résumé in Profile before creating a cover letter.") }
                return
            }
            snapshot.candidateName.isBlank() -> {
                _state.update { it.copy(error = "Add your name for the closing remark.") }
                return
            }
            snapshot.includePortfolio && snapshot.selectedPortfolioLink == null -> {
                _state.update { it.copy(error = "Select a saved portfolio link or turn off portfolio inclusion.") }
                return
            }
            snapshot.jobPosting.isBlank() || snapshot.selectedModel.isBlank() -> {
                _state.update { it.copy(error = "Add a job posting and select a model.") }
                return
            }
        }

        viewModelScope.launch {
            _state.update { it.copy(isGenerating = true, output = "", error = null, savedMessage = null) }
            var completed = false
            runCatching {
                aiRepository.generate(
                    model = snapshot.selectedModel,
                    reasoningLevel = snapshot.selectedReasoningLevel,
                    instructions = COVER_LETTER_INSTRUCTIONS,
                    input = buildPrompt(snapshot, resume),
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Delta -> _state.update { it.copy(output = it.output + event.text) }
                        AiStreamEvent.Completed -> completed = true
                    }
                }
                check(completed)
                val normalizedLetter = normalizeCoverLetter(
                    value = _state.value.output,
                    candidateName = snapshot.candidateName,
                )
                _state.update { it.copy(output = normalizedLetter) }
                historyRepository.save(
                    GeneratedContentEntity(
                        type = GeneratedContentType.COVER_LETTER,
                        title = listOf("Cover letter", snapshot.jobTitle.trim())
                            .filter(String::isNotBlank)
                            .joinToString(" · "),
                        company = snapshot.companyName.trim(),
                        jobTitle = snapshot.jobTitle.trim(),
                        jobPosting = snapshot.jobPosting.trim(),
                        content = normalizedLetter,
                        model = snapshot.selectedModel,
                    )
                )
            }.onSuccess {
                _state.update { it.copy(isGenerating = false, savedMessage = "Saved to generated history") }
            }.onFailure { error ->
                _state.update { it.copy(isGenerating = false, error = error.message ?: "Generation failed.") }
            }
        }
    }

    private fun buildPrompt(state: AiAgentUiState, resume: ResumeEntity): String = buildString {
        appendLine("Target job title: ${state.jobTitle.ifBlank { "Use the title from the posting" }}")
        appendLine("Target company: ${state.companyName.ifBlank { "Use the company from the posting" }}")
        appendLine("Candidate name for the closing: ${state.candidateName.trim()}")
        if (state.includePortfolio) {
            appendLine("Include this exact portfolio link naturally in the letter body: ${state.selectedPortfolioLink?.content.orEmpty()}")
        } else {
            appendLine("Do not include a portfolio link.")
        }
        appendLine("Job posting:")
        appendLine(state.jobPosting.trim())
        appendLine("\nCandidate résumé (${resume.name}):")
        appendLine(resume.extractedText)
    }

    private companion object {
        const val COVER_LETTER_INSTRUCTIONS = """You are an expert cover-letter writer. Return only the finished cover letter in plain text. The first line must be exactly "Dear Hiring Manager,". Do not include a sender address block, contact-information block, date, recipient address, subject line, or document title. Use the target company naturally in the letter body when supplied. Match the candidate's supplied résumé to the job posting without inventing experience or achievements. Include the supplied portfolio URL naturally in the body only when explicitly requested. Keep the letter concise and specific, under 400 words. End with exactly "Sincerely," followed on the next line by the supplied candidate name."""
    }
}

internal fun normalizeCoverLetter(value: String, candidateName: String): String {
    val greeting = "Dear Hiring Manager,"
    val closing = "Sincerely,"
    val trimmed = value.trim()
    val greetingIndex = trimmed.indexOf(greeting, ignoreCase = true)
    val fromGreeting = if (greetingIndex >= 0) trimmed.substring(greetingIndex) else "$greeting\n\n$trimmed"
    val closingIndex = fromGreeting.lastIndexOf(closing, ignoreCase = true)
    val throughClosing = if (closingIndex >= 0) {
        fromGreeting.substring(0, closingIndex).trimEnd() + "\n\n$closing"
    } else {
        fromGreeting.trimEnd() + "\n\n$closing"
    }
    return throughClosing.replaceFirst(Regex("(?i)^Dear Hiring Manager,"), greeting) +
        "\n${candidateName.trim()}"
}

internal fun String.extractCandidateName(): String? = lineSequence()
    .map(String::trim)
    .filter(String::isNotBlank)
    .take(8)
    .firstOrNull { line ->
        val words = line.split(Regex("\\s+")).filter(String::isNotBlank)
        words.size in 2..5 &&
            line.none(Char::isDigit) &&
            '@' !in line &&
            "://" !in line &&
            words.all { word -> word.any(Char::isLetter) }
    }

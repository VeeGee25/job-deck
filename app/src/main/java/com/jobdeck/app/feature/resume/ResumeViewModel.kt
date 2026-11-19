package com.jobdeck.app.feature.resume

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobdeck.app.core.data.ResumeRepository
import com.jobdeck.app.core.database.ResumeEntity
import com.jobdeck.app.core.document.ResumeTextExtractor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ResumeImportState(
    val isImporting: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)

@HiltViewModel
class ResumeViewModel @Inject constructor(
    private val repository: ResumeRepository,
    private val textExtractor: ResumeTextExtractor,
) : ViewModel() {
    val resumes: StateFlow<List<ResumeEntity>> = repository.observeResumes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _importState = MutableStateFlow(ResumeImportState())
    val importState = _importState.asStateFlow()

    fun import(uri: Uri, displayName: String, mimeType: String) {
        viewModelScope.launch {
            _importState.value = ResumeImportState(isImporting = true)
            runCatching { textExtractor.extract(uri, mimeType) }
                .onSuccess { text ->
                    repository.add(
                        name = displayName.substringBeforeLast('.').ifBlank { "Imported résumé" },
                        uri = uri.toString(),
                        mimeType = mimeType,
                        text = text,
                    )
                    _importState.value = ResumeImportState(message = "Résumé imported and ready to review")
                }
                .onFailure { error ->
                    _importState.value = ResumeImportState(
                        message = error.message ?: "This résumé could not be read.",
                        isError = true,
                    )
                }
        }
    }

    fun save(resume: ResumeEntity) {
        viewModelScope.launch {
            if (resume.id == 0L) {
                repository.add(resume.name.trim(), "", "text/plain", resume.extractedText.trim())
            } else {
                repository.update(resume.copy(name = resume.name.trim(), extractedText = resume.extractedText.trim()))
            }
            _importState.value = ResumeImportState(message = "Résumé saved")
        }
    }

    fun delete(resume: ResumeEntity) {
        viewModelScope.launch {
            repository.delete(resume)
            _importState.value = ResumeImportState(message = "Résumé deleted")
        }
    }

    fun makeDefault(id: Long) {
        viewModelScope.launch {
            repository.makeDefault(id)
            _importState.value = ResumeImportState(message = "Default résumé updated")
        }
    }

    fun messageShown() {
        _importState.value = _importState.value.copy(message = null, isError = false)
    }
}

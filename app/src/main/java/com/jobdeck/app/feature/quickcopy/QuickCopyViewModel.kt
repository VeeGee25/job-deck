package com.jobdeck.app.feature.quickcopy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobdeck.app.core.data.QuickCopyRepository
import com.jobdeck.app.core.database.QuickCopyEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuickCopyDraft(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val category: String = "General",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QuickCopyViewModel @Inject constructor(
    private val repository: QuickCopyRepository,
) : ViewModel() {
    val query = MutableStateFlow("")

    val entries: StateFlow<List<QuickCopyEntity>> = query
        .flatMapLatest(repository::observeEntries)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) { query.value = value }

    fun save(draft: QuickCopyDraft) {
        if (draft.title.isBlank() || draft.content.isBlank()) return
        viewModelScope.launch {
            repository.save(
                QuickCopyEntity(
                    id = draft.id,
                    title = draft.title.trim(),
                    content = draft.content.trim(),
                    category = draft.category.trim().ifBlank { "General" },
                    isFavorite = draft.isFavorite,
                    createdAt = draft.createdAt,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun toggleFavorite(entry: QuickCopyEntity) {
        viewModelScope.launch {
            repository.save(entry.copy(isFavorite = !entry.isFavorite, updatedAt = System.currentTimeMillis()))
        }
    }

    fun delete(entry: QuickCopyEntity) {
        viewModelScope.launch { repository.delete(entry) }
    }
}

fun QuickCopyEntity.toDraft() = QuickCopyDraft(
    id = id,
    title = title,
    content = content,
    category = category,
    isFavorite = isFavorite,
    createdAt = createdAt,
)

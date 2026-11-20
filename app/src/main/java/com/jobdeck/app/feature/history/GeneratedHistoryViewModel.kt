package com.jobdeck.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobdeck.app.core.data.GeneratedContentRepository
import com.jobdeck.app.core.database.GeneratedContentEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class GeneratedHistoryViewModel @Inject constructor(
    private val repository: GeneratedContentRepository,
) : ViewModel() {
    val query = MutableStateFlow("")
    val items: StateFlow<List<GeneratedContentEntity>> = query
        .debounce(200)
        .flatMapLatest(repository::observeAll)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) { query.value = value }
    fun toggleFavorite(item: GeneratedContentEntity) = viewModelScope.launch {
        repository.update(item.copy(isFavorite = !item.isFavorite))
    }
    fun delete(item: GeneratedContentEntity) = viewModelScope.launch { repository.delete(item) }
}

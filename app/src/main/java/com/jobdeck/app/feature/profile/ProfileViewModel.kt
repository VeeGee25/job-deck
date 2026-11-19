package com.jobdeck.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobdeck.app.core.data.PrivacyPreferences
import com.jobdeck.app.core.data.ProfileRepository
import com.jobdeck.app.core.data.QuickCopyRepository
import com.jobdeck.app.core.data.SettingsRepository
import com.jobdeck.app.core.database.ProfileEntity
import com.jobdeck.app.core.database.QuickCopyEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val quickCopyRepository: QuickCopyRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val profile = profileRepository.observeProfile()
        .map { it ?: ProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileEntity())

    val privacy = settingsRepository.privacyPreferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PrivacyPreferences(),
    )

    fun save(profile: ProfileEntity) {
        viewModelScope.launch {
            profileRepository.save(profile.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun setAllowProfileForAi(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAllowProfileForAi(enabled) }
    }

    fun setAllowResumeForAi(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAllowResumeForAi(enabled) }
    }

    fun addContactToQuickCopy(profile: ProfileEntity) {
        val content = listOfNotNull(
            profile.fullName.takeIf(String::isNotBlank),
            profile.email.takeIf(String::isNotBlank),
            profile.phone.takeIf(String::isNotBlank),
            profile.location.takeIf(String::isNotBlank),
            profile.linkedInUrl.takeIf(String::isNotBlank),
            profile.portfolioUrl.takeIf(String::isNotBlank),
        ).joinToString("\n")
        if (content.isBlank()) return
        viewModelScope.launch {
            quickCopyRepository.save(
                QuickCopyEntity(
                    title = "Contact information",
                    content = content,
                    category = "Profile",
                    isFavorite = true,
                )
            )
        }
    }
}

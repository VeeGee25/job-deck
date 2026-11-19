package com.jobdeck.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jobdeck.app.core.database.ProfileEntity
import com.jobdeck.app.ui.MainViewModel
import com.jobdeck.app.ui.components.PilotBottomSheet
import com.jobdeck.app.ui.components.PilotCard
import com.jobdeck.app.ui.components.PilotInput
import com.jobdeck.app.ui.components.PilotPrimaryButton
import kotlinx.coroutines.launch

@Composable
fun ProfileRoute(
    onOpenResumes: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val privacy by viewModel.privacy.collectAsStateWithLifecycle()
    val darkTheme by mainViewModel.darkTheme.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showEditor by remember { mutableStateOf(false) }

    androidx.compose.material3.Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Text("Profile & settings", style = MaterialTheme.typography.headlineLarge)
                Text("Your private application source of truth.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                ProfileSummaryCard(profile = profile, onEdit = { showEditor = true })
            }
            item {
                PilotCard(onClick = onOpenResumes, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text("Résumé library", style = MaterialTheme.typography.titleMedium)
                            Text("Import, review, and choose a default", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                PilotCard(
                    onClick = {
                        viewModel.addContactToQuickCopy(profile)
                        scope.launch { snackbarHostState.showSnackbar("Contact details added to Quick Copy") }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ContentCopy, null, tint = MaterialTheme.colorScheme.secondary)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text("Create contact shortcut", style = MaterialTheme.typography.titleMedium)
                            Text("Add available profile details to Quick Copy", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                SettingsCard(
                    darkTheme = darkTheme,
                    allowProfileForAi = privacy.allowProfileForAi,
                    allowResumeForAi = privacy.allowResumeForAi,
                    onDarkThemeChange = mainViewModel::setDarkTheme,
                    onProfilePrivacyChange = viewModel::setAllowProfileForAi,
                    onResumePrivacyChange = viewModel::setAllowResumeForAi,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showEditor) {
        ProfileEditorSheet(
            initial = profile,
            onDismiss = { showEditor = false },
            onSave = {
                viewModel.save(it)
                showEditor = false
                scope.launch { snackbarHostState.showSnackbar("Profile saved") }
            },
        )
    }
}

@Composable
private fun ProfileSummaryCard(profile: ProfileEntity, onEdit: () -> Unit) {
    val fields = listOf(profile.fullName, profile.email, profile.phone, profile.headline, profile.summary, profile.skills)
    val completion = fields.count { it.isNotBlank() } / fields.size.toFloat()
    PilotCard(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(profile.fullName.ifBlank { "Complete your profile" }, style = MaterialTheme.typography.titleMedium)
                    Text(profile.headline.ifBlank { "Add your professional details" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Edit profile") }
            }
            LinearProgressIndicator(progress = { completion }, modifier = Modifier.fillMaxWidth())
            Text("${(completion * 100).toInt()}% complete", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SettingsCard(
    darkTheme: Boolean,
    allowProfileForAi: Boolean,
    allowResumeForAi: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onProfilePrivacyChange: (Boolean) -> Unit,
    onResumePrivacyChange: (Boolean) -> Unit,
) {
    PilotCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Security, null, tint = MaterialTheme.colorScheme.primary)
                Text("Preferences & privacy", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
            }
            SettingSwitch("Dark theme", "Saved on this device", darkTheme, onDarkThemeChange)
            SettingSwitch(
                "Allow profile for future AI",
                "Permission only; no AI connection exists yet",
                allowProfileForAi,
                onProfilePrivacyChange,
            )
            SettingSwitch(
                "Allow default résumé for future AI",
                "You can revoke this before Phase 3",
                allowResumeForAi,
                onResumePrivacyChange,
            )
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ProfileEditorSheet(
    initial: ProfileEntity,
    onDismiss: () -> Unit,
    onSave: (ProfileEntity) -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }
    PilotBottomSheet(onDismiss = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Professional profile", style = MaterialTheme.typography.headlineSmall)
                Text("Stored only on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { PilotInput(value.fullName, { value = value.copy(fullName = it) }, "Full name") }
            item { PilotInput(value.email, { value = value.copy(email = it) }, "Email") }
            item { PilotInput(value.phone, { value = value.copy(phone = it) }, "Phone") }
            item { PilotInput(value.location, { value = value.copy(location = it) }, "Location") }
            item { PilotInput(value.headline, { value = value.copy(headline = it) }, "Professional headline") }
            item { PilotInput(value.summary, { value = value.copy(summary = it) }, "Professional summary", singleLine = false, minLines = 4) }
            item { PilotInput(value.skills, { value = value.copy(skills = it) }, "Skills", singleLine = false, minLines = 3) }
            item { PilotInput(value.experience, { value = value.copy(experience = it) }, "Experience", singleLine = false, minLines = 5) }
            item { PilotInput(value.education, { value = value.copy(education = it) }, "Education", singleLine = false, minLines = 3) }
            item { PilotInput(value.linkedInUrl, { value = value.copy(linkedInUrl = it) }, "LinkedIn URL") }
            item { PilotInput(value.portfolioUrl, { value = value.copy(portfolioUrl = it) }, "Portfolio URL") }
            item {
                PilotPrimaryButton(
                    text = "Save profile",
                    onClick = { onSave(value) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = value.fullName.isNotBlank(),
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

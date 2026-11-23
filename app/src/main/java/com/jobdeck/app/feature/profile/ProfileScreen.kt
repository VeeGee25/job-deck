package com.jobdeck.app.feature.profile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jobdeck.app.ui.MainViewModel
import com.jobdeck.app.ui.components.PilotCard
import com.jobdeck.app.ui.components.PilotPrimaryButton
import kotlinx.coroutines.flow.collectLatest

@Composable
fun ProfileRoute(
    onOpenResumes: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val darkTheme by mainViewModel.darkTheme.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is ProfileEffect.OpenBrowser -> runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)))
                }.onFailure {
                    viewModel.cancelSignIn()
                    snackbar.showSnackbar("No browser is available to complete sign-in.")
                }
            }
        }
    }

    androidx.compose.material3.Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Text("Profile", style = MaterialTheme.typography.headlineLarge)
                Text("Manage your ChatGPT connection, résumé, and preferences.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                ChatGptAccountCard(
                    state = state,
                    onSignIn = viewModel::signIn,
                    onCancel = viewModel::cancelSignIn,
                    onSignOut = viewModel::signOut,
                )
            }
            item {
                PilotCard(onClick = onOpenResumes, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text("Résumé library", style = MaterialTheme.typography.titleMedium)
                            Text("The default résumé is used automatically for cover letters", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                PilotCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Security, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Preferences", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Dark theme", style = MaterialTheme.typography.bodyLarge)
                                Text("Saved on this device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = darkTheme, onCheckedChange = mainViewModel::setDarkTheme)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ChatGptAccountCard(
    state: ProfileUiState,
    onSignIn: () -> Unit,
    onCancel: () -> Unit,
    onSignOut: () -> Unit,
) {
    PilotCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.AccountCircle, null, tint = MaterialTheme.colorScheme.primary)
            if (state.session == null) {
                Text("ChatGPT account", style = MaterialTheme.typography.titleLarge)
                Text("Connect your account to create cover letters with your ChatGPT plan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.isSigningIn) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.height(24.dp), strokeWidth = 2.dp)
                        Text("Waiting for the browser callback…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                PilotPrimaryButton(
                    text = if (state.isSigningIn) "Cancel sign-in" else if (state.error == null) "Continue with ChatGPT" else "Try again",
                    onClick = if (state.isSigningIn) onCancel else onSignIn,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text("ChatGPT connected", style = MaterialTheme.typography.titleLarge)
                Text(
                    state.session.displayName ?: state.session.email ?: "Active account",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.session.email?.takeIf { it != state.session.displayName }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onSignOut) { Text("Sign out") }
            }
        }
    }
}

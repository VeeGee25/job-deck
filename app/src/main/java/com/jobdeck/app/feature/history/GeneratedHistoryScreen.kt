package com.jobdeck.app.feature.history

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jobdeck.app.core.database.GeneratedContentEntity
import com.jobdeck.app.ui.components.PilotCard
import com.jobdeck.app.ui.components.PilotInput
import com.jobdeck.app.ui.components.glassSurface
import kotlinx.coroutines.launch

@Composable
fun GeneratedHistoryRoute(
    onBack: () -> Unit,
    viewModel: GeneratedHistoryViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    GeneratedHistoryScreen(
        items = items,
        query = query,
        onQueryChange = viewModel::setQuery,
        onBack = onBack,
        onFavorite = viewModel::toggleFavorite,
        onDelete = viewModel::delete,
        onCopy = { item ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(item.title, item.content))
            scope.launch { snackbar.showSnackbar("${item.title} copied") }
        },
        snackbar = snackbar,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneratedHistoryScreen(
    items: List<GeneratedContentEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onFavorite: (GeneratedContentEntity) -> Unit,
    onDelete: (GeneratedContentEntity) -> Unit,
    onCopy: (GeneratedContentEntity) -> Unit,
    snackbar: SnackbarHostState,
) {
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                modifier = Modifier.glassSurface(RectangleShape, intensity = 0.68f),
                title = { Text("Cover letter history") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.36f),
                ),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            PilotInput(query, onQueryChange, "Search history", leadingIcon = Icons.Outlined.Search)
            Spacer(Modifier.height(14.dp))
            if (items.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 64.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.primary)
                    Text(if (query.isBlank()) "No cover letters yet" else "No matching cover letters", style = MaterialTheme.typography.titleLarge)
                    Text("Completed cover letters are saved locally.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(items, key = { it.id }) { item ->
                        HistoryCard(item, { onCopy(item) }, { onFavorite(item) }, { onDelete(item) })
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    item: GeneratedContentEntity,
    onCopy: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    PilotCard(onClick = onCopy, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text("Cover letter", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onFavorite) {
                    Icon(if (item.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder, "Favorite")
                }
                IconButton(onClick = onCopy) { Icon(Icons.Outlined.ContentCopy, "Copy") }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Delete") }
            }
            Text(item.content, maxLines = 4, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(item.model, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

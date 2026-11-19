package com.jobdeck.app.feature.quickcopy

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jobdeck.app.core.database.QuickCopyEntity
import com.jobdeck.app.ui.components.PilotBottomSheet
import com.jobdeck.app.ui.components.PilotCard
import com.jobdeck.app.ui.components.PilotDialog
import com.jobdeck.app.ui.components.PilotInput
import com.jobdeck.app.ui.components.PilotPrimaryButton
import kotlinx.coroutines.launch

@Composable
fun QuickCopyRoute(viewModel: QuickCopyViewModel = hiltViewModel()) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editingDraft by remember { mutableStateOf<QuickCopyDraft?>(null) }
    var deletingEntry by remember { mutableStateOf<QuickCopyEntity?>(null) }

    QuickCopyScreen(
        entries = entries,
        query = query,
        onQueryChange = viewModel::setQuery,
        onAdd = { editingDraft = QuickCopyDraft() },
        onEdit = { editingDraft = it.toDraft() },
        onFavorite = viewModel::toggleFavorite,
        onDelete = { deletingEntry = it },
        onCopy = { entry ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(entry.title, entry.content))
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("${entry.title} copied")
            }
        },
        snackbarHostState = snackbarHostState,
    )

    editingDraft?.let { initial ->
        QuickCopyEditorSheet(
            initial = initial,
            onDismiss = { editingDraft = null },
            onSave = {
                viewModel.save(it)
                editingDraft = null
            },
        )
    }

    deletingEntry?.let { entry ->
        PilotDialog(
            title = "Delete ${entry.title}?",
            message = "This Quick Copy entry will be permanently removed from this device.",
            confirmText = "Delete",
            onConfirm = {
                viewModel.delete(entry)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null },
        )
    }
}

@Composable
private fun QuickCopyScreen(
    entries: List<QuickCopyEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (QuickCopyEntity) -> Unit,
    onFavorite: (QuickCopyEntity) -> Unit,
    onDelete: (QuickCopyEntity) -> Unit,
    onCopy: (QuickCopyEntity) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("New entry") },
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(20.dp))
            Text("Quick Copy", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Tap any card to copy its content instantly.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            PilotInput(
                value = query,
                onValueChange = onQueryChange,
                label = "Search entries",
                leadingIcon = Icons.Outlined.Search,
            )
            Spacer(Modifier.height(14.dp))
            if (entries.isEmpty()) {
                EmptyQuickCopy(hasQuery = query.isNotBlank(), onAdd = onAdd)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        QuickCopyCard(
                            entry = entry,
                            onCopy = { onCopy(entry) },
                            onEdit = { onEdit(entry) },
                            onFavorite = { onFavorite(entry) },
                            onDelete = { onDelete(entry) },
                        )
                    }
                    item { Spacer(Modifier.height(90.dp)) }
                }
            }
        }
    }
}

@Composable
private fun QuickCopyCard(
    entry: QuickCopyEntity,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    PilotCard(onClick = onCopy, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.ContentCopy, null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    if (entry.isFavorite) {
                        Icon(Icons.Filled.Star, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Text(
                    entry.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(entry.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onFavorite) {
                Icon(if (entry.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder, "Favorite")
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Edit") }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Delete") }
        }
    }
}

@Composable
private fun EmptyQuickCopy(hasQuery: Boolean, onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.ContentCopy, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(if (hasQuery) "No matching entries" else "Build your shortcut library", style = MaterialTheme.typography.titleMedium)
        Text(
            if (hasQuery) "Try a different title, category, or phrase."
            else "Save emails, links, and answers you use often.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!hasQuery) TextButton(onClick = onAdd) { Text("Create your first entry") }
    }
}

@Composable
private fun QuickCopyEditorSheet(
    initial: QuickCopyDraft,
    onDismiss: () -> Unit,
    onSave: (QuickCopyDraft) -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    val isValid = draft.title.isNotBlank() && draft.content.isNotBlank()

    PilotBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (initial.id == 0L) "New Quick Copy" else "Edit Quick Copy", style = MaterialTheme.typography.headlineSmall)
            Text("Make important application details available in one tap.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider()
            PilotInput(draft.title, { draft = draft.copy(title = it) }, "Title")
            PilotInput(
                value = draft.content,
                onValueChange = { draft = draft.copy(content = it) },
                label = "Text content",
                singleLine = false,
                minLines = 3,
            )
            PilotInput(draft.category, { draft = draft.copy(category = it) }, "Category")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("General", "Profile", "Contact", "Application", "Links").forEach { category ->
                    FilterChip(
                        selected = draft.category == category,
                        onClick = { draft = draft.copy(category = category) },
                        label = { Text(category) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Favorite", style = MaterialTheme.typography.titleMedium)
                    Text("Keep this entry at the top", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { draft = draft.copy(isFavorite = !draft.isFavorite) }) {
                    Icon(
                        if (draft.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        "Toggle favorite",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            PilotPrimaryButton(
                text = if (initial.id == 0L) "Create entry" else "Save changes",
                onClick = { onSave(draft) },
                modifier = Modifier.fillMaxWidth(),
                enabled = isValid,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

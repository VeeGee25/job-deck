package com.jobdeck.app.feature.resume

import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jobdeck.app.core.database.ResumeEntity
import com.jobdeck.app.ui.components.PilotBottomSheet
import com.jobdeck.app.ui.components.PilotCard
import com.jobdeck.app.ui.components.PilotDialog
import com.jobdeck.app.ui.components.PilotInput
import com.jobdeck.app.ui.components.PilotPrimaryButton

@Composable
fun ResumeRoute(
    onBack: () -> Unit,
    viewModel: ResumeViewModel = hiltViewModel(),
) {
    val resumes by viewModel.resumes.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<ResumeEntity?>(null) }
    var deleting by remember { mutableStateOf<ResumeEntity?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val mimeType = context.contentResolver.getType(it).orEmpty().ifBlank { inferMimeType(it) }
            viewModel.import(it, context.displayName(it), mimeType)
        }
    }

    LaunchedEffect(importState.message) {
        importState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { picker.launch(arrayOf("application/pdf", "image/*", "text/plain")) },
                icon = { Icon(Icons.Outlined.FileOpen, null) },
                text = { Text("Import") },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
                Column(Modifier.padding(vertical = 20.dp)) {
                    Text("Résumé library", style = MaterialTheme.typography.headlineLarge)
                    Text("Private, editable, and stored locally", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (importState.isImporting) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Column {
                        Text("Reading your résumé…", style = MaterialTheme.typography.titleMedium)
                        Text("PDF pages are processed on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (resumes.isEmpty() && !importState.isImporting) {
                EmptyResumeState(
                    onImport = { picker.launch(arrayOf("application/pdf", "image/*", "text/plain")) },
                    onManual = { editing = blankResume() },
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { editing = blankResume() }) {
                                Icon(Icons.Filled.Add, null)
                                Text("Create manually")
                            }
                        }
                    }
                    items(resumes, key = { it.id }) { resume ->
                        ResumeCard(
                            resume = resume,
                            onEdit = { editing = resume },
                            onDelete = { deleting = resume },
                            onMakeDefault = { viewModel.makeDefault(resume.id) },
                        )
                    }
                    item { Spacer(Modifier.height(90.dp)) }
                }
            }
        }
    }

    editing?.let { resume ->
        ResumeEditorSheet(
            initial = resume,
            onDismiss = { editing = null },
            onSave = {
                viewModel.save(it)
                editing = null
            },
        )
    }
    deleting?.let { resume ->
        PilotDialog(
            title = "Delete ${resume.name}?",
            message = "The extracted résumé text will be removed from this device.",
            confirmText = "Delete",
            onConfirm = {
                viewModel.delete(resume)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun ResumeCard(
    resume: ResumeEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMakeDefault: () -> Unit,
) {
    PilotCard(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, top = 16.dp, end = 6.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(resume.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    resume.extractedText.replace('\n', ' '),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (resume.isDefault) Text("Default résumé", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onMakeDefault, enabled = !resume.isDefault) {
                Icon(
                    if (resume.isDefault) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    if (resume.isDefault) "Default résumé" else "Make default",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Edit") }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Delete") }
        }
    }
}

@Composable
private fun EmptyResumeState(onImport: () -> Unit, onManual: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
            Text("Add your first résumé", style = MaterialTheme.typography.headlineSmall)
            Text("Import a PDF, image, or text file and review the extracted content.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            PilotPrimaryButton("Choose document", onImport)
            TextButton(onClick = onManual) { Text("Create manually") }
        }
    }
}

@Composable
private fun ResumeEditorSheet(
    initial: ResumeEntity,
    onDismiss: () -> Unit,
    onSave: (ResumeEntity) -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }
    PilotBottomSheet(onDismiss = onDismiss) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (initial.id == 0L) "New résumé" else "Review résumé", style = MaterialTheme.typography.headlineSmall)
            Text("Correct extraction errors before using this content later.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            PilotInput(value.name, { value = value.copy(name = it) }, "Résumé name")
            PilotInput(
                value.extractedText,
                { value = value.copy(extractedText = it) },
                "Résumé text",
                singleLine = false,
                minLines = 10,
            )
            PilotPrimaryButton(
                text = "Save résumé",
                onClick = { onSave(value) },
                modifier = Modifier.fillMaxWidth(),
                enabled = value.name.isNotBlank() && value.extractedText.isNotBlank(),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun blankResume() = ResumeEntity(name = "", extractedText = "")

private fun android.content.Context.displayName(uri: Uri): String {
    val cursor: Cursor? = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
    return cursor?.use {
        if (it.moveToFirst()) it.getString(0) else null
    } ?: "Imported résumé"
}

private fun inferMimeType(uri: Uri): String = when (uri.toString().substringAfterLast('.').lowercase()) {
    "pdf" -> "application/pdf"
    "txt" -> "text/plain"
    "png" -> "image/png"
    else -> "image/jpeg"
}

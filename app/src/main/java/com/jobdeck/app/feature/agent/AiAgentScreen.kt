package com.jobdeck.app.feature.agent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jobdeck.app.R
import com.jobdeck.app.core.ai.ReasoningLevel
import com.jobdeck.app.ui.components.PilotCard
import com.jobdeck.app.ui.components.PilotInput
import com.jobdeck.app.ui.components.PilotPrimaryButton
import com.jobdeck.app.ui.components.glassSurface
import kotlinx.coroutines.launch

@Composable
fun AiAgentRoute(
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLinks: () -> Unit,
    viewModel: AiAgentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.savedMessage) {
        state.savedMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    AiAgentScreen(
        state = state,
        onJobTitleChange = viewModel::setJobTitle,
        onCompanyNameChange = viewModel::setCompanyName,
        onCandidateNameChange = viewModel::setCandidateName,
        onJobPostingChange = viewModel::setJobPosting,
        onIncludePortfolioChange = viewModel::setIncludePortfolio,
        onSelectModel = viewModel::selectModel,
        onSelectReasoningLevel = viewModel::selectReasoningLevel,
        onGenerate = viewModel::generate,
        onNewCoverLetter = viewModel::startNewCoverLetter,
        onOpenHistory = onOpenHistory,
        onOpenProfile = onOpenProfile,
        onOpenLinks = onOpenLinks,
        onCopy = { text ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Job Deck cover letter", text))
            scope.launch { snackbar.showSnackbar("Cover letter copied") }
        },
        snackbar = snackbar,
    )
}

@Composable
private fun AiAgentScreen(
    state: AiAgentUiState,
    onJobTitleChange: (String) -> Unit,
    onCompanyNameChange: (String) -> Unit,
    onCandidateNameChange: (String) -> Unit,
    onJobPostingChange: (String) -> Unit,
    onIncludePortfolioChange: (Boolean) -> Unit,
    onSelectModel: (String) -> Unit,
    onSelectReasoningLevel: (ReasoningLevel) -> Unit,
    onGenerate: () -> Unit,
    onNewCoverLetter: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLinks: () -> Unit,
    onCopy: (String) -> Unit,
    snackbar: SnackbarHostState,
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { JobDeckHeader() },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewCoverLetter) {
                Icon(Icons.Filled.Add, contentDescription = "New cover letter")
            }
        },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Cover Letter", style = MaterialTheme.typography.headlineLarge)
                    Text("Create a résumé-grounded letter for a job posting.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onOpenHistory) { Icon(Icons.Outlined.History, "Generated history") }
            }

            if (state.session == null) {
                PilotCard(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Connect ChatGPT in Profile", style = MaterialTheme.typography.titleLarge)
                        Text("Account connection and sign-out controls are available from the Profile tab.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        PilotPrimaryButton("Open Profile", onOpenProfile, Modifier.fillMaxWidth())
                    }
                }
            } else {
                if (state.resumes.isEmpty()) {
                    PilotCard(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Add a résumé first", style = MaterialTheme.typography.titleLarge)
                            Text("Your default résumé is automatically used as the basis for every cover letter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            PilotPrimaryButton("Open Profile", onOpenProfile, Modifier.fillMaxWidth())
                        }
                    }
                }
                PilotInput(state.jobTitle, onJobTitleChange, "Job title")
                PilotInput(state.companyName, onCompanyNameChange, "Company name")
                PilotInput(state.candidateName, onCandidateNameChange, "Your name (closing)")
                PilotInput(
                    value = state.jobPosting,
                    onValueChange = onJobPostingChange,
                    label = "Job description and requirements",
                    singleLine = false,
                    minLines = 8,
                )
                Text(
                    "Paste the full posting or a public job-posting link. Links are opened through ChatGPT web search when you create the letter.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                PilotCard(onClick = { onIncludePortfolioChange(!state.includePortfolio) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Include portfolio link", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Add your portfolio naturally within the letter body.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.includePortfolio,
                            onCheckedChange = onIncludePortfolioChange,
                        )
                    }
                }
                if (state.includePortfolio) {
                    PortfolioLinkPicker(
                        state = state,
                        onOpenLinks = onOpenLinks,
                    )
                }
                ModelPicker(state, onSelectModel)
                ReasoningPicker(state.selectedReasoningLevel, onSelectReasoningLevel)
                state.resumes.firstOrNull { it.isDefault }?.let {
                    Text("Using résumé: ${it.name}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                PilotPrimaryButton(
                    text = when (state.generationStage) {
                        GenerationStage.IDLE -> "Create cover letter"
                        GenerationStage.ANALYZING -> "Analyzing posting…"
                        GenerationStage.WRITING -> "Writing letter…"
                    },
                    onClick = onGenerate,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isGenerating &&
                        state.resumes.isNotEmpty() &&
                        state.candidateName.isNotBlank() &&
                        state.jobPosting.isNotBlank() &&
                        state.selectedModel.isNotBlank() &&
                        (!state.includePortfolio || state.portfolioLink != null),
                )
                if (state.isGenerating && state.output.isBlank()) GenerationProgress(state.generationStage)
                state.analysis?.let { RequirementsCard(it) }
                if (state.output.isNotBlank()) OutputCard(state.output, onCopy)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun JobDeckHeader() {
    Surface(
        modifier = Modifier.fillMaxWidth().glassSurface(
            shape = RectangleShape,
            intensity = 0.76f,
            preserveDarkBackdrop = true,
        ),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.job_deck_wordmark),
                contentDescription = "Job Deck",
                modifier = Modifier.width(216.dp).height(64.dp),
            )
        }
    }
}

@Composable
private fun PortfolioLinkPicker(
    state: AiAgentUiState,
    onOpenLinks: () -> Unit,
) {
    val portfolioLink = state.portfolioLink
    if (portfolioLink == null) {
        PilotCard(onClick = onOpenLinks, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Portfolio link not found", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Add a link titled Portfolio on the Links page to include it in cover letters.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PilotPrimaryButton("Open Links", onOpenLinks, Modifier.fillMaxWidth())
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Portfolio link", style = MaterialTheme.typography.labelLarge)
        PilotCard(onClick = onOpenLinks, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(portfolioLink.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    portfolioLink.content,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Text(
            "Fixed to the Portfolio item in your local Links library.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ModelPicker(state: AiAgentUiState, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Model", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(state.models.firstOrNull { it.slug == state.selectedModel }?.displayName ?: "Choose a model")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.models.forEach { model ->
                DropdownMenuItem(
                    text = { Text(model.displayName) },
                    onClick = { onSelect(model.slug); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ReasoningPicker(
    selected: ReasoningLevel,
    onSelect: (ReasoningLevel) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Reasoning level", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected.displayName)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ReasoningLevel.entries.forEach { level ->
                DropdownMenuItem(
                    text = { Text(level.displayName) },
                    onClick = {
                        onSelect(level)
                        expanded = false
                    },
                )
            }
        }
        Text(
            text = when (selected) {
                ReasoningLevel.AUTOMATIC -> "Uses the selected model's default."
                ReasoningLevel.LOW -> "Faster responses with lighter reasoning."
                ReasoningLevel.MEDIUM -> "Balances speed and reasoning depth."
                ReasoningLevel.HIGH -> "Deeper reasoning that may take longer."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun GenerationProgress(stage: GenerationStage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator()
        Text(
            text = when (stage) {
                GenerationStage.ANALYZING -> "Identifying the job requirements…"
                else -> "Aligning your letter with the requirements…"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RequirementsCard(analysis: JobAnalysis) {
    var expanded by rememberSaveable(analysis) { mutableStateOf(true) }
    PilotCard(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Job requirements", style = MaterialTheme.typography.titleLarge)
                    if (analysis.requiredCount > 0) {
                        Text(
                            "Your résumé covers ${analysis.requiredMatchedCount} of ${analysis.requiredCount} required qualifications",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Hide job requirements" else "Show job requirements",
                )
            }
            if (expanded) {
                if (analysis.summary.isNotBlank()) {
                    Text(analysis.summary, style = MaterialTheme.typography.bodyMedium)
                }
                RequirementCategory.entries.forEach { category ->
                    val items = analysis.requirements.filter { it.category == category }
                    if (items.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(category.label, style = MaterialTheme.typography.titleMedium)
                            items.forEach { RequirementRow(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequirementRow(requirement: JobRequirement) {
    val matchColor = when (requirement.match) {
        RequirementMatch.STRONG -> MaterialTheme.colorScheme.primary
        RequirementMatch.PARTIAL -> MaterialTheme.colorScheme.tertiary
        RequirementMatch.GAP -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(requirement.text, style = MaterialTheme.typography.bodyLarge)
        Text(requirement.match.label, color = matchColor, style = MaterialTheme.typography.labelLarge)
        if (requirement.evidence.isNotBlank() && requirement.match != RequirementMatch.GAP) {
            Text(
                requirement.evidence,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun OutputCard(output: String, onCopy: (String) -> Unit) {
    PilotCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cover letter", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { onCopy(output) }) { Icon(Icons.Outlined.ContentCopy, "Copy cover letter") }
            }
            Text(output, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

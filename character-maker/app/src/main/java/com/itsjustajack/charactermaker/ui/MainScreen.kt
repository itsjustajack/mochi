package com.itsjustajack.charactermaker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itsjustajack.charactermaker.AddedRepo
import com.itsjustajack.charactermaker.Character
import com.itsjustajack.charactermaker.Check
import com.itsjustajack.charactermaker.MainViewModel
import com.itsjustajack.charactermaker.Mode
import kotlinx.coroutines.launch

/** The six boxes of Janitor AI's Create a Character page, in page order. */
private fun boxes(c: Character) = listOf(
    "Name" to c.name,
    "Personality" to c.personality,
    "Scenario" to c.scenario,
    "First Message" to c.firstMessage,
    "Example Dialogs" to c.exampleDialogs,
    "Tags" to c.tags.joinToString(", "),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun MainScreen(vm: MainViewModel, onSave: (Character) -> Unit, snackbar: SnackbarHostState) {
    val s by vm.state.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    LaunchedEffect(s.character, s.mode) { if (s.character != null) list.animateScrollToItem(1) }

    Scaffold(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Character Maker", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().padding(pad).imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = s.prompt,
                        onValueChange = vm::onPromptChange,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).testTag("prompt"),
                        label = { Text("Describe your character") },
                        placeholder = { Text("A grumpy but loyal starship mechanic named Vex who slowly learns to trust the new crew member.") },
                        supportingText = {
                            Text(s.error ?: "One or two sentences. Or paste a character and tap Fix my character.")
                        },
                        isError = s.error != null,
                        minLines = 4,
                    )
                    Button(
                        onClick = { focus.clearFocus(); vm.make() },
                        enabled = !s.working,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("make"),
                    ) { Text("Make", style = MaterialTheme.typography.titleMedium) }
                    OutlinedButton(
                        onClick = { focus.clearFocus(); vm.fixMyCharacter() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fix"),
                    ) { Text("Fix my character") }
                    RepoSection(
                        link = s.repoLink, status = s.repoStatus, isError = s.repoError, cloning = s.cloning, repos = s.repos,
                        onLink = vm::onRepoLinkChange, onAdd = { focus.clearFocus(); vm.addRepo() }, onRemove = vm::removeRepo,
                    )
                }
            }
            val c = s.character
            if (c != null) {
                item {
                    Text(
                        if (s.mode == Mode.Fixed) "Fixed character" else "Your character",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 12.dp).testTag("result_title"),
                    )
                    Text(
                        "Each box matches a box on Janitor AI's Create a Character page. Tap Copy, then paste it there.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(boxes(c), key = { it.first }) { (label, text) ->
                    ResultBox(label, text) {
                        clipboard.setText(AnnotatedString(text))
                        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("Copied $label") }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { onSave(c) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save")) { Text("Save as file") }
                        if (s.mode == Mode.Made) {
                            OutlinedButton(onClick = { vm.make(newVersion = true) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("again")) { Text("Another version") }
                        }
                    }
                }
                if (c.repoNotes.isNotEmpty()) item { RepoNotes(c.repoNotes) }
                item { Checks(s.checks) }
                item {
                    TextButton(onClick = vm::clear, modifier = Modifier.testTag("start_over")) { Text("Start over") }
                }
            }
        }
    }
}

@Composable
private fun RepoSection(
    link: String, status: String?, isError: Boolean, cloning: Boolean, repos: List<AddedRepo>,
    onLink: (String) -> Unit, onAdd: () -> Unit, onRemove: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = link,
                onValueChange = onLink,
                modifier = Modifier.weight(1f).testTag("repo_link"),
                label = { Text("Paste GitHub repo link") },
                singleLine = true,
                enabled = !cloning,
            )
            FilledTonalButton(onClick = onAdd, enabled = !cloning, modifier = Modifier.heightIn(min = 56.dp).testTag("add_repo")) { Text("Add") }
        }
        if (status != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (cloning) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("repo_status"),
                )
            }
        }
        repos.forEach { r ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth().testTag("repo_row_${r.name}"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleSmall)
                        Text("${r.textFiles} text files", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onRemove(r.id) }, modifier = Modifier.heightIn(min = 48.dp).testTag("remove_${r.name}")) { Text("Remove") }
                }
            }
        }
    }
}

@Composable
private fun RepoNotes(notes: List<String>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().testTag("repo_notes"),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("From your repos", style = MaterialTheme.typography.titleMedium)
            notes.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun ResultBox(label: String, text: String, onCopy: () -> Unit) {
    val tag = label.lowercase().replace(' ', '_')
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().testTag("box_$tag"),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                FilledTonalButton(
                    onClick = onCopy,
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("copy_$tag"),
                ) { Text("Copy") }
            }
            SelectionContainer {
                Text(
                    text.ifBlank { "(empty)" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = if (label == "Personality") FontFamily.Monospace else FontFamily.Default),
                    color = if (text.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun Checks(checks: List<Check>) {
    val failed = checks.count { !it.ok }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (failed == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
        ),
        modifier = Modifier.fillMaxWidth().testTag("checks"),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (failed == 0) "Passes every check" else "$failed thing${if (failed == 1) "" else "s"} to fix by hand",
                style = MaterialTheme.typography.titleMedium,
            )
            checks.forEach { c ->
                Row {
                    Text(if (c.ok) "✓" else "✕", fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                    Column {
                        Text(c.label, style = MaterialTheme.typography.bodyMedium)
                        if (!c.ok) Text(c.fix, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    Spacer(Modifier.size(4.dp))
}

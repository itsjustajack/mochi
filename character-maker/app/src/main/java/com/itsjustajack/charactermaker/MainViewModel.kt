package com.itsjustajack.charactermaker

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Mode { None, Made, Fixed }

data class UiState(
    val prompt: String = "",
    val mode: Mode = Mode.None,
    val character: Character? = null,
    val checks: List<Check> = emptyList(),
    val error: String? = null,
    val variant: Int = 0,
    val working: Boolean = false,
    val repoLink: String = "",
    val repoStatus: String? = null,
    val repoError: Boolean = false,
    val cloning: Boolean = false,
    val repos: List<AddedRepo> = emptyList(),
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = RepoStore(app.filesDir)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { val list = withContext(Dispatchers.IO) { store.list() }; _state.update { it.copy(repos = list) } }
    }

    fun onPromptChange(text: String) = _state.update { it.copy(prompt = text, error = null) }
    fun onRepoLinkChange(text: String) = _state.update { it.copy(repoLink = text, repoStatus = null, repoError = false) }

    /** Reads every added repo again, first added first, so each Make and Fix uses them. */
    private suspend fun knowledge(): Knowledge = withContext(Dispatchers.IO) { Knowledge.learn(store.readAll()) }

    fun make(newVersion: Boolean = false) {
        val s = _state.value
        if (s.working) return
        val variant = if (newVersion) s.variant + 1 else 0
        if (s.prompt.trim().length < CharacterRules.MIN_PROMPT) { _state.update { it.copy(error = CharacterRules.tooShort) }; return }
        _state.update { it.copy(working = true) }
        viewModelScope.launch {
            val k = knowledge()
            val c = withContext(Dispatchers.Default) { CharacterRules.make(s.prompt, variant, k) }
            _state.update {
                if (c == null) it.copy(error = CharacterRules.tooShort, working = false)
                else it.copy(mode = Mode.Made, character = c, checks = CharacterRules.check(c, k), error = null, variant = variant, working = false)
            }
        }
    }

    fun fixMyCharacter() {
        val s = _state.value
        if (s.working) return
        if (s.prompt.trim().length < 20) { _state.update { it.copy(error = "Paste your character into the box first, then tap Fix my character.") }; return }
        _state.update { it.copy(working = true) }
        viewModelScope.launch {
            val k = knowledge()
            val fixed = withContext(Dispatchers.Default) { CharacterRules.fix(CharacterRules.parse(s.prompt), k) }
            _state.update { it.copy(mode = Mode.Fixed, character = fixed, checks = CharacterRules.check(fixed, k), error = null, working = false) }
        }
    }

    fun addRepo() {
        val link = _state.value.repoLink.trim()
        if (_state.value.cloning) return
        if (GitHubLink.parse(link) == null) { _state.update { it.copy(repoStatus = BAD_LINK, repoError = true) }; return }
        _state.update { it.copy(cloning = true, repoStatus = "Cloning...", repoError = false) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { store.add(link) } }
            result.exceptionOrNull()?.let { Log.w("CharacterMaker", "Clone failed for $link", it) }
            val list = withContext(Dispatchers.IO) { store.list() }
            _state.update {
                if (result.isSuccess) it.copy(cloning = false, repoStatus = "Added", repoLink = "", repos = list)
                else it.copy(cloning = false, repoStatus = BAD_LINK, repoError = true, repos = list)
            }
        }
    }

    fun removeRepo(id: String) {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { store.remove(id); store.list() }
            _state.update { it.copy(repos = list, repoStatus = null) }
        }
    }

    fun clear() = _state.update { UiState(repos = it.repos) }

    companion object {
        const val BAD_LINK = "That link did not work, check the link and try again."
    }
}

package com.itsjustajack.charactermaker

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Mode { None, Made, Fixed }

data class UiState(
    val prompt: String = "",
    val mode: Mode = Mode.None,
    val character: Character? = null,
    val checks: List<Check> = emptyList(),
    val error: String? = null,
    val variant: Int = 0,
)

class MainViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun onPromptChange(text: String) = _state.update { it.copy(prompt = text, error = null) }

    fun make(newVersion: Boolean = false) = _state.update { s ->
        val variant = if (newVersion) s.variant + 1 else 0
        val c = CharacterRules.make(s.prompt, variant)
            ?: return@update s.copy(error = CharacterRules.tooShort)
        s.copy(mode = Mode.Made, character = c, checks = CharacterRules.check(c), error = null, variant = variant)
    }

    fun fixMyCharacter() = _state.update { s ->
        if (s.prompt.trim().length < 20) return@update s.copy(error = "Paste your character into the box first, then tap Fix my character.")
        val fixed = CharacterRules.fix(CharacterRules.parse(s.prompt))
        s.copy(mode = Mode.Fixed, character = fixed, checks = CharacterRules.check(fixed), error = null)
    }

    fun clear() = _state.update { UiState() }
}

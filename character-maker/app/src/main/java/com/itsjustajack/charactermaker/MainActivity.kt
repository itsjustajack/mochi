package com.itsjustajack.charactermaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import com.itsjustajack.charactermaker.ui.CharacterMakerTheme
import com.itsjustajack.charactermaker.ui.MainScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val snackbar = SnackbarHostState()
    private var pending: Character? = null

    // The system "Save to" screen: the person picks where the file goes. No storage permission needed.
    private val saveFile = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val c = pending ?: return@registerForActivityResult
        pending = null
        val msg = if (uri == null) "Not saved" else runCatching {
            contentResolver.openOutputStream(uri)!!.use { it.write(CharacterRules.toCardV3(c).toByteArray()) }
            "Saved ${CharacterRules.fileName(c)}"
        }.getOrElse { "Could not save the file" }
        lifecycleScope.launch { snackbar.showSnackbar(msg) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            CharacterMakerTheme {
                MainScreen(vm, onSave = { c -> pending = c; saveFile.launch(CharacterRules.fileName(c)) }, snackbar = remember { snackbar })
            }
        }
    }
}

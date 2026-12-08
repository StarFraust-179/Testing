package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiCoPlayerEngine
import com.example.data.PlaybookRepository
import com.example.data.local.SovereignProfileStore
import com.example.diagnostics.DiagnosticsEngine
import com.example.ui.BrowserGameScreen
import com.example.ui.theme.GamePilotTheme
import com.example.viewmodel.GamePilotViewModel

private const val SOVEREIGN_LOCAL_ID = "local_pilot"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            GamePilotTheme {
                AppRootNavigation()
            }
        }
    }
}

@Composable
fun AppRootNavigation() {
    val vm: GamePilotViewModel = viewModel(
        key = SOVEREIGN_LOCAL_ID,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val ctx = app.applicationContext
                val repository = PlaybookRepository(ctx)
                val profileStore = SovereignProfileStore(ctx)
                val aiEngine = AiCoPlayerEngine(ctx)
                val diagnosticsEngine = DiagnosticsEngine(
                    appContext = ctx,
                    repository = repository,
                    aiEngine = aiEngine
                )
                GamePilotViewModel(
                    repository = repository,
                    profileStore = profileStore,
                    aiEngine = aiEngine,
                    diagnosticsEngine = diagnosticsEngine,
                    currentUserId = SOVEREIGN_LOCAL_ID
                )
            }
        }
    )
    BrowserGameScreen(viewModel = vm)
}

package io.github.caffelatte23.pacenote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import io.github.caffelatte23.pacenote.theme.PacenoteTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        val app = application as PacenoteApplication
        val repository = app.container.repository
        setContent {
            val loaded by repository.settings.values.collectAsStateWithLifecycle(null)
            val settings = loaded ?: return@setContent
            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) { app.scheduleReminders(keepPending = true) }
            }
            PacenoteTheme(settings.theme.palette, settings.autoNight) {
                val colors = LocalPacenoteColors.current
                val darkBarIcons = colors.bg.luminance() > colors.ink.luminance()
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = darkBarIcons
                        isAppearanceLightNavigationBars = darkBarIcons
                    }
                }
                CompositionLocalProvider(LocalSettings provides settings) { PacenoteApp() }
            }
        }
    }
}

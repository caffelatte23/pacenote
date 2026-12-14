package io.github.caffelatte23.pacenote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.PacenoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        setContent {
            PacenoteTheme {
                val colors = LocalPacenoteColors.current
                val darkBarIcons = colors.bg.luminance() > colors.ink.luminance()
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = darkBarIcons
                        isAppearanceLightNavigationBars = darkBarIcons
                    }
                }
                PacenoteApp()
            }
        }
    }
}

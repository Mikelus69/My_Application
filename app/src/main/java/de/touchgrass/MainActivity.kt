package de.touchgrass

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.touchgrass.recording.EXTRA_OPEN_TIMER
import de.touchgrass.ui.TouchGrassRoot
import de.touchgrass.ui.theme.TouchGrassTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var openTimer by mutableStateOf(false)

    // Die App gibt es nur auf Deutsch. Ohne das zeigen Bausteine von Material 3 wie der Kalender ihre eingebauten Texte und Datumsformate in der Sprache des Handys.
    // Die Maßsta bsleiste der Karte richtet sich nach Locale.getDefault() und zeigt sonst auf einem Handy mit der Region USA Meilen statt Kilometer.
    override fun attachBaseContext(newBase: Context) {
        Locale.setDefault(Locale.GERMANY)
        val german = Configuration(newBase.resources.configuration).apply { setLocale(Locale.GERMANY) }
        super.attachBaseContext(newBase.createConfigurationContext(german))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TouchGrassApp).container
        // Nach einer Drehung, einem Neustart des Prozesses oder beim Öffnen aus „Zuletzt verwendet“ kommt derselbe Intent noch einmal, dann nicht erneut zum Timer.
        if (savedInstanceState == null && (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0 && intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) openTimer = true
        setContent {
            TouchGrassTheme {
                TouchGrassRoot(container, openTimer, onTimerOpened = { openTimer = false })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) openTimer = true
    }

    override fun onResume() {
        super.onResume()
        (application as TouchGrassApp).container.restartRecording()
    }
}

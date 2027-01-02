package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.rememberSystemReduceMotion
import com.example.ui.navigation.PiFlixAppRoot
import com.example.widget.WidgetActions
import kotlinx.coroutines.flow.MutableStateFlow

data class WidgetDeepLink(
    val destination: String,
    val trackId: Int? = null,
    val nonce: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private val pendingWidgetLink = MutableStateFlow<WidgetDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()
        captureWidgetIntent(intent)
        val container = (application as PiFlixApplication).container
        setContent {
            val reduceMotion = rememberSystemReduceMotion()
            val deepLink by pendingWidgetLink.collectAsStateWithLifecycle()
            CompositionLocalProvider(
                LocalPerformanceTier provides container.deviceCapabilities.tier,
                LocalReduceMotion provides reduceMotion
            ) {
                PiFlixAppRoot(
                    container = container,
                    widgetDeepLink = deepLink,
                    onConsumeWidgetDeepLink = { pendingWidgetLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureWidgetIntent(intent)
    }

    private fun captureWidgetIntent(intent: Intent?) {
        val dest = intent?.getStringExtra(WidgetActions.EXTRA_DESTINATION) ?: return
        val trackId = intent.getIntExtra(WidgetActions.EXTRA_TRACK_ID, -1).takeIf { it > 0 }
        pendingWidgetLink.value = WidgetDeepLink(destination = dest, trackId = trackId)
        intent.removeExtra(WidgetActions.EXTRA_DESTINATION)
        intent.removeExtra(WidgetActions.EXTRA_TRACK_ID)
    }

    @Suppress("DEPRECATION")
    private fun enableHighRefreshRate() {
        runCatching {
            val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                windowManager.defaultDisplay
            }
            val currentMode = activeDisplay?.mode ?: return
            val bestMode = activeDisplay.supportedModes
                ?.filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                ?.maxByOrNull { it.refreshRate }
                ?: currentMode

            window.attributes = window.attributes.apply {
                preferredDisplayModeId = bestMode.modeId
                preferredRefreshRate = bestMode.refreshRate
            }
        }
    }
}

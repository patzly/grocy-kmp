package com.patrickzedler.grocy.apps.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.patrickzedler.grocy.core.wear.WearWidgetTarget
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    // What a widget asked to open, until the app opened it
    private val widgetTarget = MutableStateFlow<WearWidgetTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate, it swaps the starting theme for the app's
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        var isContentReady = false
        splashScreen.setKeepOnScreenCondition { !isContentReady }
        val graph = (application as WearApplication).graph
        // A recreated activity keeps its pages, the tap that started it was handled
        if (savedInstanceState == null) widgetTarget.value = intent.widgetTarget()
        setContent {
            WearApp(
                graph = graph,
                widgetTarget = widgetTarget,
                onWidgetTargetOpened = { widgetTarget.value = null },
                onContentReady = { isContentReady = true },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        widgetTarget.value = intent.widgetTarget()
    }

    private fun Intent.widgetTarget(): WearWidgetTarget? = wearWidgetTargetOf(
        section = getStringExtra(EXTRA_SECTION),
        id = if (hasExtra(EXTRA_ID)) getIntExtra(EXTRA_ID, 0) else null,
    )
}

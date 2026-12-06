package com.patrickzedler.grocy.apps.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.patrickzedler.grocy.core.wear.WearWidgetTarget
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    // What a widget asked to open, until the app opened it
    private val widgetTarget = MutableStateFlow<WearWidgetTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as WearApplication).graph
        // A recreated activity keeps its pages, the tap that started it was handled
        if (savedInstanceState == null) widgetTarget.value = intent.widgetTarget()
        setContent {
            WearApp(graph, widgetTarget, onWidgetTargetOpened = { widgetTarget.value = null })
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

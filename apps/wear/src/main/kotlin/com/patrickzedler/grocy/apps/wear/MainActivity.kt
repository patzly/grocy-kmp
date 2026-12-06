package com.patrickzedler.grocy.apps.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.patrickzedler.grocy.core.wear.WearTileTarget
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    // What a tile asked to open, until the app opened it
    private val tileTarget = MutableStateFlow<WearTileTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as WearApplication).graph
        // A recreated activity keeps its pages, the tap that started it was handled
        if (savedInstanceState == null) tileTarget.value = intent.tileTarget()
        setContent {
            WearApp(graph, tileTarget, onTileTargetOpened = { tileTarget.value = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tileTarget.value = intent.tileTarget()
    }

    private fun Intent.tileTarget(): WearTileTarget? = wearTileTargetOf(
        section = getStringExtra(EXTRA_SECTION),
        id = if (hasExtra(EXTRA_ID)) getIntExtra(EXTRA_ID, 0) else null,
    )
}

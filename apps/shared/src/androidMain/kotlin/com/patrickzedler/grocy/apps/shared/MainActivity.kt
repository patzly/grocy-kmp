package com.patrickzedler.grocy.apps.shared

import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.patrickzedler.grocy.apps.shared.widget.WIDGET_LINK_EXTRA
import com.patrickzedler.grocy.core.design.component.ShortcutRegistry
import com.patrickzedler.grocy.feature.recipes.api.RecipeFormRoute
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    // The window's shortcuts, also for the keys that reach no focused element and for the
    // system's Keyboard Shortcuts Helper (Meta + /)
    private val shortcuts = ShortcutRegistry()

    override fun attachBaseContext(newBase: Context) {
        // The per-app language before Android 13, from then on the system applies it
        super.attachBaseContext(AndroidAppLanguageStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate, it swaps the starting theme for the app theme
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keeps the splash until the stored login is read, so no login screen flashes up
        var isContentReady = false
        splashScreen.setKeepOnScreenCondition { !isContentReady }

        val graph = (application as AppGraphOwner).graph
        // Recreating the activity must not open the notification's, widget's or link's page again
        if (savedInstanceState == null) openPageOf(intent)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            recreateOnLanguageChange(graph)
        }
        setContent {
            GrocyApp(
                graph = graph,
                onContentReady = { isContentReady = true },
                shortcuts = shortcuts,
                onShowShortcuts = ::requestShowKeyboardShortcuts,
            )
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        super.dispatchKeyEvent(event) || shortcuts.handle(ComposeKeyEvent(event))

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int,
    ) {
        super.onProvideKeyboardShortcuts(data, menu, deviceId)
        data += shortcuts.groups().map(::keyboardShortcutGroupOf)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openPageOf(intent)
    }

    private fun openPageOf(intent: Intent) {
        val graph = (application as AppGraphOwner).graph
        intent.getStringExtra(WIDGET_LINK_EXTRA)?.let(graph::openWidgetLink)
        // grocy:// links of NFC tags, QR codes and other apps; they only open a page
        if (intent.action == Intent.ACTION_VIEW ||
            intent.action == NfcAdapter.ACTION_NDEF_DISCOVERED
        ) {
            intent.dataString?.let(graph::openDeepLink)
        }
        systemSettingsRouteOf(intent.action, intent.categories)?.let(graph::openRoute)
        // A recipe page shared from a browser or recipe app becomes a new recipe
        if (intent.action == Intent.ACTION_SEND) {
            sharedRecipeLinkOf(intent.getStringExtra(Intent.EXTRA_TEXT))?.let { link ->
                graph.openRoute(RecipeFormRoute(importUrl = link))
            }
        }
        val kind = AndroidNotifier.openedKindOf(intent) ?: return
        graph.openNotification(kind)
    }

    /** Before Android 13 a new language only applies to activities created afterwards. */
    private fun recreateOnLanguageChange(graph: AppGraph) {
        lifecycleScope.launch {
            graph.appLanguageStore.language.collect { tag ->
                val current = resources.configuration.locales[0]
                val target = AndroidAppLanguageStore.localeOf(tag)
                if (current.language != target.language || current.country != target.country) {
                    recreate()
                }
            }
        }
    }
}

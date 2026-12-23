package com.patrickzedler.grocy.apps.shared

import android.app.HandoffActivityData
import android.app.HandoffActivityDataRequestInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.patrickzedler.grocy.apps.shared.widget.WIDGET_LINK_EXTRA
import com.patrickzedler.grocy.core.data.auth.AuthState
import com.patrickzedler.grocy.core.design.component.ShortcutRegistry
import com.patrickzedler.grocy.core.ui.readFile
import com.patrickzedler.grocy.feature.settings.api.BackupSettingsRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    // The window's shortcuts, also for the keys that reach no focused element and for the
    // system's Keyboard Shortcuts Helper (Meta + /)
    private val shortcuts = ShortcutRegistry()

    // The pages this window is asked to show; other windows of the app have their own
    private val requests by lazy {
        ViewModelProvider(this)[WindowRequestsViewModel::class].requests
    }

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
        // Another device of the user may continue the page shown here (Android 17)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) setHandoffEnabled(true, null)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            recreateOnLanguageChange(graph)
        }
        val isPc = packageManager.hasSystemFeature(PackageManager.FEATURE_PC)
        val uriHandler = AdjacentUriHandler(this, isPc)
        setContent {
            // Entering split screen or a free window changes the configuration
            val configuration = LocalConfiguration.current
            val opensWindows = offersNewWindows(
                sdkInt = Build.VERSION.SDK_INT,
                isInMultiWindowMode = isInMultiWindowMode,
                isPc = isPc,
                smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            )
            // Links open beside the app while it shares the screen
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                GrocyApp(
                    graph = graph,
                    requests = requests,
                    onContentReady = { isContentReady = true },
                    shortcuts = shortcuts,
                    onShowShortcuts = ::requestShowKeyboardShortcuts,
                    openWindow = if (opensWindows) ::openInNewWindow else null,
                )
            }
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
        AndroidNotifier.onOpened(this, intent)
        openHandedOverPage(intent)
        openBackupOf(intent)
        requests.openPageOf(
            action = intent.action,
            dataString = intent.dataString,
            categories = intent.categories,
            widgetLink = intent.getStringExtra(WIDGET_LINK_EXTRA),
            sharedText = intent.getStringExtra(Intent.EXTRA_TEXT),
            notification = AndroidNotifier.openedKindOf(intent),
        )
    }

    override fun onHandoffActivityDataRequested(
        info: HandoffActivityDataRequestInfo,
    ): HandoffActivityData? {
        val extras = Handoff.extrasOf(requests.shownPage) ?: return null
        val bundle = PersistableBundle().apply { extras.forEach(::putString) }
        return HandoffActivityData.Builder(componentName).setExtras(bundle).build()
    }

    /** The page another device handed over, if this device is logged in to the same server. */
    private fun openHandedOverPage(intent: Intent) {
        val link = intent.getStringExtra(Handoff.LINK) ?: return
        val serverId = intent.getStringExtra(Handoff.SERVER)
        val graph = (application as AppGraphOwner).graph
        lifecycleScope.launch {
            val state = graph.authRepository.authState.first()
            val ownServerUrl = (state as? AuthState.LoggedIn)?.connection?.serverUrl
            Handoff.linkToOpen(link, serverId, ownServerUrl)?.let(requests::openDeepLink)
        }
    }

    /** Opens the page of [link] in a window of its own beside this one. */
    private fun openInNewWindow(link: String) {
        val intent = Intent(Intent.ACTION_VIEW, link.toUri(), this, MainActivity::class.java)
            .addFlags(newWindowIntentFlags())
        startActivity(intent)
    }

    /** Before Android 13 a new language only applies to activities created afterwards. */
    /** A settings backup tapped in a file manager asks to restore it, like a chosen one. */
    private fun openBackupOf(intent: Intent) {
        val uri = intent.data?.takeIf { opensFile(intent.action, it.scheme) } ?: return
        val graph = (application as AppGraphOwner).graph
        lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) { readFile(this@MainActivity, uri) }
                ?: return@launch
            requests.openRoute(BackupSettingsRoute(graph.openedFiles.put(file.bytes)))
        }
    }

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

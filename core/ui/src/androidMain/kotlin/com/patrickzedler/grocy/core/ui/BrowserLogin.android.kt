package com.patrickzedler.grocy.core.ui

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.security.KeyChain
import android.webkit.ClientCertRequest
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.patrickzedler.grocy.core.design.component.AppBarIconButton
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import com.patrickzedler.grocy.core.resources.login_browser
import com.patrickzedler.grocy.core.resources.login_browser_proxy_unsupported
import java.security.MessageDigest
import kotlin.concurrent.thread
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

actual val isBrowserLoginSupported: Boolean = true

/** Whether the browser may load: its proxy is set up, or there is none to set up. */
private sealed interface BrowserState {
    data object Preparing : BrowserState

    data object Ready : BrowserState

    /** The app sends requests through a proxy this device's WebView cannot use. */
    data object ProxyUnsupported : BrowserState
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun BrowserLoginDialog(
    serverUrl: String,
    onServerPage: (cookies: String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val networkOf = LocalBrowserLoginNetwork.current
    val network = remember { networkOf() }
    val currentOnServerPage by rememberUpdatedState(onServerPage)
    var state by remember { mutableStateOf<BrowserState>(BrowserState.Preparing) }
    var progress by remember { mutableFloatStateOf(0f) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    // Starts without cookies of an earlier login and leaves none behind, the app keeps its own
    DisposableEffect(network.proxy) {
        val proxyRule = proxyRuleOf(network.proxy)
        val proxyController = proxyRule?.let {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                ProxyController.getInstance()
            } else {
                null
            }
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies {
            when {
                !opensBrowser(network.proxy) -> state = BrowserState.ProxyUnsupported
                proxyRule == null -> state = BrowserState.Ready
                proxyController == null -> state = BrowserState.ProxyUnsupported
                else -> proxyController.setProxyOverride(
                    ProxyConfig.Builder().addProxyRule(proxyRule).build(),
                    Runnable::run,
                ) { state = BrowserState.Ready }
            }
        }
        onDispose {
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
            WebStorage.getInstance().deleteAllData()
            proxyController?.clearProxyOverride(Runnable::run) {}
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler {
            val view = webView
            if (view != null && view.canGoBack()) view.goBack() else onDismissRequest()
        }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime),
                ),
            ) {
                TopAppBar(
                    title = { Text(stringResource(Res.string.login_browser)) },
                    subtitle = { Text(Uri.parse(serverUrl).host.orEmpty()) },
                    navigationIcon = {
                        AppBarIconButton(
                            painter = painterResource(Res.drawable.ic_rounded_close),
                            contentDescription = stringResource(Res.string.action_close),
                            onClick = onDismissRequest,
                        )
                    },
                )
                if (progress < 1f && state == BrowserState.Ready) {
                    LinearWavyProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                when (state) {
                    BrowserState.Preparing -> Unit
                    BrowserState.ProxyUnsupported -> Text(
                        text = stringResource(Res.string.login_browser_proxy_unsupported),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .padding(24.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    BrowserState.Ready -> AndroidView(
                        factory = { context ->
                            loginWebView(
                                context = context,
                                serverUrl = serverUrl,
                                network = network,
                                onProgress = { progress = it },
                                onServerPage = { currentOnServerPage(it) },
                            ).also { webView = it }
                        },
                        onRelease = { view ->
                            view.stopLoading()
                            view.clearCache(true)
                            view.clearHistory()
                            view.destroy()
                            webView = null
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

// JavaScript, because login pages need it; no bridge to the app, no files, no other windows
@SuppressLint("SetJavaScriptEnabled")
private fun loginWebView(
    context: Context,
    serverUrl: String,
    network: BrowserLoginNetwork,
    onProgress: (Float) -> Unit,
    onServerPage: (String) -> Unit,
): WebView = WebView(context).apply {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.setSupportMultipleWindows(false)
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            onProgress(newProgress / 100f)
        }
    }
    webViewClient = LoginWebViewClient(serverUrl, network, onServerPage)
    loadUrl(serverUrl)
}

private class LoginWebViewClient(
    private val serverUrl: String,
    private val network: BrowserLoginNetwork,
    private val onServerPage: (String) -> Unit,
) : WebViewClient() {

    override fun onPageFinished(view: WebView, url: String) {
        if (!isSameOrigin(url, serverUrl)) return
        CookieManager.getInstance().getCookie(serverUrl)
            ?.takeIf { it.isNotBlank() }
            ?.let(onServerPage)
    }

    // Like the app's requests: only certificates the system or the user trusts
    @SuppressLint("WebViewClientOnReceivedSslError")
    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        val host = Uri.parse(error.url).host
        val sha256 = sha256Of(error)
        if (host != null && sha256 != null && isTrustedCertificate(host, sha256, network.trusted)) {
            handler.proceed()
        } else {
            handler.cancel()
        }
    }

    // The client certificate the app identifies with, read from Android's key store
    override fun onReceivedClientCertRequest(view: WebView, request: ClientCertRequest) {
        val alias = network.clientAlias ?: return request.ignore()
        val context = view.context.applicationContext
        thread(name = "browser-login-client-certificate") {
            val key = runCatching { KeyChain.getPrivateKey(context, alias) }.getOrNull()
            val chain = runCatching { KeyChain.getCertificateChain(context, alias) }.getOrNull()
            ContextCompat.getMainExecutor(context).execute {
                if (key != null && chain != null) request.proceed(key, chain) else request.ignore()
            }
        }
    }
}

// The certificate itself is only available from Android 10 on
private fun sha256Of(error: SslError): String? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val encoded = error.certificate.x509Certificate?.encoded ?: return null
    return MessageDigest.getInstance("SHA-256").digest(encoded)
        .joinToString("") { "%02x".format(it) }
}

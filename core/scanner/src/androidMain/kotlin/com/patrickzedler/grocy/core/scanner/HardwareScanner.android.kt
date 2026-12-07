package com.patrickzedler.grocy.core.scanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect

actual val supportsHardwareScanners: Boolean = true

private const val DATAWEDGE_PACKAGE = "com.symbol.datawedge"
private const val DATAWEDGE_ACTION = "com.symbol.datawedge.api.ACTION"
private const val DATAWEDGE_SET_CONFIG = "com.symbol.datawedge.api.SET_CONFIG"
private const val DATAWEDGE_PROFILE = "Grocy"

private const val HONEYWELL_PACKAGE = "com.intermec.datacollectionservice"
private const val HONEYWELL_CLAIM = "com.honeywell.aidc.action.ACTION_CLAIM_SCANNER"
private const val HONEYWELL_RELEASE = "com.honeywell.aidc.action.ACTION_RELEASE_SCANNER"
private const val HONEYWELL_EXTRA_SCANNER = "com.honeywell.aidc.extra.EXTRA_SCANNER"
private const val HONEYWELL_EXTRA_PROFILE = "com.honeywell.aidc.extra.EXTRA_PROFILE"
private const val HONEYWELL_EXTRA_PROPERTIES = "com.honeywell.aidc.extra.EXTRA_PROPERTIES"

@Composable
actual fun HardwareScannerEffect(config: HardwareScannerConfig?, scanner: ExternalScanner) {
    if (config == null) return
    val context = LocalContext.current

    LifecycleStartEffect(context, config, scanner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                scanner.dispatch(codeOfBroadcast(config.extra) { intent.getStringExtra(it) })
            }
        }
        val filter = IntentFilter().apply {
            addAction(config.setupAction)
            if (config.action.isNotBlank()) addAction(config.action)
        }
        // The scanner services are other apps, so their broadcasts need an exported receiver
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        setUpDataWedge(context, config.setupAction)
        claimHoneywellScanner(context, config.setupAction)

        onStopOrDispose {
            releaseHoneywellScanner(context)
            context.unregisterReceiver(receiver)
        }
    }
}

/** Creates a DataWedge profile for the app that sends codes as broadcast instead of keystrokes. */
private fun setUpDataWedge(context: Context, action: String) {
    val intentOutput = Bundle().apply {
        putString("PLUGIN_NAME", "INTENT")
        putString("RESET_CONFIG", "true")
        putBundle(
            "PARAM_LIST",
            Bundle().apply {
                putString("intent_output_enabled", "true")
                putString("intent_action", action)
                // Broadcast, the app's receiver takes it
                putString("intent_delivery", "2")
            },
        )
    }
    val keystrokeOutput = Bundle().apply {
        putString("PLUGIN_NAME", "KEYSTROKE")
        putString("RESET_CONFIG", "true")
        putBundle("PARAM_LIST", Bundle().apply { putString("keystroke_output_enabled", "false") })
    }
    val app = Bundle().apply {
        putString("PACKAGE_NAME", context.packageName)
        putStringArray("ACTIVITY_LIST", arrayOf("*"))
    }
    val profile = Bundle().apply {
        putString("PROFILE_NAME", DATAWEDGE_PROFILE)
        putString("PROFILE_ENABLED", "true")
        putString("CONFIG_MODE", "CREATE_IF_NOT_EXIST")
        putParcelableArray("APP_LIST", arrayOf(app))
        putParcelableArrayList("PLUGIN_CONFIG", arrayListOf(intentOutput, keystrokeOutput))
    }
    context.sendBroadcast(
        Intent(DATAWEDGE_ACTION)
            .setPackage(DATAWEDGE_PACKAGE)
            .putExtra(DATAWEDGE_SET_CONFIG, profile),
    )
}

/** Takes Honeywell's scanner for the app while it is started, sending codes as broadcast. */
private fun claimHoneywellScanner(context: Context, action: String) {
    val properties = Bundle().apply {
        putBoolean("DPR_DATA_INTENT", true)
        putString("DPR_DATA_INTENT_ACTION", action)
    }
    context.sendBroadcast(
        Intent(HONEYWELL_CLAIM)
            .setPackage(HONEYWELL_PACKAGE)
            .putExtra(HONEYWELL_EXTRA_SCANNER, "dcs.scanner.imager")
            .putExtra(HONEYWELL_EXTRA_PROFILE, "DEFAULT")
            .putExtra(HONEYWELL_EXTRA_PROPERTIES, properties),
    )
}

private fun releaseHoneywellScanner(context: Context) {
    context.sendBroadcast(Intent(HONEYWELL_RELEASE).setPackage(HONEYWELL_PACKAGE))
}

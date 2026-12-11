package com.patrickzedler.grocy.apps.android.play

import android.app.Application
import android.content.Intent
import com.patrickzedler.grocy.apps.shared.AndroidPlatformDependencies
import com.patrickzedler.grocy.apps.shared.AppGraph
import com.patrickzedler.grocy.apps.shared.AppGraphOwner
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.scanner.mlkit.MlKitBarcodeDecoderFactory
import com.patrickzedler.grocy.core.scanner.mlkit.MlKitTextRecognizerFactory
import com.patrickzedler.grocy.core.update.play.PlayAppUpdater
import com.patrickzedler.grocy.core.update.play.ResumedActivityTracker
import com.patrickzedler.grocy.core.wear.PhoneConnectionPublisher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PlayApplication : Application(), AppGraphOwner {

    // The Play update screen starts from the activity in front
    private val activityTracker = ResumedActivityTracker()

    private val publisherScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val graph: AppGraph by lazy {
        AppGraph(
            AndroidPlatformDependencies(
                context = this,
                isPlayVariant = true,
                additionalBarcodeDecoders = mapOf(
                    ScannerEngine.ML_KIT to MlKitBarcodeDecoderFactory,
                ),
                textRecognizer = MlKitTextRecognizerFactory,
                appUpdater = { gitHubUpdater ->
                    PlayAppUpdater(
                        context = this,
                        currentActivity = { activityTracker.activity },
                        fallback = gitHubUpdater,
                    )
                },
                developerTool = developerTool(),
            ),
        )
    }

    // Only debug builds have the activity, so released apps get no tool
    private fun developerTool(): (() -> Unit)? {
        val intent = Intent().setClassName(this, DEVELOPER_TOOL)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(packageManager) == null) return null
        return { startActivity(intent) }
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(activityTracker)
        // Zero click: whoever is logged in here is logged in on the paired watch too
        PhoneConnectionPublisher(
            context = this,
            connection = graph.connection,
            trustedCertificates = graph.trustedCertificates,
            scope = publisherScope,
        ).start()
    }

    private companion object {
        const val DEVELOPER_TOOL =
            "com.patrickzedler.grocy.apps.android.play.spike.RestoreSpikeActivity"
    }
}

package com.patrickzedler.grocy.apps.android.play

import android.app.Application
import com.patrickzedler.grocy.apps.shared.AndroidPlatformDependencies
import com.patrickzedler.grocy.apps.shared.AppGraph
import com.patrickzedler.grocy.apps.shared.AppGraphOwner
import com.patrickzedler.grocy.apps.shared.trimAppMemory
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.restore.credentials.AesGcmLoginBackupCrypto
import com.patrickzedler.grocy.core.restore.credentials.CredentialManagerRestoreKey
import com.patrickzedler.grocy.core.restore.credentials.FileLoginBackupStorage
import com.patrickzedler.grocy.core.restore.credentials.LoginBackup
import com.patrickzedler.grocy.core.restore.credentials.LoginBackupOwner
import com.patrickzedler.grocy.core.scanner.mlkit.MlKitBarcodeDecoderFactory
import com.patrickzedler.grocy.core.scanner.mlkit.MlKitTextRecognizerFactory
import com.patrickzedler.grocy.core.update.play.PlayAppUpdater
import com.patrickzedler.grocy.core.update.play.ResumedActivityTracker
import com.patrickzedler.grocy.core.wear.PhoneConnectionPublisher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PlayApplication : Application(), AppGraphOwner, LoginBackupOwner {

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
            ),
        )
    }

    // The backup agent restores with it too, so it exists once per process
    override val loginBackup: LoginBackup by lazy {
        LoginBackup(
            credentialStore = graph.credentialStore,
            restoreKey = CredentialManagerRestoreKey(this),
            storage = FileLoginBackupStorage(this),
            crypto = AesGcmLoginBackupCrypto,
        )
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
        // Zero tap: a new device restored from a backup of this one is logged in too
        loginBackup.start(publisherScope)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        trimAppMemory(level)
    }
}

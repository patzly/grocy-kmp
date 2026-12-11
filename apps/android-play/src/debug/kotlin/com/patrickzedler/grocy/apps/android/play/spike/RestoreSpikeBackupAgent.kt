package com.patrickzedler.grocy.apps.android.play.spike

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.os.ParcelFileDescriptor
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Temporary experiment: whether the restore key is there right after Android restored the app's
 * files, before the app is opened. Full backups only, so the key-value methods stay empty.
 */
class RestoreSpikeBackupAgent : BackupAgent() {

    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?,
    ) = Unit

    // Blocks: Android may end the process as soon as this returns
    override fun onRestoreFinished() {
        super.onRestoreFinished()
        val spike = RestoreSpike(this) { RestoreSpike.logToLogcat("[agent] $it") }
        spike.logDevice()
        runBlocking(Dispatchers.IO) {
            val rpId = spike.storedRpId() ?: RestoreSpike.DEFAULT_RP_ID
            withTimeoutOrNull(TIMEOUT) { spike.get(rpId) }
                ?: RestoreSpike.logToLogcat("[agent] GET TIMED OUT after $TIMEOUT")
        }
    }

    private companion object {
        val TIMEOUT = 20.seconds
    }
}

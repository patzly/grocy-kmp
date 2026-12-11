package com.patrickzedler.grocy.core.restore.credentials

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.os.ParcelFileDescriptor
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/** The application of an app whose login moves along with its backup. */
interface LoginBackupOwner {
    val loginBackup: LoginBackup
}

/**
 * Logs in right after Android restored the app's files on a new device, before the app is
 * opened. Android restores the restore key first. Full backups only (`fullBackupOnly`), so the
 * key-value methods stay empty.
 */
class LoginBackupAgent : BackupAgent() {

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
        // In restricted mode the application is not the app's; then the first start restores
        val owner = applicationContext as? LoginBackupOwner ?: return
        // Off the blocked main thread, like it was tried on devices
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(TIMEOUT) { owner.loginBackup.restore() }
        }
    }

    private companion object {
        val TIMEOUT = 20.seconds
    }
}

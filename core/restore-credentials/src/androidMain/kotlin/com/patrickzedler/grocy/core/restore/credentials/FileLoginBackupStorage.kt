package com.patrickzedler.grocy.core.restore.credentials

import android.content.Context
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The backup in [backupDir], which the backup rules of the app include, the marker in
 * [markerDir], which no backup takes along.
 */
class FileLoginBackupStorage(
    backupDir: File,
    markerDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LoginBackupStorage {

    /** The app's files and its files without backup. */
    constructor(context: Context) : this(context.filesDir, context.noBackupFilesDir)

    private val backup = File(backupDir, BACKUP_FILE)
    private val marker = File(markerDir, MARKER_FILE)

    override suspend fun readBackup(): ByteArray? = read(backup)

    override suspend fun writeBackup(backup: ByteArray): Boolean = write(this.backup, backup)

    override suspend fun readMarker(): String? = read(marker)?.decodeToString()

    override suspend fun writeMarker(marker: String): Boolean =
        write(this.marker, marker.encodeToByteArray())

    override suspend fun clear() {
        withContext(ioDispatcher) {
            backup.delete()
            marker.delete()
        }
    }

    private suspend fun read(file: File): ByteArray? = withContext(ioDispatcher) {
        try {
            file.readBytes()
        } catch (_: IOException) {
            // Not there (yet), the same for the caller
            null
        }
    }

    // Written whole or not at all: a crash never leaves half a backup
    private suspend fun write(file: File, bytes: ByteArray): Boolean = withContext(ioDispatcher) {
        val temporary = File(file.parentFile, "${file.name}.new")
        val written = try {
            file.parentFile?.mkdirs()
            temporary.writeBytes(bytes)
            temporary.renameTo(file)
        } catch (_: IOException) {
            false
        }
        if (!written) temporary.delete()
        written
    }

    companion object {
        /** In `files/`, named in the backup rules of the app. */
        const val BACKUP_FILE = "login_backup.bin"
        private const val MARKER_FILE = "login_backup_marker"
    }
}

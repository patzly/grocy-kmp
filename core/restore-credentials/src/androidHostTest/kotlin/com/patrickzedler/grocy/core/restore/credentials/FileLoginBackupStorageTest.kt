package com.patrickzedler.grocy.core.restore.credentials

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class FileLoginBackupStorageTest {

    private val root = Files.createTempDirectory("login-backup").toFile()
    private val files = File(root, "files")
    private val noBackup = File(root, "no_backup")

    @AfterTest
    fun deleteFiles() {
        root.deleteRecursively()
    }

    @Test
    fun theBackupGoesIntoTheFilesTheBackupTakesAlong() = runTest {
        val storage = FileLoginBackupStorage(files, noBackup, StandardTestDispatcher(testScheduler))

        storage.writeBackup(byteArrayOf(1, 2, 3))
        storage.writeMarker("fingerprint")

        assertContentEquals(byteArrayOf(1, 2, 3), File(files, "login_backup.bin").readBytes())
        assertContentEquals(byteArrayOf(1, 2, 3), storage.readBackup())
        assertEquals("fingerprint", storage.readMarker())
        assertEquals(listOf("login_backup_marker"), noBackup.list()?.toList())
    }

    @Test
    fun aNewBackupReplacesTheFormerWithoutLeftovers() = runTest {
        val storage = FileLoginBackupStorage(files, noBackup, StandardTestDispatcher(testScheduler))
        storage.writeBackup(byteArrayOf(1, 2, 3))

        storage.writeBackup(byteArrayOf(4))

        assertContentEquals(byteArrayOf(4), storage.readBackup())
        assertEquals(listOf("login_backup.bin"), files.list()?.toList())
    }

    @Test
    fun nothingWrittenReadsAsNothing() = runTest {
        val storage = FileLoginBackupStorage(files, noBackup, StandardTestDispatcher(testScheduler))

        assertNull(storage.readBackup())
        assertNull(storage.readMarker())
    }

    @Test
    fun clearDeletesBackupAndMarker() = runTest {
        val storage = FileLoginBackupStorage(files, noBackup, StandardTestDispatcher(testScheduler))
        storage.writeBackup(byteArrayOf(1))
        storage.writeMarker("fingerprint")

        storage.clear()

        assertNull(storage.readBackup())
        assertNull(storage.readMarker())
    }

    @Test
    fun aDirectoryThatCannotBeWrittenReportsIt() = runTest {
        val blocked = File(root, "blocked").apply { writeText("a file, not a directory") }
        val storage =
            FileLoginBackupStorage(blocked, noBackup, StandardTestDispatcher(testScheduler))

        val written = storage.writeBackup(byteArrayOf(1))

        assertFalse(written)
    }
}

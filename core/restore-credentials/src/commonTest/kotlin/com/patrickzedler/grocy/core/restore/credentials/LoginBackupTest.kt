package com.patrickzedler.grocy.core.restore.credentials

import com.patrickzedler.grocy.core.model.SavedSession
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.testing.FakeCredentialStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

class LoginBackupTest {

    private val login = ServerConnection.ApiKey("https://grocy.example", "secret")
    private val other = ServerConnection.ApiKey("https://other.example", "other")

    private val store = FakeCredentialStore()
    private val key = FakeRestoreKey()
    private val storage = FakeLoginBackupStorage()
    private val backup = LoginBackup(store, key, storage, FakeLoginBackupCrypto)

    private fun TestScope.started(): CoroutineScope =
        (backgroundScope + UnconfinedTestDispatcher(testScheduler)).also(backup::start)

    @Test
    fun aLoginIsBackedUpWithANewRestoreKey() = runTest {
        store.save(login)

        started()

        val secret = assertNotNull(key.userId)
        val payload = FakeLoginBackupCrypto.decrypt(secret, assertNotNull(storage.backup))
        assertEquals(login, LoginBackupPayload.decode(assertNotNull(payload))?.connection)
        assertNotNull(storage.marker)
    }

    @Test
    fun anUnchangedLoginKeepsItsKeyOnTheNextStart() = runTest {
        store.save(login)
        LoginBackup(store, key, storage, FakeLoginBackupCrypto)
            .start(backgroundScope + UnconfinedTestDispatcher(testScheduler))

        started()

        assertEquals(1, key.created)
    }

    @Test
    fun aChangedLoginGetsANewSecret() = runTest {
        store.save(login)
        started()
        val first = key.userId

        store.save(login.copy(proxyCookies = "authelia_session=new"))

        assertEquals(2, key.created)
        assertFalse(first.contentEquals(key.userId))
        val payload = FakeLoginBackupCrypto.decrypt(key.userId!!, storage.backup!!)
        assertEquals(
            "authelia_session=new",
            (LoginBackupPayload.decode(payload!!)?.connection as ServerConnection.ApiKey)
                .proxyCookies,
        )
    }

    @Test
    fun theKeptSessionsAreBackedUpWithTheLogin() = runTest {
        store.saveSessions(listOf(SavedSession(login), SavedSession(other)))
        store.save(login)

        started()

        val payload = FakeLoginBackupCrypto.decrypt(key.userId!!, storage.backup!!)
        assertEquals(
            listOf(SavedSession(login), SavedSession(other)),
            LoginBackupPayload.decode(payload!!)?.sessions,
        )
    }

    @Test
    fun aLogoutDeletesTheKeyAndTheBackup() = runTest {
        store.save(login)
        started()

        store.clear()

        assertNull(key.userId)
        assertNull(storage.backup)
        assertNull(storage.marker)
    }

    @Test
    fun withoutPlayServicesNothingIsWritten() = runTest {
        key.available = false
        store.save(login)

        started()

        assertNull(storage.backup)
        assertNull(storage.marker)
    }

    @Test
    fun aBackupThatCouldNotBeWrittenIsTriedAgainOnTheNextStart() = runTest {
        storage.writable = false
        store.save(login)
        started()
        assertNull(storage.marker)

        storage.writable = true
        LoginBackup(store, key, storage, FakeLoginBackupCrypto)
            .start(backgroundScope + UnconfinedTestDispatcher(testScheduler))

        assertNotNull(storage.backup)
        assertNotNull(storage.marker)
    }

    @Test
    fun aNewDeviceLogsInWithTheBackupOfTheOldOne() = runTest {
        restoredFromAnotherDevice(LoginBackupPayload(login, listOf(SavedSession(login))))

        started()

        assertEquals(login, store.connection.value)
        assertEquals(listOf(SavedSession(login)), store.sessions.value)
    }

    @Test
    fun theRestoredLoginIsBackedUpAgainOnTheNewDevice() = runTest {
        restoredFromAnotherDevice(LoginBackupPayload(login))
        val secretOfTheOldDevice = key.userId

        started()

        assertEquals(1, key.created)
        assertFalse(secretOfTheOldDevice.contentEquals(key.userId))
        assertNotNull(storage.marker)
    }

    @Test
    fun theBackupAgentRestoresBeforeTheAppStarts() = runTest {
        restoredFromAnotherDevice(LoginBackupPayload(login))

        val restored = backup.restore()

        assertTrue(restored)
        assertEquals(login, store.connection.value)
    }

    @Test
    fun restoredSessionsJoinTheSessionsOfTheNewDevice() = runTest {
        store.saveSessions(listOf(SavedSession(other)))
        restoredFromAnotherDevice(LoginBackupPayload(login, listOf(SavedSession(login))))

        backup.restore()

        assertEquals(listOf(SavedSession(login), SavedSession(other)), store.sessions.value)
    }

    @Test
    fun aLoginOfTheNewDeviceIsKept() = runTest {
        store.save(other)
        restoredFromAnotherDevice(LoginBackupPayload(login))

        val restored = backup.restore()

        assertFalse(restored)
        assertEquals(other, store.connection.value)
    }

    @Test
    fun withoutTheRestoreKeyTheBackupWaitsForTheNextStart() = runTest {
        restoredFromAnotherDevice(LoginBackupPayload(login))
        key.userId = null

        started()

        assertNull(store.connection.value)
        assertNotNull(storage.backup)
    }

    @Test
    fun aKeyOfAnotherSecretDecryptsNothing() = runTest {
        restoredFromAnotherDevice(LoginBackupPayload(login))
        key.userId = ByteArray(32) { 7 }

        val restored = backup.restore()

        assertFalse(restored)
        assertNull(store.connection.value)
    }

    @Test
    fun anUnfinishedLogoutIsNeverUndone() = runTest {
        restoredFromAnotherDevice(LoginBackupPayload(login))
        storage.marker = "this device backed up before the logout"

        started()

        assertNull(store.connection.value)
        assertNull(storage.backup)
        assertNull(key.userId)
    }

    private fun restoredFromAnotherDevice(payload: LoginBackupPayload) {
        val secret = ByteArray(32) { 42 }
        key.userId = secret
        storage.backup = FakeLoginBackupCrypto.encrypt(secret, payload.encode())
    }
}

private class FakeRestoreKey : RestoreKey {
    var userId: ByteArray? = null
    var available = true
    var created = 0

    override suspend fun create(userId: ByteArray): Boolean {
        if (!available) return false
        created++
        this.userId = userId
        return true
    }

    override suspend fun userId(): ByteArray? = userId

    override suspend fun delete() {
        userId = null
    }
}

private class FakeLoginBackupStorage : LoginBackupStorage {
    var backup: ByteArray? = null
    var marker: String? = null
    var writable = true

    override suspend fun readBackup() = backup

    override suspend fun writeBackup(backup: ByteArray): Boolean {
        if (writable) this.backup = backup
        return writable
    }

    override suspend fun readMarker() = marker

    override suspend fun writeMarker(marker: String): Boolean {
        if (writable) this.marker = marker
        return writable
    }

    override suspend fun clear() {
        backup = null
        marker = null
    }
}

/** Not secure: the secret in front of the plaintext, enough to tell the right one. */
private object FakeLoginBackupCrypto : LoginBackupCrypto {
    private var counter = 0

    override fun encrypt(secret: ByteArray, plaintext: ByteArray) = secret + plaintext

    override fun decrypt(secret: ByteArray, backup: ByteArray): ByteArray? =
        if (backup.size >= secret.size && backup.copyOf(secret.size).contentEquals(secret)) {
            backup.copyOfRange(secret.size, backup.size)
        } else {
            null
        }

    override fun fingerprint(plaintext: ByteArray) =
        plaintext.decodeToString().hashCode().toString()

    // Different on every call, like real random bytes
    override fun randomBytes(size: Int) = ByteArray(size) { (++counter).toByte() }
}

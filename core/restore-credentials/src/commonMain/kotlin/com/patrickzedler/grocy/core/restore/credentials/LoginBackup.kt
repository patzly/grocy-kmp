package com.patrickzedler.grocy.core.restore.credentials

import com.patrickzedler.grocy.core.data.credentials.CredentialStore
import com.patrickzedler.grocy.core.model.SavedSession
import com.patrickzedler.grocy.core.model.ServerConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Carries the login to a new device without the user doing anything (Google Play's zero-tap
 * sign-in restoration).
 *
 * The login itself is encrypted with a key of the Android Keystore, which never leaves the
 * device. So the app encrypts it a second time, with a random secret, into a file that goes into
 * the device's backup, and gives the secret to the [restoreKey] as its user id. Play services move
 * that key to the new device on their own, end-to-end encrypted, and only this app gets it there.
 * Without it, the file in the backup is worthless.
 *
 * Exists once per process: the backup agent and the app share it.
 */
class LoginBackup(
    private val credentialStore: CredentialStore,
    private val restoreKey: RestoreKey,
    private val storage: LoginBackupStorage,
    private val crypto: LoginBackupCrypto,
) {
    private val mutex = Mutex()

    /**
     * Logs in with a backup restored from another device, then keeps the backup up to date with
     * every change of the login until [scope] ends.
     */
    fun start(scope: CoroutineScope) {
        scope.launch {
            // Before the backup follows the login, which would otherwise replace it
            restore()
            combine(credentialStore.connection, credentialStore.sessions, ::Pair)
                .collectLatest { (connection, sessions) -> update(connection, sessions) }
        }
    }

    /**
     * Logs in with the login backed up on another device, if this device has none.
     *
     * @return whether it logged in.
     */
    suspend fun restore(): Boolean = mutex.withLock {
        if (credentialStore.connection.first() != null) return false
        // This device's own backup, left by a logout that did not finish: never log in again
        if (storage.readMarker() != null) return false
        val backup = storage.readBackup() ?: return false
        val secret = restoreKey.userId() ?: return false
        val payload = crypto.decrypt(secret, backup)?.let(LoginBackupPayload::decode)
            ?: return false
        val kept = credentialStore.sessions.first()
        credentialStore.saveSessions(
            payload.sessions + kept.filterNot { session ->
                payload.sessions.any { it.isSameAs(session) }
            },
        )
        credentialStore.save(payload.connection)
        true
    }

    private suspend fun update(connection: ServerConnection?, sessions: List<SavedSession>) {
        mutex.withLock {
            val marker = storage.readMarker()
            if (connection == null) {
                // Logged out here; another device's backup has no marker and waits for restore
                if (marker != null) {
                    restoreKey.delete()
                    storage.clear()
                }
                return
            }
            val plaintext = LoginBackupPayload(connection, sessions).encode()
            val fingerprint = crypto.fingerprint(plaintext)
            if (marker == fingerprint) return
            // A new secret for every change, so no secret has to be kept on the device
            val secret = crypto.randomBytes(SECRET_SIZE)
            if (!restoreKey.create(secret)) return
            // Without the marker the next start tries again
            if (storage.writeBackup(crypto.encrypt(secret, plaintext))) {
                storage.writeMarker(fingerprint)
            }
        }
    }

    private companion object {
        // 256 bits, within the 64 bytes WebAuthn allows for a user id
        const val SECRET_SIZE = 32
    }
}

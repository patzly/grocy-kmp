package com.patrickzedler.grocy.core.restore.credentials

import com.patrickzedler.grocy.core.model.SavedSession
import com.patrickzedler.grocy.core.model.ServerConnection
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What the backup carries to a new device: the login and the sessions kept for later. */
@Serializable
internal data class LoginBackupPayload(
    val connection: ServerConnection,
    val sessions: List<SavedSession> = emptyList(),
) {
    // Keeps the secrets of the connections out of logs, like their own toString does
    override fun toString(): String = "LoginBackupPayload($connection, ${sessions.size} sessions)"

    fun encode(): ByteArray = json.encodeToString(serializer(), this).encodeToByteArray()

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
        }

        /** Null for unreadable data, e.g. written by a future app version. */
        fun decode(bytes: ByteArray): LoginBackupPayload? = try {
            json.decodeFromString(serializer(), bytes.decodeToString())
        } catch (_: IllegalArgumentException) {
            // Also kotlinx.serialization's errors, which extend it
            null
        }
    }
}

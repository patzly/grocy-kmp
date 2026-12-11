package com.patrickzedler.grocy.core.restore.credentials

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.ClearCredentialStateRequest.Companion.TYPE_CLEAR_RESTORE_CREDENTIAL
import androidx.credentials.CreateRestoreCredentialRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetRestoreCredentialOption
import androidx.credentials.RestoreCredential
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.restorecredential.E2eeUnavailableException

/**
 * The restore key of Credential Manager, kept by Google Play services. Creating and reading it
 * shows nothing to the user, so the application context is enough.
 */
class CredentialManagerRestoreKey(
    context: Context,
    private val crypto: LoginBackupCrypto = AesGcmLoginBackupCrypto,
) : RestoreKey {

    private val context = context.applicationContext
    private val credentialManager = CredentialManager.create(this.context)

    override suspend fun create(userId: ByteArray): Boolean {
        val json = RestoreKeyJson.creationOptions(userId, crypto.randomBytes(CHALLENGE_SIZE))
        return try {
            try {
                create(json, cloudBackup = true)
            } catch (_: E2eeUnavailableException) {
                // No screen lock, so no end-to-end encrypted cloud backup: device to device only
                create(json, cloudBackup = false)
            }
            true
        } catch (_: CreateCredentialException) {
            // E.g. Play services missing or too old: the login just does not move along
            false
        }
    }

    private suspend fun create(json: String, cloudBackup: Boolean) {
        credentialManager.createCredential(
            context,
            CreateRestoreCredentialRequest(json, isCloudBackupEnabled = cloudBackup),
        )
    }

    override suspend fun userId(): ByteArray? {
        val json = RestoreKeyJson.requestOptions(crypto.randomBytes(CHALLENGE_SIZE))
        val credential = try {
            credentialManager.getCredential(
                context,
                GetCredentialRequest(listOf(GetRestoreCredentialOption(json))),
            ).credential
        } catch (_: GetCredentialException) {
            // No key on this device, or Play services cannot be reached right now
            return null
        }
        return (credential as? RestoreCredential)
            ?.authenticationResponseJson
            ?.let(RestoreKeyJson::userHandleOf)
    }

    override suspend fun delete() {
        try {
            credentialManager.clearCredentialState(
                ClearCredentialStateRequest(TYPE_CLEAR_RESTORE_CREDENTIAL),
            )
        } catch (_: ClearCredentialException) {
            // Without Play services there is no key to delete either
        }
    }

    private companion object {
        const val CHALLENGE_SIZE = 32
    }
}

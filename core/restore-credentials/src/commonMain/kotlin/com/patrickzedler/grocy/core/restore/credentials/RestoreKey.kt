package com.patrickzedler.grocy.core.restore.credentials

/**
 * The app's restore key of Credential Manager. Google Play services move it to a new device
 * with the device's backup, end-to-end encrypted, and give it only to this app with the same
 * signature. The key carries a secret of the app as its user id.
 */
interface RestoreKey {

    /**
     * Creates the key with [userId] (1 to 64 bytes), replacing the previous one.
     *
     * @return false if the device cannot keep one, e.g. without Play services.
     */
    suspend fun create(userId: ByteArray): Boolean

    /** The user id of the key on this device, null without one or if it cannot be read now. */
    suspend fun userId(): ByteArray?

    /** Deletes the key, so a backup made from now on no longer carries it. */
    suspend fun delete()
}

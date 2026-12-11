package com.patrickzedler.grocy.core.restore.credentials

/** Where the encrypted login and its marker are kept. */
interface LoginBackupStorage {

    /** The encrypted login, kept where the device's backup takes it along. */
    suspend fun readBackup(): ByteArray?

    /** @return false if it could not be written, e.g. with the storage full. */
    suspend fun writeBackup(backup: ByteArray): Boolean

    /**
     * The fingerprint of the login this device backed up, kept out of backups: a new device has
     * none, so it backs up anew, and a backup without it came from another device.
     */
    suspend fun readMarker(): String?

    /** @return false if it could not be written. */
    suspend fun writeMarker(marker: String): Boolean

    /** Deletes the backup and the marker. */
    suspend fun clear()
}

/** Encryption of the backed-up login with the secret of the restore key. */
interface LoginBackupCrypto {

    fun encrypt(secret: ByteArray, plaintext: ByteArray): ByteArray

    /** Null if [backup] was not encrypted with [secret] or was changed. */
    fun decrypt(secret: ByteArray, backup: ByteArray): ByteArray?

    /** A one-way fingerprint of [plaintext], which tells whether it changed. */
    fun fingerprint(plaintext: ByteArray): String

    /** [size] random bytes from a cryptographically secure source. */
    fun randomBytes(size: Int): ByteArray
}

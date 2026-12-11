package com.patrickzedler.grocy.core.restore.credentials

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AesGcmLoginBackupCryptoTest {

    private val crypto = AesGcmLoginBackupCrypto
    private val secret = ByteArray(32) { it.toByte() }
    private val plaintext = """{"connection":{"type":"demo"}}""".encodeToByteArray()

    @Test
    fun aBackupOfVersionOneStaysReadable() {
        // Written by the first version, so backups of existing installations stay readable
        val stored = Base64.decode(
            "Af4zt8q6KQ5K5pd2cSiHPyu31VY64XLYo0lsPC2rJiqU1BoK6oaGHNh/3jLg3jbhb04wCrYQioTt12g=",
        )

        assertContentEquals(plaintext, crypto.decrypt(secret, stored))
    }

    @Test
    fun whatIsEncryptedIsDecryptedWithTheSameSecret() {
        val backup = crypto.encrypt(secret, plaintext)

        assertContentEquals(plaintext, crypto.decrypt(secret, backup))
    }

    @Test
    fun theLoginIsNotReadableInTheBackup() {
        val backup = crypto.encrypt(secret, plaintext)

        assertFalse("connection" in backup.decodeToString())
    }

    @Test
    fun everyEncryptionUsesANewNonce() {
        assertNotEquals(
            crypto.encrypt(secret, plaintext).toList(),
            crypto.encrypt(secret, plaintext).toList(),
        )
    }

    @Test
    fun anotherSecretDecryptsNothing() {
        val backup = crypto.encrypt(secret, plaintext)

        assertNull(crypto.decrypt(ByteArray(32) { 9 }, backup))
    }

    @Test
    fun aChangedBackupDecryptsNothing() {
        val backup = crypto.encrypt(secret, plaintext)
        backup[backup.size - 1] = (backup[backup.size - 1] + 1).toByte()

        assertNull(crypto.decrypt(secret, backup))
    }

    @Test
    fun anUnknownVersionOrTooShortDataDecryptsNothing() {
        val backup = crypto.encrypt(secret, plaintext)
        backup[0] = 2

        assertNull(crypto.decrypt(secret, backup))
        assertNull(crypto.decrypt(secret, byteArrayOf(1, 2, 3)))
        assertNull(crypto.decrypt(secret, ByteArray(0)))
    }

    @Test
    fun hkdfMatchesTheTestVectorsOfRfc5869() {
        val inputKey = ByteArray(22) { 0x0b }

        // Test case 1, with salt and info, and test case 3, without: their first 32 bytes
        assertEquals(
            "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf",
            crypto.hkdf(
                inputKey,
                info = ByteArray(10) { (0xf0 + it).toByte() },
                size = 32,
                salt = ByteArray(13) { it.toByte() },
            ).toHex(),
        )
        assertEquals(
            "8da4e775a563c18f715f802a063c5a31b8a11f5c5ee1879ec3454e5f3c738d2d",
            crypto.hkdf(inputKey, info = ByteArray(0), size = 32).toHex(),
        )
    }

    @Test
    fun theFingerprintChangesWithTheLogin() {
        val other = """{"connection":{"type":"demo","serverUrl":"x"}}""".encodeToByteArray()

        assertEquals(crypto.fingerprint(plaintext), crypto.fingerprint(plaintext.copyOf()))
        assertNotEquals(crypto.fingerprint(plaintext), crypto.fingerprint(other))
    }

    private fun ByteArray.toHex() =
        joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
}

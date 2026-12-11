package com.patrickzedler.grocy.core.restore.credentials

import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

/**
 * AES-256-GCM with a key derived from the secret by HKDF-SHA256 (RFC 5869).
 *
 * Format, version 1: the version byte, the 12-byte nonce, then the ciphertext with its 16-byte
 * tag. The version byte is authenticated too. Stored in backups, so it must stay readable.
 */
object AesGcmLoginBackupCrypto : LoginBackupCrypto {

    private const val VERSION: Byte = 1
    private const val NONCE_SIZE = 12
    private const val TAG_BITS = 128
    private const val KEY_SIZE = 32
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val HMAC = "HmacSHA256"
    private val INFO = "grocy login backup v1".encodeToByteArray()

    private val random = SecureRandom()

    override fun encrypt(secret: ByteArray, plaintext: ByteArray): ByteArray {
        val nonce = randomBytes(NONCE_SIZE)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyOf(secret), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(byteArrayOf(VERSION))
        return byteArrayOf(VERSION) + nonce + cipher.doFinal(plaintext)
    }

    override fun decrypt(secret: ByteArray, backup: ByteArray): ByteArray? {
        if (backup.size <= 1 + NONCE_SIZE || backup[0] != VERSION) return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                keyOf(secret),
                GCMParameterSpec(TAG_BITS, backup, 1, NONCE_SIZE),
            )
            cipher.updateAAD(backup, 0, 1)
            cipher.doFinal(backup, 1 + NONCE_SIZE, backup.size - 1 - NONCE_SIZE)
        } catch (_: GeneralSecurityException) {
            // Another secret, or the data was changed: the tag does not match
            null
        }
    }

    override fun fingerprint(plaintext: ByteArray): String =
        Base64.encode(MessageDigest.getInstance("SHA-256").digest(plaintext))

    override fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    private fun keyOf(secret: ByteArray) = SecretKeySpec(hkdf(secret, INFO, KEY_SIZE), "AES")

    /** HKDF-SHA256 without salt, which RFC 5869 replaces by zeros, for up to 32 bytes. */
    internal fun hkdf(
        inputKey: ByteArray,
        info: ByteArray,
        size: Int,
        salt: ByteArray = ByteArray(0),
    ): ByteArray {
        require(size <= HASH_SIZE) { "One block of HKDF-Expand only" }
        val pseudoRandomKey = hmac(salt.takeIf { it.isNotEmpty() } ?: ByteArray(HASH_SIZE))
            .doFinal(inputKey)
        return hmac(pseudoRandomKey).doFinal(info + 1.toByte()).copyOf(size)
    }

    private fun hmac(key: ByteArray): Mac =
        Mac.getInstance(HMAC).apply { init(SecretKeySpec(key, HMAC)) }

    private const val HASH_SIZE = 32
}

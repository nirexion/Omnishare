package com.example.protocol

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.CRC32
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic integrity & confidentiality layer for LUMENLINK (LL2 Protocol):
 * 1. IEEE 802.3 32-bit CRC (CRC32) wire frame verification
 * 2. Canonical SHA-256 end-to-end file payload digest
 * 3. AES-256-GCM authenticated encryption with PBKDF2-HMAC-SHA256 (100,000 iterations)
 */
object LumenCrypto {

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    data class EncryptedBundle(
        val cipherBytes: ByteArray,
        val saltHex: String,
        val ivHex: String
    )

    /**
     * Computes the IEEE 802.3 32-bit CRC checksum over [data] from [offset] for [length] bytes.
     */
    fun computeCrc32(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Long {
        val crc = CRC32()
        crc.update(data, offset, length)
        return crc.value and 0xFFFFFFFFL
    }

    /**
     * Computes the canonical lowercase hex SHA-256 digest of [bytes].
     */
    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return bytesToHex(digest)
    }

    /**
     * Encrypts [plainBytes] using AES-256-GCM with a key derived via PBKDF2 (100,000 SHA-256 iterations).
     */
    fun encryptAesGcm(plainBytes: ByteArray, passphrase: String): EncryptedBundle {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val secretKey = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec)
        val cipherBytes = cipher.doFinal(plainBytes)

        return EncryptedBundle(
            cipherBytes = cipherBytes,
            saltHex = bytesToHex(salt),
            ivHex = bytesToHex(iv)
        )
    }

    /**
     * Decrypts [cipherBytes] using AES-256-GCM with PBKDF2 key derived from [passphrase], [saltHex], and [ivHex].
     */
    fun decryptAesGcm(
        cipherBytes: ByteArray,
        passphrase: String,
        saltHex: String,
        ivHex: String
    ): ByteArray {
        val salt = hexToBytes(saltHex)
        val iv = hexToBytes(ivHex)
        val secretKey = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
        return cipher.doFinal(cipherBytes)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }

    fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(HEX_CHARS[v ushr 4])
            sb.append(HEX_CHARS[v and 0x0F])
        }
        return sb.toString()
    }

    fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        require(clean.length % 2 == 0) { "Hex string must have even length" }
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(clean[i * 2], 16)
            val lo = Character.digit(clean[i * 2 + 1], 16)
            require(hi >= 0 && lo >= 0) { "Invalid hex character in $hex" }
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private val HEX_CHARS = "0123456789abcdef".toCharArray()
}

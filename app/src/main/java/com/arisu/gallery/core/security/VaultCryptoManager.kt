package com.arisu.gallery.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed authenticated encryption for the Private Vault using Android Keystore
 * and AES-256-GCM (with unique 12-byte IV per encrypted file).
 *
 * File format:
 *   [4 bytes magic "GVLT"] [1 byte version=1] [12 bytes IV] [ciphertext + 128-bit GCM tag]
 * For large videos/files, chunked AES-256-GCM framing is used so memory usage stays bounded:
 *   [4 bytes magic "GVLC"] [1 byte version=1] [4 bytes chunkSize]
 *   repeated: [4 bytes encryptedChunkLen] [12 bytes chunkIV] [ciphertext + 16-byte tag]
 *   terminated by: [4 bytes 0x00000000]
 */
class VaultCryptoManager(private val context: Context) {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "com.arisu.gallery.vault.masterkey.v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val IV_LENGTH_BYTES = 12
        private const val CHUNK_SIZE_BYTES = 256 * 1024 // 256 KB per chunk
        private val MAGIC_CHUNKED = byteArrayOf('G'.code.toByte(), 'V'.code.toByte(), 'L'.code.toByte(), 'C'.code.toByte())
        private const val FORMAT_VERSION: Byte = 1
    }

    private val secureRandom = SecureRandom()

    val vaultDir: File
        get() = File(context.filesDir, "private_vault").apply { if (!exists()) mkdirs() }

    val vaultThumbsDir: File
        get() = File(vaultDir, "thumbs").apply { if (!exists()) mkdirs() }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    /** Encrypts an input stream into a chunked AES-256-GCM file inside private_vault. */
    fun encryptStreamToFile(input: InputStream, targetFile: File): Long {
        val key = getOrCreateMasterKey()
        val buffer = ByteArray(CHUNK_SIZE_BYTES)
        var totalPlainBytes = 0L

        FileOutputStream(targetFile).buffered().use { out ->
            out.write(MAGIC_CHUNKED)
            out.write(byteArrayOf(FORMAT_VERSION))
            writeInt(out, CHUNK_SIZE_BYTES)

            while (true) {
                val read = readFully(input, buffer)
                if (read <= 0) break
                totalPlainBytes += read

                val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
                val encrypted = cipher.doFinal(buffer, 0, read)

                writeInt(out, encrypted.size)
                out.write(iv)
                out.write(encrypted)
            }
            // End sentinel
            writeInt(out, 0)
            out.flush()
        }
        return totalPlainBytes
    }

    /** Decrypts a chunked AES-256-GCM vault file to an output stream. */
    fun decryptFileToStream(sourceFile: File, output: OutputStream) {
        val key = getOrCreateMasterKey()
        FileInputStream(sourceFile).buffered().use { input ->
            val magic = ByteArray(4)
            if (readFully(input, magic) != 4 || !magic.contentEquals(MAGIC_CHUNKED)) {
                throw SecurityException("Invalid encrypted vault file header")
            }
            val version = input.read()
            if (version != FORMAT_VERSION.toInt()) {
                throw SecurityException("Unsupported vault format version: $version")
            }
            readInt(input) // chunk size metadata

            while (true) {
                val encLen = readIntStrict(input, "Truncated vault chunk length or sentinel")
                if (encLen == 0) break
                if (encLen < 0 || encLen > CHUNK_SIZE_BYTES + 64) {
                    throw SecurityException("Corrupted vault chunk length")
                }
                val iv = ByteArray(IV_LENGTH_BYTES)
                if (readFully(input, iv) != IV_LENGTH_BYTES) {
                    throw SecurityException("Truncated vault IV")
                }
                val encBytes = ByteArray(encLen)
                if (readFully(input, encBytes) != encLen) {
                    throw SecurityException("Truncated vault payload")
                }
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
                val plain = cipher.doFinal(encBytes)
                output.write(plain)
            }
            output.flush()
        }
    }

    fun encryptBytesToFile(bytes: ByteArray, targetFile: File) {
        bytes.inputStream().use { encryptStreamToFile(it, targetFile) }
    }

    fun decryptFileToBytes(sourceFile: File): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        decryptFileToStream(sourceFile, out)
        return out.toByteArray()
    }

    fun getEncryptedFile(fileName: String): File = safeChildFile(vaultDir, fileName)
    fun getThumbnailFile(fileName: String): File = safeChildFile(vaultThumbsDir, fileName)

    private fun safeChildFile(baseDir: File, fileName: String): File {
        require(fileName.isNotBlank() && !fileName.contains('/') && !fileName.contains('\\') && !fileName.contains("..")) {
            "Invalid vault filename"
        }
        val candidate = File(baseDir, fileName)
        val baseCanonical = baseDir.canonicalPath + File.separator
        if (!candidate.canonicalPath.startsWith(baseCanonical)) {
            throw SecurityException("Vault file path escapes vault directory")
        }
        return candidate
    }

    fun secureDelete(file: File?) {
        if (file == null || !file.exists()) return
        runCatching {
            val size = file.length()
            if (size > 0 && size <= 16L * 1024 * 1024) {
                FileOutputStream(file).use { out ->
                    val zeros = ByteArray(8192)
                    var remaining = size
                    while (remaining > 0) {
                        val toWrite = minOf(remaining, zeros.size.toLong()).toInt()
                        out.write(zeros, 0, toWrite)
                        remaining -= toWrite
                    }
                    out.flush()
                }
            }
            file.delete()
        }
    }

    private fun readFully(input: InputStream, buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val r = input.read(buffer, total, buffer.size - total)
            if (r == -1) break
            total += r
        }
        return total
    }

    private fun writeInt(out: OutputStream, value: Int) {
        out.write(
            byteArrayOf(
                ((value ushr 24) and 0xFF).toByte(),
                ((value ushr 16) and 0xFF).toByte(),
                ((value ushr 8) and 0xFF).toByte(),
                (value and 0xFF).toByte()
            )
        )
    }

    private fun readInt(input: InputStream): Int =
        readIntStrict(input, "Truncated vault header metadata")

    private fun readIntStrict(input: InputStream, errorMessage: String): Int {
        val b = ByteArray(4)
        if (readFully(input, b) != 4) {
            throw SecurityException(errorMessage)
        }
        return ((b[0].toInt() and 0xFF) shl 24) or
            ((b[1].toInt() and 0xFF) shl 16) or
            ((b[2].toInt() and 0xFF) shl 8) or
            (b[3].toInt() and 0xFF)
    }
}

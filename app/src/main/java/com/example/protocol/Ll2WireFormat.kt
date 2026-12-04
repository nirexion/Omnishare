package com.example.protocol

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.json.JSONObject

/**
 * LL2 Binary Wire Format Specification:
 * +-----------------------+-------------------+-----------------+
 * | Magic: 'L' 'L' (0x4C) | Version: uint8(2) | Channel: uint8  |
 * +-----------------------+-------------------+-----------------+
 * | Type: uint8 (0=M,1=D) | Transfer ID: uint32 (big-endian)    |
 * +-----------------------+-------------------------------------+
 * | [Payload Header: variable by Type]                          |
 * +-------------------------------------------------------------+
 * | Payload Bytes (Raw chunks or JSON Manifest)                 |
 * +-------------------------------------------------------------+
 * | CRC32: uint32 (4 bytes trailing checksum)                   |
 * +-------------------------------------------------------------+
 */
enum class LumenChannel(val code: Int, val label: String) {
    OPTICAL(0, "OPTICAL QR"),
    ACOUSTIC(1, "ACOUSTIC FSK"),
    VIRTUAL(2, "VIRTUAL LAB");

    companion object {
        fun fromCode(code: Int): LumenChannel =
            entries.firstOrNull { it.code == code } ?: VIRTUAL
    }
}

data class LumenManifest(
    val transferId: Long,
    val name: String,
    val size: Int,
    val mimeType: String,
    val sha256: String,
    val chunkSize: Int,
    val totalChunks: Int,
    val generationSize: Int,
    val encrypted: Boolean,
    val saltHex: String = "",
    val ivHex: String = "",
    val encryptedByteSize: Int = size,
    val createdAt: Long = System.currentTimeMillis()
) {
    val totalGenerations: Int
        get() = if (totalChunks == 0) 1 else (totalChunks + generationSize - 1) / generationSize

    fun chunksInGeneration(generation: Int): Int {
        val start = generation * generationSize
        val remaining = totalChunks - start
        return remaining.coerceIn(0, generationSize)
    }

    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("transferId", transferId)
        obj.put("name", name)
        obj.put("fileName", name)
        obj.put("size", size)
        obj.put("fileSize", size)
        obj.put("mimeType", mimeType)
        obj.put("sha256", sha256)
        obj.put("sha256Hex", sha256)
        obj.put("chunkSize", chunkSize)
        obj.put("totalChunks", totalChunks)
        obj.put("generationSize", generationSize)
        obj.put("encrypted", encrypted)
        obj.put("encryptedFlag", encrypted)
        obj.put("saltHex", saltHex)
        obj.put("ivHex", ivHex)
        obj.put("encryptedByteSize", encryptedByteSize)
        obj.put("createdAt", createdAt)
        return obj.toString()
    }

    companion object {
        fun fromJsonString(json: String, fallbackTransferId: Long): LumenManifest {
            val obj = JSONObject(json)
            val rawSize = if (obj.has("size")) obj.getInt("size") else obj.optInt("fileSize", 0)
            val resolvedName = obj.optString("name").ifBlank { obj.optString("fileName", "payload.bin") }
            val resolvedSha = obj.optString("sha256").ifBlank { obj.optString("sha256Hex", "") }
            val isEnc = obj.optBoolean("encrypted", obj.optBoolean("encryptedFlag", false))
            return LumenManifest(
                transferId = obj.optLong("transferId", fallbackTransferId),
                name = resolvedName,
                size = rawSize,
                mimeType = obj.optString("mimeType", "application/octet-stream"),
                sha256 = resolvedSha,
                chunkSize = obj.optInt("chunkSize", 128),
                totalChunks = obj.optInt("totalChunks", 1),
                generationSize = obj.optInt("generationSize", 32),
                encrypted = isEnc,
                saltHex = obj.optString("saltHex", ""),
                ivHex = obj.optString("ivHex", ""),
                encryptedByteSize = obj.optInt("encryptedByteSize", rawSize),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }
}

sealed class Ll2ParsedFrame {
    data class ManifestFrame(
        val channel: LumenChannel,
        val transferId: Long,
        val manifest: LumenManifest,
        val crc32: Long,
        val wireSize: Int
    ) : Ll2ParsedFrame()

    data class DataSymbolFrame(
        val channel: LumenChannel,
        val transferId: Long,
        val generation: Int,
        val symbolId: Long,
        val payload: ByteArray,
        val crc32: Long,
        val wireSize: Int
    ) : Ll2ParsedFrame()

    data class CorruptedFrame(
        val reason: String,
        val expectedCrc: Long = 0L,
        val actualCrc: Long = 0L
    ) : Ll2ParsedFrame()
}

object Ll2WireCodec {
    private const val MAGIC_L: Byte = 0x4C // 'L'
    private const val PROTOCOL_VERSION: Byte = 2
    const val TYPE_MANIFEST: Int = 0
    const val TYPE_DATA: Int = 1

    /**
     * Encodes a Manifest packet (Type = 0) into the LL2 binary wire format with trailing CRC32.
     */
    fun encodeManifestFrame(manifest: LumenManifest, channel: LumenChannel): ByteArray {
        val jsonBytes = manifest.toJsonString().toByteArray(Charsets.UTF_8)
        // Header: 2 (Magic) + 1 (Ver) + 1 (Channel) + 1 (Type) + 4 (TransferId) + 2 (PayloadLen)
        val headerAndBodyLen = 11 + jsonBytes.size
        val buffer = ByteBuffer.allocate(headerAndBodyLen + 4).order(ByteOrder.BIG_ENDIAN)

        buffer.put(MAGIC_L)
        buffer.put(MAGIC_L)
        buffer.put(PROTOCOL_VERSION)
        buffer.put(channel.code.toByte())
        buffer.put(TYPE_MANIFEST.toByte())
        buffer.putInt((manifest.transferId and 0xFFFFFFFFL).toInt())
        buffer.putShort(jsonBytes.size.toShort())
        buffer.put(jsonBytes)

        val rawBytes = buffer.array()
        val crc = LumenCrypto.computeCrc32(rawBytes, 0, headerAndBodyLen)
        buffer.putInt((crc and 0xFFFFFFFFL).toInt())
        return rawBytes
    }

    /**
     * Encodes a Data Symbol packet (Type = 1) into the LL2 binary wire format with trailing CRC32.
     */
    fun encodeDataFrame(
        transferId: Long,
        channel: LumenChannel,
        generation: Int,
        symbolId: Long,
        payload: ByteArray
    ): ByteArray {
        // Header: 2 (Magic) + 1 (Ver) + 1 (Chan) + 1 (Type) + 4 (TransferId) + 2 (Gen) + 4 (SymbolId) + 2 (Len)
        val headerAndBodyLen = 17 + payload.size
        val buffer = ByteBuffer.allocate(headerAndBodyLen + 4).order(ByteOrder.BIG_ENDIAN)

        buffer.put(MAGIC_L)
        buffer.put(MAGIC_L)
        buffer.put(PROTOCOL_VERSION)
        buffer.put(channel.code.toByte())
        buffer.put(TYPE_DATA.toByte())
        buffer.putInt((transferId and 0xFFFFFFFFL).toInt())
        buffer.putShort((generation and 0xFFFF).toShort())
        buffer.putInt((symbolId and 0xFFFFFFFFL).toInt())
        buffer.putShort(payload.size.toShort())
        buffer.put(payload)

        val rawBytes = buffer.array()
        val crc = LumenCrypto.computeCrc32(rawBytes, 0, headerAndBodyLen)
        buffer.putInt((crc and 0xFFFFFFFFL).toInt())
        return rawBytes
    }

    /**
     * Parses and validates an incoming LL2 binary wire frame, verifying magic bytes, version, and IEEE 802.3 CRC32.
     */
    fun decodeFrame(frameBytes: ByteArray): Ll2ParsedFrame {
        if (frameBytes.size < 15) {
            return Ll2ParsedFrame.CorruptedFrame("Frame truncated (${frameBytes.size} bytes)")
        }
        if (frameBytes[0] != MAGIC_L || frameBytes[1] != MAGIC_L) {
            return Ll2ParsedFrame.CorruptedFrame("Invalid LL2 magic signature")
        }
        val version = frameBytes[2].toInt() and 0xFF
        if (version != PROTOCOL_VERSION.toInt()) {
            return Ll2ParsedFrame.CorruptedFrame("Unsupported protocol version: $version")
        }

        val bodyLen = frameBytes.size - 4
        val buffer = ByteBuffer.wrap(frameBytes).order(ByteOrder.BIG_ENDIAN)
        val trailingCrc = buffer.getInt(bodyLen).toLong() and 0xFFFFFFFFL
        val computedCrc = LumenCrypto.computeCrc32(frameBytes, 0, bodyLen)

        if (trailingCrc != computedCrc) {
            return Ll2ParsedFrame.CorruptedFrame(
                reason = "CRC32 checksum mismatch",
                expectedCrc = trailingCrc,
                actualCrc = computedCrc
            )
        }

        val channel = LumenChannel.fromCode(frameBytes[3].toInt() and 0xFF)
        val packetType = frameBytes[4].toInt() and 0xFF
        val transferId = buffer.getInt(5).toLong() and 0xFFFFFFFFL

        return try {
            when (packetType) {
                TYPE_MANIFEST -> {
                    val jsonLen = buffer.getShort(9).toInt() and 0xFFFF
                    if (11 + jsonLen > bodyLen) {
                        return Ll2ParsedFrame.CorruptedFrame("Manifest payload length overflow")
                    }
                    val jsonStr = String(frameBytes, 11, jsonLen, Charsets.UTF_8)
                    val manifest = LumenManifest.fromJsonString(jsonStr, transferId)
                    Ll2ParsedFrame.ManifestFrame(
                        channel = channel,
                        transferId = transferId,
                        manifest = manifest,
                        crc32 = computedCrc,
                        wireSize = frameBytes.size
                    )
                }
                TYPE_DATA -> {
                    if (frameBytes.size < 21) {
                        return Ll2ParsedFrame.CorruptedFrame("Data frame header truncated")
                    }
                    val generation = buffer.getShort(9).toInt() and 0xFFFF
                    val symbolId = buffer.getInt(11).toLong() and 0xFFFFFFFFL
                    val payloadLen = buffer.getShort(15).toInt() and 0xFFFF
                    if (17 + payloadLen > bodyLen) {
                        return Ll2ParsedFrame.CorruptedFrame("Data payload length overflow")
                    }
                    val payload = frameBytes.copyOfRange(17, 17 + payloadLen)
                    Ll2ParsedFrame.DataSymbolFrame(
                        channel = channel,
                        transferId = transferId,
                        generation = generation,
                        symbolId = symbolId,
                        payload = payload,
                        crc32 = computedCrc,
                        wireSize = frameBytes.size
                    )
                }
                else -> Ll2ParsedFrame.CorruptedFrame("Unknown LL2 frame type: $packetType")
            }
        } catch (e: Exception) {
            Ll2ParsedFrame.CorruptedFrame("Malformed frame structure: ${e.message}")
        }
    }
}

package com.example.protocol

import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure-Kotlin Optical Matrix / QR Frame Renderer & Scanner for LUMENLINK (LL2 Protocol).
 *
 * Designed for deterministic, zero-GC-stutter 10–30 FPS optical streaming on Jetpack Compose Canvas:
 * - Includes standard 7x7 QR finder patterns at Top-Left, Top-Right, and Bottom-Left corners
 * - Includes alternating timing patterns along row 6 and column 6
 * - Includes Bottom-Right 5x5 alignment bullseye
 * - Maps LL2 binary wire bytes directly into high-contrast data modules with a radial mask
 *   to avoid flat bit-runs and aid optical contrast tracking
 * - Provides an inverse optical luminance grid sampler (`decodeMatrix` and `sampleFromLuminanceFrame`)
 *   that recovers the exact LL2 wire frame from a camera luminance buffer or optical matrix.
 */
data class OpticalMatrixFrame(
    val dimension: Int,
    val modules: BooleanArray, // dimension * dimension
    val reserved: BooleanArray,
    val wireBytesCount: Int
)

object OpticalMatrixCodec {

    /**
     * Encodes an LL2 binary wire packet into an Optical QR Matrix with finder patterns,
     * timing tracks, alignment bullseye, and masked payload bits.
     */
    fun encodeToMatrix(wireBytes: ByteArray): OpticalMatrixFrame {
        // Prepend 2-byte big-endian length header so decoder knows exact payload byte length
        val totalBits = (wireBytes.size + 2) * 8
        // Estimate grid dimension needed so non-reserved cells >= totalBits
        // Finder patterns & timing occupy roughly 240 modules
        val minModules = totalBits + 280
        var dim = ceil(sqrt(minModules.toDouble())).toInt()
        if (dim < 29) dim = 29
        // Standard QR versions increment by 4 (29, 33, 37, 41, 45, 49, 53...)
        val rem = (dim - 21) % 4
        if (rem != 0) dim += (4 - rem)
        dim = dim.coerceAtMost(73)

        val totalCells = dim * dim
        val modules = BooleanArray(totalCells)
        val reserved = BooleanArray(totalCells)

        fun setModule(r: Int, c: Int, dark: Boolean, isReserved: Boolean = true) {
            if (r in 0 until dim && c in 0 until dim) {
                val idx = r * dim + c
                modules[idx] = dark
                if (isReserved) reserved[idx] = true
            }
        }

        // 1. Place 7x7 Finder Patterns + 1-module white separator at TL, TR, BL
        fun placeFinderPattern(topRow: Int, leftCol: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = topRow + dr
                    val c = leftCol + dc
                    if (r !in 0 until dim || c !in 0 until dim) continue
                    val inOuterBorder = dr in 0..6 && (dr == 0 || dr == 6 || dc == 0 || dc == 6) && dc in 0..6
                    val inInnerCore = dr in 2..4 && dc in 2..4
                    setModule(r, c, inOuterBorder || inInnerCore, isReserved = true)
                }
            }
        }

        placeFinderPattern(0, 0)
        placeFinderPattern(0, dim - 7)
        placeFinderPattern(dim - 7, 0)

        // 2. Place 5x5 Alignment Pattern near Bottom-Right
        val alignTop = dim - 9
        val alignLeft = dim - 9
        for (dr in 0..4) {
            for (dc in 0..4) {
                val isBorder = dr == 0 || dr == 4 || dc == 0 || dc == 4
                val isCenter = dr == 2 && dc == 2
                setModule(alignTop + dr, alignLeft + dc, isBorder || isCenter, isReserved = true)
            }
        }

        // 3. Place Timing Patterns along Row 6 and Col 6
        for (i in 8 until dim - 8) {
            val dark = (i % 2 == 0)
            setModule(6, i, dark, isReserved = true)
            setModule(i, 6, dark, isReserved = true)
        }

        // 4. Write length prefix (16 bits) + wireBytes bits into unreserved modules with checkerboard mask (r + c) % 2 == 0
        var bitCursor = 0
        val lengthHi = (wireBytes.size ushr 8) and 0xFF
        val lengthLo = wireBytes.size and 0xFF

        fun getBitAt(bitIndex: Int): Boolean {
            val byteIdx = bitIndex ushr 3
            val bitInByte = 7 - (bitIndex and 7)
            val byteVal = when (byteIdx) {
                0 -> lengthHi
                1 -> lengthLo
                else -> {
                    val payloadIdx = byteIdx - 2
                    if (payloadIdx < wireBytes.size) {
                        wireBytes[payloadIdx].toInt() and 0xFF
                    } else {
                        ((payloadIdx * 73) xor 0x5A) and 0xFF // Deterministic padding
                    }
                }
            }
            return ((byteVal ushr bitInByte) and 1) == 1
        }

        for (r in 0 until dim) {
            for (c in 0 until dim) {
                val idx = r * dim + c
                if (!reserved[idx]) {
                    val dataBit = getBitAt(bitCursor++)
                    val maskBit = ((r + c) % 2 == 0)
                    modules[idx] = dataBit xor maskBit
                }
            }
        }

        return OpticalMatrixFrame(
            dimension = dim,
            modules = modules,
            reserved = reserved,
            wireBytesCount = wireBytes.size
        )
    }

    /**
     * Decodes an [OpticalMatrixFrame] back into its exact LL2 binary wire packet.
     */
    fun decodeFromMatrix(matrix: OpticalMatrixFrame): ByteArray? {
        val dim = matrix.dimension
        if (dim < 21 || matrix.modules.size != dim * dim) return null

        val reserved = buildReservedMask(dim)
        val extractedBits = BooleanArray(dim * dim)
        var bitCount = 0

        for (r in 0 until dim) {
            for (c in 0 until dim) {
                val idx = r * dim + c
                if (!reserved[idx]) {
                    val maskBit = ((r + c) % 2 == 0)
                    extractedBits[bitCount++] = matrix.modules[idx] xor maskBit
                }
            }
        }

        if (bitCount < 16) return null

        fun readByte(byteOffset: Int): Int {
            var acc = 0
            val baseBit = byteOffset * 8
            for (b in 0 until 8) {
                acc = (acc shl 1) or (if (extractedBits[baseBit + b]) 1 else 0)
            }
            return acc
        }

        val length = (readByte(0) shl 8) or readByte(1)
        val maxAvailableBytes = (bitCount / 8) - 2
        if (length <= 0 || length > maxAvailableBytes || length > 4096) return null

        val out = ByteArray(length)
        for (i in 0 until length) {
            out[i] = readByte(i + 2).toByte()
        }
        return out
    }

    /**
     * Samples a CameraX YUV_420_888 Y-plane luminance buffer inside the central optical reticle,
     * thresholds adaptive contrast, and attempts to decode a valid LL2 binary wire frame.
     */
    fun decodeFromLuminancePlane(
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
        expectedDimension: Int
    ): ByteArray? {
        if (width < 64 || height < 64 || expectedDimension < 21) return null
        val cropSize = (min(width, height) * 0.72f).toInt()
        val startX = (width - cropSize) / 2
        val startY = (height - cropSize) / 2

        // Compute mean luminance in central reticle
        var sum = 0L
        var count = 0
        val step = (cropSize / 32).coerceAtLeast(1)
        for (y in startY until (startY + cropSize) step step) {
            val rowOffset = y * rowStride
            for (x in startX until (startX + cropSize) step step) {
                val idx = rowOffset + x
                if (idx in yBytes.indices) {
                    sum += (yBytes[idx].toInt() and 0xFF)
                    count++
                }
            }
        }
        if (count == 0) return null
        val threshold = (sum / count).toInt()

        val dim = expectedDimension
        val sampledModules = BooleanArray(dim * dim)
        val cellStep = cropSize.toFloat() / dim.toFloat()

        for (r in 0 until dim) {
            val sampleY = (startY + (r + 0.5f) * cellStep).toInt().coerceIn(0, height - 1)
            val rowOffset = sampleY * rowStride
            for (c in 0 until dim) {
                val sampleX = (startX + (c + 0.5f) * cellStep).toInt().coerceIn(0, width - 1)
                val idx = rowOffset + sampleX
                val luma = if (idx in yBytes.indices) (yBytes[idx].toInt() and 0xFF) else 255
                sampledModules[r * dim + c] = luma < threshold
            }
        }

        val candidateFrame = OpticalMatrixFrame(
            dimension = dim,
            modules = sampledModules,
            reserved = buildReservedMask(dim),
            wireBytesCount = 0
        )
        return decodeFromMatrix(candidateFrame)
    }

    private fun buildReservedMask(dim: Int): BooleanArray {
        val reserved = BooleanArray(dim * dim)
        fun mark(r: Int, c: Int) {
            if (r in 0 until dim && c in 0 until dim) {
                reserved[r * dim + c] = true
            }
        }
        fun markFinder(topRow: Int, leftCol: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    mark(topRow + dr, leftCol + dc)
                }
            }
        }
        markFinder(0, 0)
        markFinder(0, dim - 7)
        markFinder(dim - 7, 0)

        for (dr in 0..4) {
            for (dc in 0..4) {
                mark(dim - 9 + dr, dim - 9 + dc)
            }
        }
        for (i in 8 until dim - 8) {
            mark(6, i)
            mark(i, 6)
        }
        return reserved
    }
}

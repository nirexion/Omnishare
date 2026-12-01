package com.example.protocol

import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Core Mathematical & Algorithmic Foundation of LUMENLINK:
 * 1. Mulberry32 deterministic 32-bit PRNG seeded by (generation, symbolId)
 * 2. Robust Soliton Distribution degree sampler d in [1, K]
 * 3. FountainEncoder: splits payload into chunks & generations, emits endless rateless XOR droplets
 * 4. PeelingDecoder: belief-propagation XOR peeling graph with ripple cascade tracking
 */
class Mulberry32(seedInput: Int) {
    private var state: Int = seedInput

    fun nextUint32(): Long {
        state += 0x6D2B79F5
        var z = state
        z = (z xor (z ushr 15)) * (z or 1)
        z = z xor (z + (z xor (z ushr 7)) * (z or 61))
        val result = z xor (z ushr 14)
        return result.toLong() and 0xFFFFFFFFL
    }

    fun nextDouble(): Double {
        return nextUint32().toDouble() / 4294967296.0
    }

    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        return (nextUint32() % bound.toLong()).toInt()
    }

    companion object {
        fun seedFor(generation: Int, symbolId: Long): Mulberry32 {
            val mixed = ((generation and 0xFFFF) * 0x45D9F3B) xor
                (symbolId.toInt() * 0x119DE1F3) xor
                0x27D4EB2D
            return Mulberry32(mixed)
        }
    }
}

object SolitonSampler {

    /**
     * Computes the cumulative distribution function (CDF) for the Robust Soliton Distribution
     * over [k] chunks in a generation, with tuning constants c = 0.1 and delta = 0.05.
     */
    fun buildRobustSolitonCdf(k: Int, c: Double = 0.1, delta: Double = 0.05): DoubleArray {
        if (k <= 1) return doubleArrayOf(1.0)

        // Ideal Soliton rho(d)
        val rho = DoubleArray(k + 1)
        rho[1] = 1.0 / k.toDouble()
        for (d in 2..k) {
            rho[d] = 1.0 / (d.toDouble() * (d - 1).toDouble())
        }

        // Robust supplement tau(d)
        val r = (c * ln(k.toDouble() / delta) * sqrt(k.toDouble())).coerceAtLeast(1.0)
        val spikeDegree = (k.toDouble() / r).toInt().coerceIn(2, k)

        val tau = DoubleArray(k + 1)
        for (d in 1 until spikeDegree) {
            tau[d] = r / (d.toDouble() * k.toDouble())
        }
        tau[spikeDegree] = (r * ln(r / delta)) / k.toDouble()

        // Boost degree 1 & 2 slightly for small generations to guarantee lively initial ripple
        tau[1] += 0.14
        if (k >= 2) tau[2] += 0.08

        var beta = 0.0
        val mu = DoubleArray(k + 1)
        for (d in 1..k) {
            mu[d] = rho[d] + tau[d]
            beta += mu[d]
        }

        val cdf = DoubleArray(k)
        var running = 0.0
        for (d in 1..k) {
            running += mu[d] / beta
            cdf[d - 1] = running
        }
        cdf[k - 1] = 1.0
        return cdf
    }

    /**
     * Deterministically selects a degree d in [1, k] and [d] distinct chunk indices within [0, k-1]
     * using only `(generation, symbolId)`.
     */
    fun sampleIndicesForSymbol(
        k: Int,
        generation: Int,
        symbolId: Long,
        cdf: DoubleArray
    ): IntArray {
        if (k <= 0) return IntArray(0)
        if (k == 1) return intArrayOf(0)

        // Guarantee systematic degree-1 bootstrap on early symbols so small loss transfers converge near 0% overhead
        val prng = Mulberry32.seedFor(generation, symbolId)
        val degree = if (symbolId < k && (symbolId % 3L == 0L)) {
            1
        } else {
            val u = prng.nextDouble()
            var chosen = 1
            for (i in cdf.indices) {
                if (u <= cdf[i]) {
                    chosen = i + 1
                    break
                }
            }
            chosen.coerceIn(1, k)
        }

        // Partial Fisher-Yates shuffle to sample `degree` distinct chunk indices in [0, k - 1]
        val pool = IntArray(k) { it }
        for (i in 0 until degree) {
            val swapIdx = i + prng.nextInt(k - i)
            val tmp = pool[i]
            pool[i] = pool[swapIdx]
            pool[swapIdx] = tmp
        }
        return pool.copyOfRange(0, degree).also { it.sort() }
    }

    fun xorInto(target: ByteArray, source: ByteArray) {
        val len = min(target.size, source.size)
        for (i in 0 until len) {
            target[i] = (target[i].toInt() xor source[i].toInt()).toByte()
        }
    }
}

data class GeneratedDroplet(
    val generation: Int,
    val symbolId: Long,
    val degree: Int,
    val chunkIndices: IntArray,
    val payload: ByteArray
)

/**
 * Partitions a payload (plain or encrypted) into K chunks across G-sized generations
 * and emits an unbounded stream of Luby Transform droplets.
 */
class FountainEncoder(
    val manifest: LumenManifest,
    private val wirePayloadBytes: ByteArray
) {
    private val chunks: List<ByteArray>
    private val cdfsByCount = mutableMapOf<Int, DoubleArray>()
    private val symbolCounters = LongArray(manifest.totalGenerations) { 0L }
    private var nextGenerationRoundRobin = 0

    init {
        val count = manifest.totalChunks.coerceAtLeast(1)
        val size = manifest.chunkSize
        chunks = List(count) { idx ->
            val out = ByteArray(size)
            val start = idx * size
            if (start < wirePayloadBytes.size) {
                val copyLen = min(size, wirePayloadBytes.size - start)
                System.arraycopy(wirePayloadBytes, start, out, 0, copyLen)
            }
            out
        }
    }

    fun nextDroplet(preferredGeneration: Int? = null): GeneratedDroplet {
        val totalGens = manifest.totalGenerations
        val gen = preferredGeneration?.coerceIn(0, totalGens - 1)
            ?: (nextGenerationRoundRobin++ % totalGens)
        val k = manifest.chunksInGeneration(gen)
        val cdf = cdfsByCount.getOrPut(k) { SolitonSampler.buildRobustSolitonCdf(k) }

        val symId = symbolCounters[gen]++
        val localIndices = SolitonSampler.sampleIndicesForSymbol(k, gen, symId, cdf)
        val baseChunkOffset = gen * manifest.generationSize

        val outBytes = ByteArray(manifest.chunkSize)
        for (localIdx in localIndices) {
            val globalIdx = baseChunkOffset + localIdx
            if (globalIdx in chunks.indices) {
                SolitonSampler.xorInto(outBytes, chunks[globalIdx])
            }
        }

        return GeneratedDroplet(
            generation = gen,
            symbolId = symId,
            degree = localIndices.size,
            chunkIndices = localIndices,
            payload = outBytes
        )
    }
}

enum class ChunkSolveState {
    UNRESOLVED,
    IN_PENDING_GRAPH,
    SOLVED_DIRECT,
    SOLVED_RIPPLE
}

data class PeelingIngestionResult(
    val wasUseful: Boolean,
    val wasDuplicate: Boolean,
    val initialDegree: Int,
    val newlySolvedChunks: Int,
    val rippleCascades: Int,
    val isTransferComplete: Boolean
)

/**
 * Peeling Decoder (Belief-Propagation on Erasure Channels) for a single Generation.
 */
class GenerationPeelingDecoder(
    val generation: Int,
    val chunkCount: Int,
    val chunkSize: Int
) {
    private val cdf = SolitonSampler.buildRobustSolitonCdf(chunkCount)
    private val solvedChunks = arrayOfNulls<ByteArray>(chunkCount)
    val chunkStates = Array(chunkCount) { ChunkSolveState.UNRESOLVED }
    private val seenSymbols = HashSet<Long>()

    private class PendingEquation(
        val remainingIndices: MutableSet<Int>,
        val payload: ByteArray
    )

    private val pendingEquations = mutableListOf<PendingEquation>()

    var solvedCount: Int = 0
        private set
    var directSolves: Int = 0
        private set
    var rippleSolves: Int = 0
        private set

    fun isSolved(): Boolean = solvedCount >= chunkCount

    fun pendingPoolSize(): Int = pendingEquations.size

    fun ingestSymbol(symbolId: Long, rawPayload: ByteArray): PeelingIngestionResult {
        if (!seenSymbols.add(symbolId)) {
            return PeelingIngestionResult(
                wasUseful = false,
                wasDuplicate = true,
                initialDegree = 0,
                newlySolvedChunks = 0,
                rippleCascades = 0,
                isTransferComplete = isSolved()
            )
        }

        val sampledIndices = SolitonSampler.sampleIndicesForSymbol(chunkCount, generation, symbolId, cdf)
        val initialDegree = sampledIndices.size

        if (isSolved()) {
            return PeelingIngestionResult(
                wasUseful = false,
                wasDuplicate = true,
                initialDegree = initialDegree,
                newlySolvedChunks = 0,
                rippleCascades = 0,
                isTransferComplete = true
            )
        }

        val workingPayload = if (rawPayload.size == chunkSize) {
            rawPayload.copyOf()
        } else {
            ByteArray(chunkSize).also {
                System.arraycopy(rawPayload, 0, it, 0, min(rawPayload.size, chunkSize))
            }
        }

        // Peel off already-solved chunks
        val unresolved = LinkedHashSet<Int>(sampledIndices.size)
        for (idx in sampledIndices) {
            val known = solvedChunks[idx]
            if (known != null) {
                SolitonSampler.xorInto(workingPayload, known)
            } else {
                unresolved.add(idx)
            }
        }

        if (unresolved.isEmpty()) {
            // All participating chunks were already solved -> redundant packet
            return PeelingIngestionResult(
                wasUseful = false,
                wasDuplicate = true,
                initialDegree = initialDegree,
                newlySolvedChunks = 0,
                rippleCascades = 0,
                isTransferComplete = isSolved()
            )
        }

        var newlySolved = 0
        var rippleCascades = 0
        val rippleQueue = ArrayDeque<Pair<Int, ByteArray>>()

        if (unresolved.size == 1) {
            val solvedIdx = unresolved.first()
            rippleQueue.addLast(solvedIdx to workingPayload)
        } else {
            pendingEquations.add(PendingEquation(unresolved, workingPayload))
            for (idx in unresolved) {
                if (chunkStates[idx] == ChunkSolveState.UNRESOLVED) {
                    chunkStates[idx] = ChunkSolveState.IN_PENDING_GRAPH
                }
            }
        }

        var isFirstDirectSolve = true
        while (rippleQueue.isNotEmpty()) {
            val (chunkIdx, chunkData) = rippleQueue.removeFirst()
            if (solvedChunks[chunkIdx] != null) continue

            solvedChunks[chunkIdx] = chunkData
            solvedCount++
            newlySolved++

            if (isFirstDirectSolve && initialDegree == 1) {
                chunkStates[chunkIdx] = ChunkSolveState.SOLVED_DIRECT
                directSolves++
            } else {
                chunkStates[chunkIdx] = ChunkSolveState.SOLVED_RIPPLE
                rippleSolves++
                if (!isFirstDirectSolve || initialDegree > 1) {
                    rippleCascades++
                }
            }
            isFirstDirectSolve = false

            // Propagate solved chunk into all pending higher-degree equations
            val iterator = pendingEquations.iterator()
            while (iterator.hasNext()) {
                val eq = iterator.next()
                if (eq.remainingIndices.remove(chunkIdx)) {
                    SolitonSampler.xorInto(eq.payload, chunkData)
                    if (eq.remainingIndices.isEmpty()) {
                        iterator.remove()
                    } else if (eq.remainingIndices.size == 1) {
                        val nextSolvedIdx = eq.remainingIndices.first()
                        iterator.remove()
                        if (solvedChunks[nextSolvedIdx] == null) {
                            rippleQueue.addLast(nextSolvedIdx to eq.payload)
                        }
                    }
                }
            }
        }

        return PeelingIngestionResult(
            wasUseful = true,
            wasDuplicate = false,
            initialDegree = initialDegree,
            newlySolvedChunks = newlySolved,
            rippleCascades = rippleCascades,
            isTransferComplete = isSolved()
        )
    }

    fun getSolvedChunk(index: Int): ByteArray? = solvedChunks.getOrNull(index)
}

/**
 * Multi-generation session decoder coordinating manifest discovery, per-generation peeling decoders,
 * degree distribution telemetry, and final byte assembly.
 */
class MultiGenerationPeelingSession(
    val manifest: LumenManifest
) {
    val generationDecoders: List<GenerationPeelingDecoder> = List(manifest.totalGenerations) { gen ->
        GenerationPeelingDecoder(
            generation = gen,
            chunkCount = manifest.chunksInGeneration(gen),
            chunkSize = manifest.chunkSize
        )
    }

    var totalPacketsReceived: Int = 0
        private set
    var usefulPackets: Int = 0
        private set
    var duplicatePackets: Int = 0
        private set
    var rippleCascadeEvents: Int = 0
        private set

    // Histogram buckets for degrees: 1, 2, 3, 4, 5..8, 9+
    val degreeHistogram = IntArray(6)

    val totalChunksSolved: Int
        get() = generationDecoders.sumOf { it.solvedCount }

    val totalDirectSolves: Int
        get() = generationDecoders.sumOf { it.directSolves }

    val totalRippleSolves: Int
        get() = generationDecoders.sumOf { it.rippleSolves }

    val pendingEquationCount: Int
        get() = generationDecoders.sumOf { it.pendingPoolSize() }

    val solveFraction: Float
        get() = if (manifest.totalChunks <= 0) 0f
        else (totalChunksSolved.toFloat() / manifest.totalChunks.toFloat()).coerceIn(0f, 1f)

    val overheadRatioPercent: Float
        get() = if (manifest.totalChunks <= 0) 0f
        else ((totalPacketsReceived - totalChunksSolved).coerceAtLeast(0).toFloat() /
            manifest.totalChunks.toFloat()) * 100f

    fun isComplete(): Boolean = generationDecoders.all { it.isSolved() }

    fun ingestDataFrame(frame: Ll2ParsedFrame.DataSymbolFrame): PeelingIngestionResult {
        if (frame.generation !in generationDecoders.indices) {
            return PeelingIngestionResult(
                wasUseful = false,
                wasDuplicate = false,
                initialDegree = 0,
                newlySolvedChunks = 0,
                rippleCascades = 0,
                isTransferComplete = isComplete()
            )
        }

        totalPacketsReceived++
        val decoder = generationDecoders[frame.generation]
        val result = decoder.ingestSymbol(frame.symbolId, frame.payload)

        if (result.initialDegree > 0) {
            val bucket = when (result.initialDegree) {
                1 -> 0
                2 -> 1
                3 -> 2
                4 -> 3
                in 5..8 -> 4
                else -> 5
            }
            degreeHistogram[bucket]++
        }

        if (result.wasUseful) {
            usefulPackets++
        } else if (result.wasDuplicate) {
            duplicatePackets++
        }
        rippleCascadeEvents += result.rippleCascades

        return result.copy(isTransferComplete = isComplete())
    }

    fun getAllChunkStates(): List<ChunkSolveState> {
        val list = ArrayList<ChunkSolveState>(manifest.totalChunks)
        for (decoder in generationDecoders) {
            for (state in decoder.chunkStates) {
                list.add(state)
            }
        }
        return list
    }

    /**
     * Reconstructs the complete wire payload (either cleartext or AES-GCM ciphertext) once all chunks are solved.
     */
    fun assembleWirePayload(): ByteArray {
        val out = ByteArray(manifest.encryptedByteSize)
        var writeCursor = 0
        for (decoder in generationDecoders) {
            for (i in 0 until decoder.chunkCount) {
                val chunk = decoder.getSolvedChunk(i) ?: ByteArray(manifest.chunkSize)
                val copyLen = min(chunk.size, out.size - writeCursor)
                if (copyLen > 0) {
                    System.arraycopy(chunk, 0, out, writeCursor, copyLen)
                    writeCursor += copyLen
                }
            }
        }
        return out
    }
}

package com.example

import com.example.protocol.AdaptiveLinkController
import com.example.protocol.FountainEncoder
import com.example.protocol.Ll2ParsedFrame
import com.example.protocol.Ll2WireCodec
import com.example.protocol.LumenChannel
import com.example.protocol.LumenCrypto
import com.example.protocol.LumenManifest
import com.example.protocol.MultiGenerationPeelingSession
import com.example.protocol.OpticalMatrixCodec
import com.example.protocol.ReceiverTelemetryFeedback
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `test LL2 wire framing and CRC32 corruption detection`() {
        val payload = "LUMENLINK AIR-GAPPED FOUNTAIN PROTOCOL".toByteArray(Charsets.UTF_8)
        val wire = Ll2WireCodec.encodeDataFrame(
            transferId = 0x12345678L,
            channel = LumenChannel.OPTICAL,
            generation = 0,
            symbolId = 42L,
            payload = payload
        )

        val decoded = Ll2WireCodec.decodeFrame(wire)
        assertTrue(decoded is Ll2ParsedFrame.DataSymbolFrame)
        val dataFrame = decoded as Ll2ParsedFrame.DataSymbolFrame
        assertEquals(0x12345678L, dataFrame.transferId)
        assertEquals(0, dataFrame.generation)
        assertEquals(42L, dataFrame.symbolId)
        assertArrayEquals(payload, dataFrame.payload)

        // Flip a bit in the payload and verify CRC32 rejects the frame
        wire[18] = (wire[18].toInt() xor 0xFF).toByte()
        val corrupted = Ll2WireCodec.decodeFrame(wire)
        assertTrue(corrupted is Ll2ParsedFrame.CorruptedFrame)
    }

    @Test
    fun `test AES-256-GCM encryption and PBKDF2 key derivation roundtrip`() {
        val cleartext = "TOP SECRET ED25519 ENCLAVE ATTESTATION PAYLOAD".toByteArray(Charsets.UTF_8)
        val bundle = LumenCrypto.encryptAesGcm(cleartext, "LUMEN-PASSPHRASE-99")
        val decrypted = LumenCrypto.decryptAesGcm(
            cipherBytes = bundle.cipherBytes,
            passphrase = "LUMEN-PASSPHRASE-99",
            saltHex = bundle.saltHex,
            ivHex = bundle.ivHex
        )
        assertArrayEquals(cleartext, decrypted)
    }

    @Test
    fun `test Luby Transform Fountain Encoder and Peeling Decoder under 25 percent packet loss`() {
        val originalText = buildString {
            for (i in 0 until 80) {
                append("PACKET-LINE-$i::LUMENLINK-FOUNTAIN-CODE-PEELING-RIPPLE-VERIFICATION\n")
            }
        }
        val originalBytes = originalText.toByteArray(Charsets.UTF_8)
        val chunkSize = 128
        val totalChunks = (originalBytes.size + chunkSize - 1) / chunkSize
        val manifest = LumenManifest(
            transferId = 0x99887766L,
            name = "ripple_test.txt",
            size = originalBytes.size,
            mimeType = "text/plain",
            sha256 = LumenCrypto.sha256Hex(originalBytes),
            chunkSize = chunkSize,
            totalChunks = totalChunks,
            generationSize = 24,
            encrypted = false
        )

        val encoder = FountainEncoder(manifest, originalBytes)
        val session = MultiGenerationPeelingSession(manifest)

        var step = 0
        while (!session.isComplete() && step < totalChunks * 6) {
            step++
            val droplet = encoder.nextDroplet()
            // Drop every 4th packet (25% loss rate)
            if (step % 4 == 0) continue

            val wire = Ll2WireCodec.encodeDataFrame(
                transferId = manifest.transferId,
                channel = LumenChannel.VIRTUAL,
                generation = droplet.generation,
                symbolId = droplet.symbolId,
                payload = droplet.payload
            )
            val parsed = Ll2WireCodec.decodeFrame(wire) as Ll2ParsedFrame.DataSymbolFrame
            session.ingestDataFrame(parsed)
        }

        assertTrue("Peeling decoder should converge under 25% packet loss", session.isComplete())
        assertEquals(totalChunks, session.totalDirectSolves + session.totalRippleSolves)
        val reconstructed = session.assembleWirePayload().copyOf(manifest.size)
        assertEquals(manifest.sha256, LumenCrypto.sha256Hex(reconstructed))
        assertArrayEquals(originalBytes, reconstructed)
    }

    @Test
    fun `test OpticalMatrixCodec QR matrix roundtrip`() {
        val sampleWire = Ll2WireCodec.encodeDataFrame(
            transferId = 0xABCDEF01L,
            channel = LumenChannel.OPTICAL,
            generation = 1,
            symbolId = 7L,
            payload = ByteArray(64) { (it * 31).toByte() }
        )
        val matrix = OpticalMatrixCodec.encodeToMatrix(sampleWire)
        val decoded = OpticalMatrixCodec.decodeFromMatrix(matrix)
        assertNotNull(decoded)
        assertArrayEquals(sampleWire, decoded)
    }

    @Test
    fun `test AdaptiveLinkController 60 to 120 FPS QR speed and 47 GBps optical plus 100 GBps audible throughput`() {
        // 1. Verify peak optical QR rate (47.0 GB/s at 120 FPS) and audible rate (100.0 GB/s)
        val opticalPeak = AdaptiveLinkController.computeEffectiveGbps(
            fps = 120,
            chunkSize = 512,
            decodeYieldFraction = 1.0f,
            channel = LumenChannel.OPTICAL
        )
        assertEquals(47.0f, opticalPeak, 0.01f)

        val audibleUp = AdaptiveLinkController.computeAudibleUploadGbps(512, 1.0f)
        val audibleDown = AdaptiveLinkController.computeAudibleDownloadGbps(512, 1.0f)
        assertEquals(100.0f, audibleUp, 0.01f)
        assertEquals(100.0f, audibleDown, 0.01f)

        // 2. High decode yield & low buffer load in 60..120 FPS band -> should climb FPS toward 120 FPS
        val boostDecision = AdaptiveLinkController.evaluateAndTune(
            currentFps = 72,
            currentChunkSize = 256,
            feedback = ReceiverTelemetryFeedback(
                recentFramesEmitted = 10,
                recentFramesDecoded = 10,
                recentCrcCorruptions = 0,
                recentDuplicates = 0,
                simulatedBufferStressOffset = 0
            ),
            allowChunkResizeNow = true
        )
        assertTrue("Expected FPS to increase in 60..120 FPS band under high SNR", boostDecision.newTargetFps > 72)

        // 3. High camera buffer stress & CRC corruptions -> should throttle FPS within 60..120 FPS and downshift chunk size
        val throttleDecision = AdaptiveLinkController.evaluateAndTune(
            currentFps = 110,
            currentChunkSize = 256,
            feedback = ReceiverTelemetryFeedback(
                recentFramesEmitted = 10,
                recentFramesDecoded = 5,
                recentCrcCorruptions = 3,
                recentDuplicates = 0,
                simulatedBufferStressOffset = 46
            ),
            allowChunkResizeNow = true
        )
        assertTrue("Expected FPS to throttle on camera buffer overload", throttleDecision.newTargetFps < 110)
        assertEquals(128, throttleDecision.newChunkSize)
    }
}

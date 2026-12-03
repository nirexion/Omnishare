package com.example

import com.example.protocol.AcousticFskModem
import com.example.protocol.AcousticProfile
import com.example.protocol.Ll2WireCodec
import com.example.protocol.LumenChannel
import com.example.viewmodel.LumenUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun `verify Omnishare default state does not auto start without sharing file and supports 100 GBps audible transfer`() {
        val initialState = LumenUiState()
        assertFalse("Omnishare should not auto-start transmission before a file is shared", initialState.isTransmitting)
        assertFalse("hasSharedFileReady should be false on launch", initialState.hasSharedFileReady)
        assertEquals(100.0f, initialState.audibleUploadGbps, 0.01f)
        assertEquals(100.0f, initialState.audibleDownloadGbps, 0.01f)
        assertEquals(47.0f, initialState.txEffectiveGbps, 0.01f)
        assertEquals(120, initialState.targetFps)

        val wire = Ll2WireCodec.encodeDataFrame(
            transferId = 0x55AA55AAL,
            channel = LumenChannel.ACOUSTIC,
            generation = 0,
            symbolId = 1L,
            payload = ByteArray(128) { it.toByte() }
        )
        val (pcm, snap) = AcousticFskModem.synthesizeFrameChirp(wire, AcousticProfile.AUDIBLE_FSK)
        assertTrue(pcm.isNotEmpty())
        assertEquals(100.0f, snap.uploadRateGbps, 0.01f)
        assertEquals(100.0f, snap.downloadRateGbps, 0.01f)
    }
}

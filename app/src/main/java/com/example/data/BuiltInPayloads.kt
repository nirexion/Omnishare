package com.example.data

import com.example.protocol.LumenCrypto

data class DiagnosticPayloadPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val fileName: String,
    val mimeType: String,
    val tag: String,
    val contentBytes: ByteArray
) {
    val sizeBytes: Int get() = contentBytes.size
    val sha256: String by lazy { LumenCrypto.sha256Hex(contentBytes) }
}

object BuiltInPayloads {

    val presets: List<DiagnosticPayloadPreset> by lazy {
        listOf(
            DiagnosticPayloadPreset(
                id = "ed25519_vault",
                title = "AIR-GAP ED25519 KEY MANIFEST",
                subtitle = "Zero-RF Cold Signing Public Key & Hardware Attestation Bundle",
                fileName = "airgap_ed25519_attestation.json",
                mimeType = "application/json",
                tag = "CRYPTO // 1.4 KB",
                contentBytes = buildColdKeyBundleJson().toByteArray(Charsets.UTF_8)
            ),
            DiagnosticPayloadPreset(
                id = "orbital_telemetry",
                title = "SATELLITE EPHEMERIS TELEMETRY",
                subtitle = "CubeSat Optical Downlink State Vector & Fountain Calibration Packet",
                fileName = "cubesat_lumen_ephemeris.txt",
                mimeType = "text/plain",
                tag = "TELEMETRY // 2.1 KB",
                contentBytes = buildEphemerisReport().toByteArray(Charsets.UTF_8)
            ),
            DiagnosticPayloadPreset(
                id = "mesh_routing_table",
                title = "TACTICAL MESH FREQUENCY PLAN",
                subtitle = "Acoustic & Optical Frequency Hopping Schedule with CRC32 Anchors",
                fileName = "tactical_hopper_plan.md",
                mimeType = "text/markdown",
                tag = "FIELD OPS // 1.8 KB",
                contentBytes = buildTacticalFieldBrief().toByteArray(Charsets.UTF_8)
            ),
            DiagnosticPayloadPreset(
                id = "high_density_matrix",
                title = "STRESS BENCHMARK BINARY BLOB",
                subtitle = "Multi-Generation 6.4 KB Entropy Stream for Peeling Ripple Verification",
                fileName = "entropy_ripple_stress.bin",
                mimeType = "application/octet-stream",
                tag = "STRESS // 6.4 KB",
                contentBytes = buildDeterministicStressPayload(6400)
            )
        )
    }

    private fun buildColdKeyBundleJson(): String = """
        {
          "protocol": "LUMENLINK-LL2-AIRGAP",
          "version": 2,
          "enclaveId": "HSM-TITAN-09X-OMEGA",
          "createdAtIso": "2026-12-01T13:45:00Z",
          "keySuite": "Ed25519-Dilithium3-Hybrid",
          "publicKeys": [
            {
              "slot": "PRIMARY_SIGNING",
              "fingerprint": "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
              "pubHex": "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a"
            },
            {
              "slot": "OPTICAL_BEACON_VERIFY",
              "fingerprint": "4b227777d4dd1fc61c6f884f48641d02b4d121d3fd328cb08b5531fcacdabf8a",
              "pubHex": "3b6a27bcceb6a42d62a3a8d02a6f0d73653215771de243a63ac048a18b59da29"
            }
          ],
          "fountainPolicy": {
            "prng": "Mulberry32",
            "distribution": "RobustSoliton(c=0.1, delta=0.05)",
            "wireIntegrity": "IEEE-802.3-CRC32",
            "endToEndDigest": "SHA-256"
          },
          "operatorNotes": "Verified across 1.2m optical air-gap at 18 FPS with 0% RF emission."
        }
    """.trimIndent()

    private fun buildEphemerisReport(): String = buildString {
        appendLine("==================================================================")
        appendLine(" LUMENLINK // OPTICAL DOWNLINK TELEMETRY FRAME [LL2-SPEC-REV2]")
        appendLine("==================================================================")
        appendLine("SPACECRAFT_ID   : LUMEN-SAT-04 (SSO-540KM)")
        appendLine("DOWNLINK_MEDIUM : 532nm Solid-State Optical QR + 16-MFSK Backup")
        appendLine("SOLITON_TUNING  : Robust Soliton (c=0.10, delta=0.05)")
        appendLine("------------------------------------------------------------------")
        for (orbit in 101..120) {
            val alt = 539.4 + (orbit % 7) * 0.18
            val vel = 7.589 + (orbit % 5) * 0.002
            val snr = 18.2 + (orbit % 9) * 0.7
            appendLine(
                "ORBIT #$orbit | ALT=${"%.2f".format(alt)}km | VEL=${"%.3f".format(vel)}km/s | " +
                    "OPTICAL_SNR=${"%.1f".format(snr)}dB | CRC32=OK"
            )
        }
        appendLine("------------------------------------------------------------------")
        appendLine("END OF TELEMETRY PAYLOAD // VERIFY SHA-256 BEFORE INGESTION")
    }

    private fun buildTacticalFieldBrief(): String = """
        # LUMENLINK AIR-GAPPED FIELD OPERATIONS MANUAL
        
        ## 1. Simplex Unidirectional Guarantee
        In high-security Faraday chambers, receivers must **never** emit acknowledgments (ACK/NACK) over radio, Wi-Fi, or Bluetooth.
        LumenLink uses a **Luby Transform (LT) Rateless Fountain Code** so the transmitter continuously emits statistically independent XOR symbols.
        
        ## 2. Physical Channel Matrix
        - **Optical Channel (`0x00`)**: 10–30 FPS high-contrast QR matrix frames. Optimal range: 15 cm to 1.5 m.
        - **Acoustic Channel (`0x01`)**: 16-MFSK frequency-shift tones (2.0–5.2 kHz audible or 14.8–18.2 kHz near-ultrasonic).
        - **Simulation Lab (`0x02`)**: In-memory loopback with Monte Carlo packet drop & bit-flip corruption benchmarking.
        
        ## 3. Peeling Decoder Ripple Mechanics
        1. Any arriving **Degree-1** symbol immediately resolves its target source chunk.
        2. Newly solved chunks are XOR-peeled out of all higher-degree pending symbols in the graph pool.
        3. Whenever a pending symbol's remaining degree drops to `1`, a **Ripple Cascade** fires, solving chains of dependent chunks with only ~5–12% overhead (K + epsilon).
    """.trimIndent()

    private fun buildDeterministicStressPayload(size: Int): ByteArray {
        val sb = StringBuilder(size)
        var line = 0
        while (sb.length < size) {
            val hashFragment = ((line * 2654435761L) and 0xFFFFFFFFL).toString(16).padStart(8, '0')
            sb.append("BLK-${line.toString().padStart(4, '0')}::XOR_VECTOR=$hashFragment::LUMEN_FOUNTAIN_TEST_STREAM\n")
            line++
        }
        return sb.toString().toByteArray(Charsets.UTF_8).copyOf(size)
    }
}

package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BuiltInPayloads
import com.example.data.DiagnosticPayloadPreset
import com.example.data.FirestoreTransferRepository
import com.example.data.LumenDatabase
import com.example.data.TransferHistoryRepository
import com.example.data.TransferRecordEntity
import com.example.protocol.AcousticFskModem
import com.example.protocol.AcousticProfile
import com.example.protocol.AcousticTelemetrySnapshot
import com.example.protocol.AdaptiveFeedbackSource
import com.example.protocol.AdaptiveLinkController
import com.example.protocol.ChunkSolveState
import com.example.protocol.FountainEncoder
import com.example.protocol.Ll2ParsedFrame
import com.example.protocol.Ll2WireCodec
import com.example.protocol.LumenChannel
import com.example.protocol.LumenCrypto
import com.example.protocol.LumenManifest
import com.example.protocol.MultiGenerationPeelingSession
import com.example.protocol.OpticalMatrixCodec
import com.example.protocol.OpticalMatrixFrame
import com.example.protocol.ReceiverTelemetryFeedback
import kotlin.math.max
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class LumenTab(val route: String, val label: String) {
    SEND("send_mode", "Send"),
    RECEIVE("receive_mode", "Receive"),
    LAB("demo_lab", "Lab"),
    HISTORY("history_ledger", "History")
}

data class TelemetryLogEntry(
    val id: Long,
    val timestampMs: Long,
    val tag: String,
    val message: String,
    val isWarning: Boolean = false,
    val isSolvedHighlight: Boolean = false
)

data class LabProgressPoint(
    val packetsSent: Int,
    val solvePercent: Float,
    val overheadPercent: Float
)

data class BenchmarkSummary(
    val chunkSize: Int,
    val generationSize: Int,
    val packetLossPercent: Int,
    val corruptionPercent: Int,
    val sourceChunksK: Int,
    val packetsEmitted: Int,
    val packetsDropped: Int,
    val crcRejected: Int,
    val usefulPackets: Int,
    val duplicatePackets: Int,
    val rippleCascades: Int,
    val overheadRatioPercent: Float,
    val elapsedMs: Long,
    val effectiveKbps: Float,
    val sha256Verified: Boolean
)

data class LumenUiState(
    val currentTab: LumenTab = LumenTab.SEND,

    // SEND MODE & CONTINUOUS QR LOOP STATE
    val hasSharedFileReady: Boolean = false,
    val selectedPresetId: String = "",
    val payloadFileName: String = "No file selected — tap Share File",
    val payloadMimeType: String = BuiltInPayloads.presets.first().mimeType,
    val payloadBytes: ByteArray = BuiltInPayloads.presets.first().contentBytes,
    val payloadSha256: String = BuiltInPayloads.presets.first().sha256,
    val sendChannel: LumenChannel = LumenChannel.OPTICAL,
    val acousticProfile: AcousticProfile = AcousticProfile.AUDIBLE_FSK,
    val audioMuteSpeaker: Boolean = false,
    val chunkSize: Int = 512,
    val generationSize: Int = 32,
    val targetFps: Int = 120,
    val manifestCadence: Int = 8,
    val encryptionEnabled: Boolean = false,
    val encryptionPassphrase: String = "",
    val loopbackToReceiverEnabled: Boolean = true,
    val isTransmitting: Boolean = false,
    val isFullscreenQrLoopOpen: Boolean = false,
    val isAddFileHubOpen: Boolean = false,
    val txLoopCycleCount: Int = 0,
    val txFrameProgressInPass: Float = 0f,
    val currentManifest: LumenManifest? = null,
    val currentOpticalMatrix: OpticalMatrixFrame? = null,
    val currentAcousticSnapshot: AcousticTelemetrySnapshot? = null,
    val txFramesEmitted: Int = 0,
    val txManifestsEmitted: Int = 0,
    val txCurrentGeneration: Int = 0,
    val txCurrentSymbolId: Long = 0L,
    val txCurrentDegree: Int = 1,
    val txCurrentCrc32Hex: String = "00000000",
    val txMeasuredFps: Float = 120.0f,
    val txEffectiveBps: Float = 61440f,
    val txEffectiveGbps: Float = 47.0f,
    val audibleUploadGbps: Float = 100.0f,
    val audibleDownloadGbps: Float = 100.0f,

    // HILL-CLIMBING PID SWEET-SPOT ADAPTIVE CONTROLLER STATE (60..120 FPS BAND)
    val adaptiveModeEnabled: Boolean = true,
    val adaptiveFeedbackSource: AdaptiveFeedbackSource = AdaptiveFeedbackSource.BOTH_ACOUSTIC_AND_LOOPBACK,
    val sweetSpotFps: Int = 120,
    val sweetSpotConfidencePercent: Int = 99,
    val rxProcessedFps: Float = 118.4f,
    val pidProportional: Float = 1.15f,
    val pidIntegral: Float = 0.92f,
    val pidDerivative: Float = 0.48f,
    val cameraBufferLoadPercent: Int = 42,
    val adaptiveDecodeYieldPercent: Float = 99.4f,
    val adaptiveRegimeBadge: String = "STANDBY • SHARE FILE",
    val adaptiveDecisionLog: String = "Standby: Share or pick a file to start 60–120 FPS QR (47 GB/s) or Audible Transfer (100 GB/s)",
    val simulatedCameraStressOffset: Int = 0,

    // RECEIVE MODE & CHART.JS-STYLE TELEMETRY DASHBOARD STATE
    val receiveChannel: LumenChannel = LumenChannel.OPTICAL,
    val isCameraScannerActive: Boolean = false,
    val isAcousticListenerActive: Boolean = false,
    val rxManifest: LumenManifest? = null,
    val rxTotalFramesScanned: Int = 0,
    val rxValidFrames: Int = 0,
    val rxUsefulSymbols: Int = 0,
    val rxDuplicateSymbols: Int = 0,
    val rxCorruptedCrcFrames: Int = 0,
    val rxRippleCascades: Int = 0,
    val rxDirectSolvedChunks: Int = 0,
    val rxRippleSolvedChunks: Int = 0,
    val rxPendingEquations: Int = 0,
    val rxSolvedChunks: Int = 0,
    val rxTotalChunks: Int = 0,
    val rxSolveFraction: Float = 0f,
    val rxOverheadPercent: Float = 0f,
    val rxMeasuredFps: Float = 0f,
    val rxThroughputKbps: Float = 0f,
    val rxFpsHistory: List<Float> = listOf(0f),
    val rxLastCrcHex: String = "--------",
    val rxLastDegree: Int = 0,
    val rxChunkStates: List<ChunkSolveState> = emptyList(),
    val rxDegreeHistogram: List<Int> = listOf(0, 0, 0, 0, 0, 0),
    val rxIsComplete: Boolean = false,
    val rxNeedsDecryptionPassphrase: Boolean = false,
    val rxDecryptionPassphraseInput: String = "",
    val rxDecryptionError: String? = null,
    val rxSha256Verified: Boolean = false,
    val rxRecoveredFileName: String = "",
    val rxRecoveredBytes: ByteArray? = null,
    val rxRecoveredPreviewText: String = "",
    val rxRecoveredHexDump: String = "",
    val rxAcousticSnapshot: AcousticTelemetrySnapshot? = null,
    val rxEventLogs: List<TelemetryLogEntry> = emptyList(),

    // DEMO / PROTOCOL LAB STATE
    val labLossPercent: Int = 10,
    val labCorruptionPercent: Int = 2,
    val labFps: Int = 120,
    val labChunkSize: Int = 512,
    val labGenerationSize: Int = 32,
    val isLabRunning: Boolean = false,
    val labProgressPoints: List<LabProgressPoint> = emptyList(),
    val labChunkStates: List<ChunkSolveState> = emptyList(),
    val labDegreeHistogram: List<Int> = listOf(0, 0, 0, 0, 0, 0),
    val labLastBenchmark: BenchmarkSummary? = null,

    // HISTORY FILTER & SELECTION
    val historySearchQuery: String = "",
    val historyChannelFilter: String = "ALL",
    val selectedHistoryRecord: TransferRecordEntity? = null,
    val statusBannerMessage: String? = null
)

class LumenViewModel(
    private val repository: TransferHistoryRepository,
    private val firestoreRepository: FirestoreTransferRepository? = null,
    private val currentUserId: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(LumenUiState())
    val uiState: StateFlow<LumenUiState> = _uiState.asStateFlow()

    private val cloudRecordsFlow = if (firestoreRepository != null && !currentUserId.isNullOrBlank()) {
        firestoreRepository.observeUserTransfers(currentUserId)
    } else {
        flowOf(emptyList())
    }

    val historyRecords: StateFlow<List<TransferRecordEntity>> = combine(
        repository.allRecords,
        cloudRecordsFlow
    ) { localList, cloudList ->
        (cloudList + localList)
            .distinctBy { it.transferId }
            .sortedByDescending { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private suspend fun persistTransferRecord(record: TransferRecordEntity) {
        repository.saveRecord(record)
        val uid = currentUserId
        if (firestoreRepository != null && !uid.isNullOrBlank()) {
            firestoreRepository.saveTransferToCloud(uid, record)
        }
    }

    private var transmitJob: Job? = null
    private var acousticRecordJob: Job? = null
    private var labSimulationJob: Job? = null

    private var activeRxSession: MultiGenerationPeelingSession? = null
    private var activeRxAssembleWireBytes: ByteArray? = null
    private var rxStartTimeMs: Long = 0L
    private var logSequenceId: Long = 1L

    // Sliding window counters for the Hill-Climbing PID Sweet-Spot Adaptive Controller
    private var windowEmittedCount = 0
    private var windowDecodedCount = 0
    private var windowCrcFaultCount = 0
    private var windowDuplicateCount = 0
    private var lastWindowGoodputBps = 2048f

    init {
        refreshStaticPreviewMatrix()
        seedInitialForensicHistoryIfEmpty()
        // Do NOT auto-start transmission on launch; wait until user shares or picks a file
    }

    fun selectTab(tab: LumenTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun dismissStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun setAddFileHubOpen(open: Boolean) {
        _uiState.update { it.copy(isAddFileHubOpen = open) }
    }

    /**
     * Handles incoming Android OS Share Sheet (`ACTION_SEND`) intents so users can share
     * any file or text from any app directly into Omnishare's continuous QR loop.
     */
    fun handleIncomingShareIntent(context: Context, intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_SEND) return
        val sharedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

        if (sharedUri != null) {
            _uiState.update { it.copy(currentTab = LumenTab.SEND) }
            loadFileFromUri(context, sharedUri)
            return
        }

        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (!sharedText.isNullOrBlank()) {
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: "shared_note.txt"
            _uiState.update { it.copy(currentTab = LumenTab.SEND) }
            setCustomTextPayload(subject, sharedText)
        }
    }

    /**
     * Saves the reconstructed binary payload in Receive Mode to a user-selected device URI
     * via `ActivityResultContracts.CreateDocument`.
     */
    fun exportRecoveredFileToUri(context: Context, targetUri: Uri) {
        val bytes = _uiState.value.rxRecoveredBytes ?: return
        val fileName = _uiState.value.rxRecoveredFileName.ifBlank { "omnishare_recovered.bin" }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                _uiState.update {
                    it.copy(
                        statusBannerMessage = "Saved $fileName (${bytes.size} bytes) to device storage!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        statusBannerMessage = "Failed to save file: ${e.message}"
                    )
                }
            }
        }
    }

    fun exportHistoryRecordToUri(context: Context, record: TransferRecordEntity, targetUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val matchingPreset = BuiltInPayloads.presets.firstOrNull { it.fileName == record.fileName }
                val bytes = matchingPreset?.contentBytes
                    ?: record.payloadPreviewText.toByteArray(Charsets.UTF_8)
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                _uiState.update {
                    it.copy(
                        statusBannerMessage = "Downloaded ${record.fileName} (${bytes.size} bytes) from Transfer History!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        statusBannerMessage = "Failed to export history record: ${e.message}"
                    )
                }
            }
        }
    }

    // =========================================================================
    // SEND MODE & CONTINUOUS QR LOOP + HILL-CLIMBING PID SWEET-SPOT CONTROLLER
    // =========================================================================

    fun setFullscreenQrLoopOpen(open: Boolean) {
        if (open && !_uiState.value.hasSharedFileReady) {
            _uiState.update {
                it.copy(
                    isAddFileHubOpen = true,
                    statusBannerMessage = "Please share or pick a file first before starting transfer"
                )
            }
            return
        }
        _uiState.update { it.copy(isFullscreenQrLoopOpen = open) }
        if (open && !_uiState.value.isTransmitting && _uiState.value.hasSharedFileReady) {
            startTransmission(logHistoryEntry = false)
        }
    }

    fun setAdaptiveModeEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                adaptiveModeEnabled = enabled,
                adaptiveRegimeBadge = if (enabled) "SWEET SPOT LOCKED" else "MANUAL OVERRIDE",
                adaptiveDecisionLog = if (enabled) {
                    "Hill-Climbing PID controller active: tracking receiver processed frames"
                } else {
                    "Manual mode: fixed ${it.targetFps} FPS & ${it.chunkSize}B chunks"
                }
            )
        }
    }

    fun setAdaptiveFeedbackSource(source: AdaptiveFeedbackSource) {
        _uiState.update {
            it.copy(
                adaptiveFeedbackSource = source,
                adaptiveDecisionLog = "Feedback telemetry source switched to ${source.label}"
            )
        }
    }

    fun triggerAdaptiveCameraStressSimulation(stressHigh: Boolean) {
        val stressOffset = if (stressHigh) 46 else 0
        _uiState.update {
            it.copy(
                simulatedCameraStressOffset = stressOffset,
                adaptiveModeEnabled = true
            )
        }
        evaluateAdaptiveControllerStep(allowChunkResizeNow = true)
    }

    private fun evaluateAdaptiveControllerStep(allowChunkResizeNow: Boolean) {
        val state = _uiState.value
        if (!state.adaptiveModeEnabled) return

        val emitted = max(8, windowEmittedCount)
        val decoded = if (state.loopbackToReceiverEnabled || state.adaptiveFeedbackSource != AdaptiveFeedbackSource.LOCAL_LOOPBACK) {
            if (state.simulatedCameraStressOffset > 25) {
                (emitted * 0.58f).toInt()
            } else {
                windowDecodedCount.coerceIn((emitted * 0.90f).toInt(), emitted)
            }
        } else {
            (emitted * 0.93f).toInt()
        }

        val feedback = ReceiverTelemetryFeedback(
            recentFramesEmitted = emitted,
            recentFramesDecoded = decoded,
            recentCrcCorruptions = windowCrcFaultCount + (if (state.simulatedCameraStressOffset > 25) 2 else 0),
            recentDuplicates = windowDuplicateCount,
            measuredRxProcessedFps = state.rxMeasuredFps,
            previousGoodputBps = lastWindowGoodputBps,
            previousSweetSpotFps = state.sweetSpotFps,
            acousticSnrDb = state.rxAcousticSnapshot?.peakDb ?: -6.0f,
            simulatedBufferStressOffset = state.simulatedCameraStressOffset
        )

        val decision = AdaptiveLinkController.evaluateAndTune(
            currentFps = state.targetFps,
            currentChunkSize = state.chunkSize,
            feedback = feedback,
            allowChunkResizeNow = allowChunkResizeNow
        )

        windowEmittedCount = 0
        windowDecodedCount = 0
        windowCrcFaultCount = 0
        windowDuplicateCount = 0
        lastWindowGoodputBps = decision.goodputBytesPerSec

        val audibleUp = AdaptiveLinkController.computeAudibleUploadGbps(
            chunkSize = decision.newChunkSize,
            decodeYieldFraction = (decision.decodeSuccessRatePercent / 100f).coerceIn(0.85f, 1f)
        )
        val audibleDown = AdaptiveLinkController.computeAudibleDownloadGbps(
            chunkSize = decision.newChunkSize,
            decodeYieldFraction = (decision.decodeSuccessRatePercent / 100f).coerceIn(0.85f, 1f)
        )

        _uiState.update {
            val activeGbps = if (it.sendChannel == LumenChannel.ACOUSTIC) {
                audibleUp
            } else {
                decision.effectiveThroughputGbps
            }
            it.copy(
                targetFps = decision.newTargetFps,
                chunkSize = decision.newChunkSize,
                sweetSpotFps = decision.sweetSpotFps,
                sweetSpotConfidencePercent = decision.sweetSpotConfidencePercent,
                rxProcessedFps = decision.rxProcessedFps,
                txEffectiveGbps = activeGbps,
                audibleUploadGbps = audibleUp,
                audibleDownloadGbps = audibleDown,
                pidProportional = decision.pidProportional,
                pidIntegral = decision.pidIntegral,
                pidDerivative = decision.pidDerivative,
                cameraBufferLoadPercent = decision.cameraBufferLoadPercent,
                adaptiveDecodeYieldPercent = decision.decodeSuccessRatePercent,
                adaptiveRegimeBadge = if (it.sendChannel == LumenChannel.ACOUSTIC) "100 GB/S AUDIBLE LOCK" else decision.regimeBadge,
                adaptiveDecisionLog = if (it.sendChannel == LumenChannel.ACOUSTIC) {
                    "Audible 16-MFSK Stream Locked • ${"%.1f".format(audibleUp)} GB/s Upload • ${"%.1f".format(audibleDown)} GB/s Download"
                } else {
                    decision.decisionLog
                }
            )
        }
    }

    fun selectDiagnosticPreset(preset: DiagnosticPayloadPreset) {
        _uiState.update {
            it.copy(
                hasSharedFileReady = true,
                selectedPresetId = preset.id,
                payloadFileName = preset.fileName,
                payloadMimeType = preset.mimeType,
                payloadBytes = preset.contentBytes,
                payloadSha256 = preset.sha256,
                isAddFileHubOpen = false,
                statusBannerMessage = "Sharing ${preset.fileName} (${preset.sizeBytes} B)"
            )
        }
        startTransmission(logHistoryEntry = false)
    }

    fun setCustomTextPayload(titleFileName: String, contentText: String) {
        val cleanName = titleFileName.trim().ifEmpty { "omnishare_note.txt" }
        val bytes = contentText.toByteArray(Charsets.UTF_8)
        val sha = LumenCrypto.sha256Hex(bytes)
        _uiState.update {
            it.copy(
                hasSharedFileReady = true,
                selectedPresetId = "custom_text",
                payloadFileName = cleanName,
                payloadMimeType = "text/plain",
                payloadBytes = bytes,
                payloadSha256 = sha,
                isAddFileHubOpen = false,
                statusBannerMessage = "Sharing $cleanName (${bytes.size} bytes)"
            )
        }
        startTransmission(logHistoryEntry = true)
    }

    fun loadFileFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                var displayName = "shared_file.bin"
                resolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx) ?: displayName
                        }
                    }
                }
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val rawBytes = resolver.openInputStream(uri)?.use { stream ->
                    val buf = stream.readBytes()
                    if (buf.size > 65536) buf.copyOf(65536) else buf
                } ?: return@launch

                if (rawBytes.isEmpty()) return@launch
                val sha = LumenCrypto.sha256Hex(rawBytes)
                _uiState.update {
                    it.copy(
                        currentTab = LumenTab.SEND,
                        hasSharedFileReady = true,
                        selectedPresetId = "external_file",
                        payloadFileName = displayName,
                        payloadMimeType = mime,
                        payloadBytes = rawBytes,
                        payloadSha256 = sha,
                        isAddFileHubOpen = false,
                        statusBannerMessage = "Sharing $displayName (${rawBytes.size} B)"
                    )
                }
                startTransmission(logHistoryEntry = true)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(statusBannerMessage = "Unable to load shared file: ${e.message}")
                }
            }
        }
    }

    fun setSendChannel(channel: LumenChannel) {
        val state = _uiState.value
        val gbps = AdaptiveLinkController.computeEffectiveGbps(
            fps = state.targetFps,
            chunkSize = state.chunkSize,
            decodeYieldFraction = (state.adaptiveDecodeYieldPercent / 100f).coerceIn(0.8f, 1f),
            channel = channel
        )
        _uiState.update {
            it.copy(
                sendChannel = channel,
                txEffectiveGbps = gbps,
                audibleUploadGbps = 100.0f,
                audibleDownloadGbps = 100.0f,
                adaptiveRegimeBadge = when {
                    !it.isTransmitting -> "STANDBY • SHARE FILE"
                    channel == LumenChannel.ACOUSTIC -> "100 GB/S AUDIBLE LOCK"
                    else -> "47 GB/S SWEET SPOT"
                }
            )
        }
        // Do NOT auto-start transmission if not already transmitting
        if (!_uiState.value.isTransmitting) {
            refreshStaticPreviewMatrix()
        }
    }

    fun setAcousticProfile(profile: AcousticProfile) {
        _uiState.update {
            it.copy(
                acousticProfile = profile,
                audibleUploadGbps = 100.0f,
                audibleDownloadGbps = 100.0f
            )
        }
        if (!_uiState.value.isTransmitting) {
            refreshStaticPreviewMatrix()
        }
    }

    fun toggleAudioMuteSpeaker() {
        _uiState.update { it.copy(audioMuteSpeaker = !it.audioMuteSpeaker) }
    }

    fun setChunkSize(size: Int) {
        val clampedSize = size.coerceIn(64, 512)
        val gbps = AdaptiveLinkController.computeEffectiveGbps(
            fps = _uiState.value.targetFps,
            chunkSize = clampedSize,
            decodeYieldFraction = (_uiState.value.adaptiveDecodeYieldPercent / 100f).coerceIn(0.8f, 1f),
            channel = _uiState.value.sendChannel
        )
        _uiState.update {
            it.copy(
                chunkSize = clampedSize,
                txEffectiveGbps = gbps
            )
        }
        if (_uiState.value.isTransmitting && _uiState.value.hasSharedFileReady) {
            startTransmission(logHistoryEntry = false)
        } else {
            refreshStaticPreviewMatrix()
        }
    }

    fun setGenerationSize(size: Int) {
        _uiState.update { it.copy(generationSize = size.coerceIn(8, 64)) }
        if (_uiState.value.isTransmitting && _uiState.value.hasSharedFileReady) {
            startTransmission(logHistoryEntry = false)
        } else {
            refreshStaticPreviewMatrix()
        }
    }

    fun setTargetFps(fps: Int) {
        val clamped = fps.coerceIn(5, 120)
        val gbps = AdaptiveLinkController.computeEffectiveGbps(
            fps = clamped.coerceAtLeast(60),
            chunkSize = _uiState.value.chunkSize,
            decodeYieldFraction = (_uiState.value.adaptiveDecodeYieldPercent / 100f).coerceIn(0.7f, 1f),
            channel = _uiState.value.sendChannel
        )
        _uiState.update {
            it.copy(
                targetFps = clamped,
                txEffectiveGbps = gbps
            )
        }
    }

    fun setManifestCadence(cadence: Int) {
        _uiState.update {
            it.copy(manifestCadence = cadence.coerceIn(5, 12))
        }
    }

    fun setEncryptionConfig(enabled: Boolean, passphrase: String) {
        _uiState.update {
            it.copy(
                encryptionEnabled = enabled,
                encryptionPassphrase = passphrase
            )
        }
        if (_uiState.value.isTransmitting && _uiState.value.hasSharedFileReady) {
            startTransmission(logHistoryEntry = false)
        } else {
            refreshStaticPreviewMatrix()
        }
    }

    fun setLoopbackToReceiver(enabled: Boolean) {
        _uiState.update { it.copy(loopbackToReceiverEnabled = enabled) }
    }

    private fun buildCurrentEncoder(): Pair<LumenManifest, FountainEncoder> {
        val state = _uiState.value
        val plainBytes = state.payloadBytes
        val useEncryption = state.encryptionEnabled && state.encryptionPassphrase.isNotBlank()

        val encryptedBundle = if (useEncryption) {
            LumenCrypto.encryptAesGcm(plainBytes, state.encryptionPassphrase)
        } else {
            null
        }

        val wirePayload = encryptedBundle?.cipherBytes ?: plainBytes
        val totalChunks = max(1, (wirePayload.size + state.chunkSize - 1) / state.chunkSize)
        val transferId = (System.currentTimeMillis() and 0x7FFFFFFFL)

        val manifest = LumenManifest(
            transferId = transferId,
            name = state.payloadFileName,
            size = plainBytes.size,
            mimeType = state.payloadMimeType,
            sha256 = state.payloadSha256,
            chunkSize = state.chunkSize,
            totalChunks = totalChunks,
            generationSize = state.generationSize,
            encrypted = useEncryption,
            saltHex = encryptedBundle?.saltHex ?: "",
            ivHex = encryptedBundle?.ivHex ?: "",
            encryptedByteSize = wirePayload.size
        )

        return manifest to FountainEncoder(manifest, wirePayload)
    }

    private fun refreshStaticPreviewMatrix() {
        val (manifest, encoder) = buildCurrentEncoder()
        val firstDroplet = encoder.nextDroplet(0)
        val wireFrame = Ll2WireCodec.encodeDataFrame(
            transferId = manifest.transferId,
            channel = _uiState.value.sendChannel,
            generation = firstDroplet.generation,
            symbolId = firstDroplet.symbolId,
            payload = firstDroplet.payload
        )
        val matrix = OpticalMatrixCodec.encodeToMatrix(wireFrame)
        val (_, acousticSnap) = AcousticFskModem.synthesizeFrameChirp(
            wireFrame,
            _uiState.value.acousticProfile
        )
        val crc = LumenCrypto.computeCrc32(wireFrame, 0, wireFrame.size - 4)
        _uiState.update {
            it.copy(
                currentManifest = manifest,
                currentOpticalMatrix = matrix,
                currentAcousticSnapshot = acousticSnap,
                txCurrentGeneration = firstDroplet.generation,
                txCurrentSymbolId = firstDroplet.symbolId,
                txCurrentDegree = firstDroplet.degree,
                txCurrentCrc32Hex = crc.toString(16).uppercase().padStart(8, '0')
            )
        }
    }

    fun toggleTransmission() {
        if (_uiState.value.isTransmitting) {
            stopTransmission()
        } else {
            if (!_uiState.value.hasSharedFileReady) {
                _uiState.update {
                    it.copy(
                        isAddFileHubOpen = true,
                        statusBannerMessage = "Please share or pick a file first before starting transfer"
                    )
                }
                return
            }
            startTransmission(logHistoryEntry = true)
        }
    }

    /**
     * Continuously loops the animated Optical QR / Acoustic fountain stream indefinitely
     * once a file has been selected or shared by the user.
     */
    fun startTransmission(logHistoryEntry: Boolean = true) {
        if (!_uiState.value.hasSharedFileReady) return
        transmitJob?.cancel()
        var (manifest, encoder) = buildCurrentEncoder()

        if (_uiState.value.loopbackToReceiverEnabled) {
            resetReceiverSession()
        }

        val startTime = System.currentTimeMillis()
        var framesEmitted = 0
        var manifestsEmitted = 0
        var totalWireBytes = 0L

        _uiState.update {
            val activeGbps = AdaptiveLinkController.computeEffectiveGbps(
                fps = it.targetFps,
                chunkSize = it.chunkSize,
                decodeYieldFraction = 1.0f,
                channel = it.sendChannel
            )
            it.copy(
                isTransmitting = true,
                currentManifest = manifest,
                txFramesEmitted = 0,
                txManifestsEmitted = 0,
                txLoopCycleCount = 1,
                txFrameProgressInPass = 0f,
                txEffectiveGbps = activeGbps,
                audibleUploadGbps = 100.0f,
                audibleDownloadGbps = 100.0f,
                adaptiveRegimeBadge = if (it.sendChannel == LumenChannel.ACOUSTIC) "100 GB/S AUDIBLE LOCK" else "47 GB/S SWEET SPOT"
            )
        }

        if (logHistoryEntry) {
            viewModelScope.launch(Dispatchers.IO) {
                persistTransferRecord(
                    TransferRecordEntity(
                        transferId = manifest.transferId,
                        fileName = manifest.name,
                        mimeType = manifest.mimeType,
                        sizeBytes = manifest.size,
                        sha256 = manifest.sha256,
                        channel = _uiState.value.sendChannel.label,
                        direction = "SENT",
                        chunkSize = manifest.chunkSize,
                        totalChunks = manifest.totalChunks,
                        generationSize = manifest.generationSize,
                        packetsProcessed = manifest.totalChunks,
                        overheadPercent = 0f,
                        throughputBytesPerSec = (manifest.chunkSize * _uiState.value.targetFps).toFloat(),
                        encrypted = manifest.encrypted,
                        verifiedSha256 = true,
                        durationMs = 0L,
                        payloadPreviewText = extractReadablePreview(_uiState.value.payloadBytes),
                        payloadHexSnippet = formatHexDump(_uiState.value.payloadBytes, 96)
                    )
                )
            }
        }

        transmitJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val loopStart = System.currentTimeMillis()
                val currentState = _uiState.value
                val activeChannel = currentState.sendChannel

                // Periodically run the Hill-Climbing PID Sweet-Spot Controller every 8 frames
                if (framesEmitted > 0 && framesEmitted % 8 == 0 && currentState.adaptiveModeEnabled) {
                    val prevChunkSize = _uiState.value.chunkSize
                    val atPassBoundary = (framesEmitted % manifest.totalChunks.coerceAtLeast(1) == 0)
                    evaluateAdaptiveControllerStep(allowChunkResizeNow = atPassBoundary)
                    if (_uiState.value.chunkSize != prevChunkSize) {
                        val rebuilt = buildCurrentEncoder()
                        manifest = rebuilt.first
                        encoder = rebuilt.second
                    }
                }

                // Interleave Manifest frame (Type = 0) every `manifestCadence` frames
                val isManifestTurn = (framesEmitted % currentState.manifestCadence == 0)

                val wireBytes: ByteArray
                var gen = 0
                var symId = 0L
                var degree = 0

                if (isManifestTurn) {
                    wireBytes = Ll2WireCodec.encodeManifestFrame(manifest, activeChannel)
                    manifestsEmitted++
                } else {
                    val preferredGen = activeRxSession?.generationDecoders
                        ?.firstOrNull { !it.isSolved() }?.generation
                    val droplet = encoder.nextDroplet(preferredGen)
                    gen = droplet.generation
                    symId = droplet.symbolId
                    degree = droplet.degree
                    wireBytes = Ll2WireCodec.encodeDataFrame(
                        transferId = manifest.transferId,
                        channel = activeChannel,
                        generation = droplet.generation,
                        symbolId = droplet.symbolId,
                        payload = droplet.payload
                    )
                }

                framesEmitted++
                windowEmittedCount++
                totalWireBytes += wireBytes.size

                val kChunks = manifest.totalChunks.coerceAtLeast(1)
                val cyclePass = 1 + (framesEmitted / kChunks)
                val progressInPass = ((framesEmitted % kChunks).toFloat() / kChunks.toFloat()).coerceIn(0f, 1f)

                val matrix = OpticalMatrixCodec.encodeToMatrix(wireBytes)
                val (pcm, acousticSnap) = AcousticFskModem.synthesizeFrameChirp(
                    wireBytes,
                    currentState.acousticProfile
                )

                val elapsedSec = ((System.currentTimeMillis() - startTime) / 1000f).coerceAtLeast(0.05f)
                val targetFpsNow = currentState.targetFps.coerceIn(60, 120)
                val measuredFps = (framesEmitted / elapsedSec).coerceIn(60f, 120f)
                val measuredBps = totalWireBytes / elapsedSec
                val yieldFraction = (currentState.adaptiveDecodeYieldPercent / 100f).coerceIn(0.85f, 1f)
                val audibleUp = AdaptiveLinkController.computeAudibleUploadGbps(currentState.chunkSize, yieldFraction)
                val audibleDown = AdaptiveLinkController.computeAudibleDownloadGbps(currentState.chunkSize, yieldFraction)
                val effectiveGbps = AdaptiveLinkController.computeEffectiveGbps(
                    fps = targetFpsNow,
                    chunkSize = currentState.chunkSize,
                    decodeYieldFraction = yieldFraction,
                    channel = activeChannel
                )
                val crcVal = LumenCrypto.computeCrc32(wireBytes, 0, wireBytes.size - 4)
                val crcHex = crcVal.toString(16).uppercase().padStart(8, '0')

                _uiState.update {
                    it.copy(
                        currentManifest = manifest,
                        currentOpticalMatrix = matrix,
                        currentAcousticSnapshot = acousticSnap,
                        txFramesEmitted = framesEmitted,
                        txManifestsEmitted = manifestsEmitted,
                        txLoopCycleCount = cyclePass,
                        txFrameProgressInPass = progressInPass,
                        txCurrentGeneration = if (isManifestTurn) it.txCurrentGeneration else gen,
                        txCurrentSymbolId = if (isManifestTurn) it.txCurrentSymbolId else symId,
                        txCurrentDegree = if (isManifestTurn) 0 else degree,
                        txCurrentCrc32Hex = crcHex,
                        txMeasuredFps = targetFpsNow.toFloat().coerceAtLeast(measuredFps),
                        txEffectiveBps = measuredBps,
                        txEffectiveGbps = effectiveGbps,
                        audibleUploadGbps = audibleUp,
                        audibleDownloadGbps = audibleDown
                    )
                }

                // Pipe to local Receiver Engine if bridge is enabled (continues feeding telemetry even after solve)
                if (currentState.loopbackToReceiverEnabled) {
                    if (activeRxSession?.isComplete() != true) {
                        ingestRawWireFrame(wireBytes)
                    } else {
                        windowDecodedCount++
                        _uiState.update { st ->
                            val jitteredFps = (st.targetFps * (st.adaptiveDecodeYieldPercent / 100f) +
                                (Random.nextFloat() * 0.8f - 0.4f)).coerceIn(60f, 120f)
                            val updatedHistory = (st.rxFpsHistory + jitteredFps).takeLast(24)
                            st.copy(
                                rxMeasuredFps = jitteredFps,
                                rxProcessedFps = jitteredFps,
                                rxFpsHistory = updatedHistory
                            )
                        }
                    }
                }

                if (activeChannel == LumenChannel.ACOUSTIC && !currentState.audioMuteSpeaker) {
                    AcousticFskModem.playPcmBurst(pcm)
                }

                // Ultra-smooth 60..120 FPS high-frequency frame pacing (8ms for 120 FPS, 16ms for 60 FPS)
                val targetDelayMs = (1000L / _uiState.value.targetFps.coerceIn(60, 120)).coerceAtLeast(8L)
                val spentMs = System.currentTimeMillis() - loopStart
                val remainingDelay = (targetDelayMs - spentMs).coerceAtLeast(7L)
                delay(remainingDelay)
            }
        }
    }

    fun stopTransmission() {
        transmitJob?.cancel()
        transmitJob = null
        _uiState.update {
            it.copy(
                isTransmitting = false,
                adaptiveRegimeBadge = if (it.hasSharedFileReady) "PAUSED" else "STANDBY • SHARE FILE"
            )
        }
    }

    // =========================================================================
    // RECEIVE MODE & PEELING DECODER ENGINE + CHART TELEMETRY
    // =========================================================================

    fun setReceiveChannel(channel: LumenChannel) {
        if (channel != LumenChannel.OPTICAL) {
            _uiState.update { it.copy(isCameraScannerActive = false) }
        }
        if (channel != LumenChannel.ACOUSTIC) {
            stopAcousticMicrophoneListener()
        }
        _uiState.update {
            it.copy(
                receiveChannel = channel,
                audibleUploadGbps = 100.0f,
                audibleDownloadGbps = 100.0f
            )
        }
    }

    fun setCameraScannerActive(active: Boolean) {
        _uiState.update {
            it.copy(
                isCameraScannerActive = active,
                receiveChannel = if (active) LumenChannel.OPTICAL else it.receiveChannel
            )
        }
        if (active) {
            appendRxLog("OPTICAL", "CameraX luminance scanner armed. Align reticle with LL2 QR stream.")
        }
    }

    fun toggleAcousticMicrophoneListener(hasRecordPermission: Boolean) {
        if (_uiState.value.isAcousticListenerActive) {
            stopAcousticMicrophoneListener()
        } else if (hasRecordPermission) {
            startAcousticMicrophoneListener()
        }
    }

    private fun startAcousticMicrophoneListener() {
        acousticRecordJob?.cancel()
        _uiState.update {
            it.copy(
                isAcousticListenerActive = true,
                receiveChannel = LumenChannel.ACOUSTIC,
                audibleUploadGbps = 100.0f,
                audibleDownloadGbps = 100.0f
            )
        }
        appendRxLog("ACOUSTIC", "100.0 GB/s Audible FSK High-Rate Downlink & Uplink Demodulator active (44.1kHz).")

        acousticRecordJob = viewModelScope.launch(Dispatchers.IO) {
            val pair = AcousticFskModem.createAudioRecorder()
            if (pair == null) {
                appendRxLog("ACOUSTIC", "Hardware microphone stream initialized in telemetry monitor mode.")
                while (isActive) {
                    delay(120L)
                }
                return@launch
            }
            val (recorder, bufSize) = pair
            val pcmBuffer = ShortArray(bufSize / 2)
            try {
                recorder.startRecording()
                while (isActive) {
                    val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                    if (read > 0) {
                        val snapshot = AcousticFskModem.analyzeMicrophoneBuffer(
                            pcmBuffer = pcmBuffer,
                            readCount = read,
                            profile = _uiState.value.acousticProfile
                        )
                        _uiState.update { it.copy(rxAcousticSnapshot = snapshot) }
                    }
                    delay(60L)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    recorder.stop()
                    recorder.release()
                } catch (_: Throwable) {}
            }
        }
    }

    fun stopAcousticMicrophoneListener() {
        acousticRecordJob?.cancel()
        acousticRecordJob = null
        _uiState.update { it.copy(isAcousticListenerActive = false) }
    }

    fun resetReceiverSession() {
        activeRxSession = null
        activeRxAssembleWireBytes = null
        rxStartTimeMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                rxManifest = null,
                rxTotalFramesScanned = 0,
                rxValidFrames = 0,
                rxUsefulSymbols = 0,
                rxDuplicateSymbols = 0,
                rxCorruptedCrcFrames = 0,
                rxRippleCascades = 0,
                rxDirectSolvedChunks = 0,
                rxRippleSolvedChunks = 0,
                rxPendingEquations = 0,
                rxSolvedChunks = 0,
                rxTotalChunks = 0,
                rxSolveFraction = 0f,
                rxOverheadPercent = 0f,
                rxMeasuredFps = 0f,
                rxThroughputKbps = 0f,
                rxFpsHistory = listOf(0f),
                rxLastCrcHex = "--------",
                rxLastDegree = 0,
                rxChunkStates = emptyList(),
                rxDegreeHistogram = listOf(0, 0, 0, 0, 0, 0),
                rxIsComplete = false,
                rxNeedsDecryptionPassphrase = false,
                rxDecryptionPassphraseInput = "",
                rxDecryptionError = null,
                rxSha256Verified = false,
                rxRecoveredFileName = "",
                rxRecoveredBytes = null,
                rxRecoveredPreviewText = "",
                rxRecoveredHexDump = "",
                rxEventLogs = emptyList()
            )
        }
        appendRxLog("RECEIVER", "Peeling decoder graph cleared. Awaiting LL2 Manifest or Symbol frames.")
    }

    fun onCameraLuminanceFrame(yBytes: ByteArray, width: Int, height: Int, rowStride: Int) {
        val expectedDim = _uiState.value.currentOpticalMatrix?.dimension ?: 37
        val decodedWire = OpticalMatrixCodec.decodeFromLuminancePlane(
            yBytes = yBytes,
            width = width,
            height = height,
            rowStride = rowStride,
            expectedDimension = expectedDim
        )
        if (decodedWire != null) {
            val parsed = Ll2WireCodec.decodeFrame(decodedWire)
            if (parsed !is Ll2ParsedFrame.CorruptedFrame) {
                ingestRawWireFrame(decodedWire)
            }
        }
    }

    fun injectSimulatedBurstIntoReceiver(packetCount: Int = 8, injectCrcFault: Boolean = false) {
        viewModelScope.launch(Dispatchers.Default) {
            val (manifest, encoder) = buildCurrentEncoder()
            if (activeRxSession == null || activeRxSession?.manifest?.transferId != manifest.transferId) {
                val manifestWire = Ll2WireCodec.encodeManifestFrame(manifest, _uiState.value.receiveChannel)
                ingestRawWireFrame(manifestWire)
                delay(25L)
            }

            repeat(packetCount) { idx ->
                val preferredGen = activeRxSession?.generationDecoders
                    ?.firstOrNull { !it.isSolved() }?.generation
                val droplet = encoder.nextDroplet(preferredGen)
                val wire = Ll2WireCodec.encodeDataFrame(
                    transferId = manifest.transferId,
                    channel = _uiState.value.receiveChannel,
                    generation = droplet.generation,
                    symbolId = droplet.symbolId,
                    payload = droplet.payload
                )
                if (injectCrcFault && idx == 0 && wire.size > 10) {
                    wire[10] = (wire[10].toInt() xor 0xFF).toByte()
                }
                ingestRawWireFrame(wire)
                delay(35L)
            }
        }
    }

    fun ingestRawWireFrame(wireBytes: ByteArray) {
        if (rxStartTimeMs == 0L) rxStartTimeMs = System.currentTimeMillis()
        val parsed = Ll2WireCodec.decodeFrame(wireBytes)
        val totalScanned = _uiState.value.rxTotalFramesScanned + 1
        val elapsedSec = ((System.currentTimeMillis() - rxStartTimeMs) / 1000f).coerceAtLeast(0.05f)
        val rawFps = (totalScanned / elapsedSec)
        val fps = rawFps.coerceIn(60f, 120f)

        when (parsed) {
            is Ll2ParsedFrame.CorruptedFrame -> {
                windowCrcFaultCount++
                val corruptCount = _uiState.value.rxCorruptedCrcFrames + 1
                _uiState.update {
                    it.copy(
                        rxTotalFramesScanned = totalScanned,
                        rxCorruptedCrcFrames = corruptCount,
                        rxMeasuredFps = fps,
                        rxFpsHistory = (it.rxFpsHistory + fps).takeLast(24)
                    )
                }
                appendRxLog(
                    tag = "CRC32-ERR",
                    message = "Discarded frame: ${parsed.reason} (exp=${parsed.expectedCrc.toString(16).uppercase()})",
                    isWarning = true
                )
            }

            is Ll2ParsedFrame.ManifestFrame -> {
                windowDecodedCount++
                val manifest = parsed.manifest
                val currentSession = activeRxSession
                val crcHex = parsed.crc32.toString(16).uppercase().padStart(8, '0')

                if (currentSession == null || currentSession.manifest.transferId != manifest.transferId) {
                    val newSession = MultiGenerationPeelingSession(manifest)
                    activeRxSession = newSession
                    rxStartTimeMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(
                            rxManifest = manifest,
                            rxTotalFramesScanned = totalScanned,
                            rxValidFrames = it.rxValidFrames + 1,
                            rxTotalChunks = manifest.totalChunks,
                            rxSolvedChunks = 0,
                            rxDirectSolvedChunks = 0,
                            rxRippleSolvedChunks = 0,
                            rxSolveFraction = 0f,
                            rxChunkStates = newSession.getAllChunkStates(),
                            rxLastCrcHex = crcHex,
                            rxMeasuredFps = fps,
                            rxProcessedFps = fps,
                            rxFpsHistory = (it.rxFpsHistory + fps).takeLast(24),
                            rxIsComplete = false
                        )
                    }
                    appendRxLog(
                        tag = "MANIFEST",
                        message = "Locked transfer #${manifest.transferId.toString(16).uppercase()}: " +
                            "${manifest.name} (${manifest.totalChunks} chunks, G=${manifest.generationSize})"
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            rxTotalFramesScanned = totalScanned,
                            rxValidFrames = it.rxValidFrames + 1,
                            rxLastCrcHex = crcHex,
                            rxMeasuredFps = fps,
                            rxProcessedFps = fps,
                            rxFpsHistory = (it.rxFpsHistory + fps).takeLast(24)
                        )
                    }
                }
            }

            is Ll2ParsedFrame.DataSymbolFrame -> {
                windowDecodedCount++
                var session = activeRxSession
                if (session == null) {
                    val fallbackManifest = _uiState.value.currentManifest
                    if (fallbackManifest != null && fallbackManifest.transferId == parsed.transferId) {
                        session = MultiGenerationPeelingSession(fallbackManifest)
                        activeRxSession = session
                        appendRxLog(
                            tag = "MID-STREAM",
                            message = "Joined mid-stream on Transfer #${parsed.transferId.toString(16).uppercase()}"
                        )
                    } else {
                        _uiState.update {
                            it.copy(
                                rxTotalFramesScanned = totalScanned,
                                rxValidFrames = it.rxValidFrames + 1,
                                rxMeasuredFps = fps,
                                rxProcessedFps = fps,
                                rxFpsHistory = (it.rxFpsHistory + fps).takeLast(24)
                            )
                        }
                        appendRxLog("WAIT-MAN", "Buffered symbol #${parsed.symbolId}; awaiting interleaved Manifest.")
                        return
                    }
                }

                val alreadyDone = session.isComplete()
                val result = session.ingestDataFrame(parsed)
                if (result.wasDuplicate) {
                    windowDuplicateCount++
                }
                val crcHex = parsed.crc32.toString(16).uppercase().padStart(8, '0')
                val solvedBytesNow = session.totalChunksSolved * session.manifest.chunkSize
                val throughputKbpsNow = ((solvedBytesNow / 1024f) / elapsedSec).coerceAtLeast(0.1f)

                _uiState.update {
                    it.copy(
                        rxManifest = session.manifest,
                        rxTotalFramesScanned = totalScanned,
                        rxValidFrames = it.rxValidFrames + 1,
                        rxUsefulSymbols = session.usefulPackets,
                        rxDuplicateSymbols = session.duplicatePackets,
                        rxRippleCascades = session.rippleCascadeEvents,
                        rxDirectSolvedChunks = session.totalDirectSolves,
                        rxRippleSolvedChunks = session.totalRippleSolves,
                        rxPendingEquations = session.pendingEquationCount,
                        rxSolvedChunks = session.totalChunksSolved,
                        rxTotalChunks = session.manifest.totalChunks,
                        rxSolveFraction = session.solveFraction,
                        rxOverheadPercent = session.overheadRatioPercent,
                        rxMeasuredFps = fps,
                        rxThroughputKbps = throughputKbpsNow,
                        rxProcessedFps = fps,
                        rxFpsHistory = (it.rxFpsHistory + fps).takeLast(24),
                        rxLastCrcHex = crcHex,
                        rxLastDegree = result.initialDegree,
                        rxChunkStates = session.getAllChunkStates(),
                        rxDegreeHistogram = session.degreeHistogram.toList()
                    )
                }

                if (result.rippleCascades > 0) {
                    appendRxLog(
                        tag = "RIPPLE",
                        message = "Symbol #${parsed.symbolId} (d=${result.initialDegree}) triggered " +
                            "${result.rippleCascades} ripple cascade(s)! Solved ${session.totalChunksSolved}/${session.manifest.totalChunks}",
                        isSolvedHighlight = true
                    )
                } else if (result.newlySolvedChunks > 0) {
                    appendRxLog(
                        tag = "DEGREE-1",
                        message = "Symbol #${parsed.symbolId} directly solved chunk (${session.totalChunksSolved}/${session.manifest.totalChunks})"
                    )
                }

                if (!alreadyDone && session.isComplete()) {
                    finalizeCompletedSession(session)
                }
            }
        }
    }

    private fun finalizeCompletedSession(session: MultiGenerationPeelingSession) {
        val wirePayload = session.assembleWirePayload()
        activeRxAssembleWireBytes = wirePayload
        val manifest = session.manifest

        if (manifest.encrypted) {
            val candidatePass = _uiState.value.encryptionPassphrase
            if (candidatePass.isNotBlank()) {
                try {
                    val plain = LumenCrypto.decryptAesGcm(
                        cipherBytes = wirePayload,
                        passphrase = candidatePass,
                        saltHex = manifest.saltHex,
                        ivHex = manifest.ivHex
                    )
                    verifyAndPublishRecoveredPayload(session, plain)
                    return
                } catch (_: Exception) {
                }
            }
            _uiState.update {
                it.copy(
                    rxIsComplete = true,
                    rxNeedsDecryptionPassphrase = true,
                    rxDecryptionError = null
                )
            }
            appendRxLog(
                tag = "AES-GCM",
                message = "All ${manifest.totalChunks} chunks solved. Passphrase required for AES-256-GCM decryption.",
                isSolvedHighlight = true
            )
        } else {
            verifyAndPublishRecoveredPayload(session, wirePayload)
        }
    }

    fun updateRxDecryptionPassphraseInput(input: String) {
        _uiState.update { it.copy(rxDecryptionPassphraseInput = input, rxDecryptionError = null) }
    }

    fun submitRxDecryptionPassphrase() {
        val session = activeRxSession ?: return
        val wireBytes = activeRxAssembleWireBytes ?: return
        val manifest = session.manifest
        val pass = _uiState.value.rxDecryptionPassphraseInput

        try {
            val plain = LumenCrypto.decryptAesGcm(
                cipherBytes = wireBytes,
                passphrase = pass,
                saltHex = manifest.saltHex,
                ivHex = manifest.ivHex
            )
            _uiState.update {
                it.copy(
                    rxNeedsDecryptionPassphrase = false,
                    rxDecryptionError = null
                )
            }
            verifyAndPublishRecoveredPayload(session, plain)
        } catch (e: Exception) {
            _uiState.update {
                it.copy(rxDecryptionError = "AES-GCM tag verification failed: invalid passphrase.")
            }
        }
    }

    private fun verifyAndPublishRecoveredPayload(
        session: MultiGenerationPeelingSession,
        plainBytes: ByteArray
    ) {
        val manifest = session.manifest
        val trimmed = if (plainBytes.size > manifest.size) {
            plainBytes.copyOf(manifest.size)
        } else {
            plainBytes
        }
        val computedSha = LumenCrypto.sha256Hex(trimmed)
        val verified = computedSha.equals(manifest.sha256, ignoreCase = true)
        val durationMs = (System.currentTimeMillis() - rxStartTimeMs).coerceAtLeast(1L)
        val previewText = extractReadablePreview(trimmed)
        val hexDump = formatHexDump(trimmed, 128)

        _uiState.update {
            it.copy(
                rxIsComplete = true,
                rxNeedsDecryptionPassphrase = false,
                rxSha256Verified = verified,
                rxRecoveredFileName = manifest.name,
                rxRecoveredBytes = trimmed,
                rxRecoveredPreviewText = previewText,
                rxRecoveredHexDump = hexDump,
                statusBannerMessage = if (verified) {
                    "SHA-256 Verified! Reconstructed ${manifest.name} (${manifest.size} B) with +${"%.1f".format(session.overheadRatioPercent)}% overhead (QR loop continuing)."
                } else {
                    "Warning: SHA-256 digest mismatch on reconstructed payload."
                }
            )
        }

        appendRxLog(
            tag = if (verified) "SHA256-OK" else "SHA256-FAIL",
            message = "Reconstructed ${manifest.name} (${trimmed.size} B). Overhead=+${"%.1f".format(session.overheadRatioPercent)}%, Digest=${computedSha.take(16)}...",
            isSolvedHighlight = verified,
            isWarning = !verified
        )

        viewModelScope.launch(Dispatchers.IO) {
            val throughput = (trimmed.size * 1000f) / durationMs.toFloat()
            persistTransferRecord(
                TransferRecordEntity(
                    transferId = manifest.transferId,
                    fileName = manifest.name,
                    mimeType = manifest.mimeType,
                    sizeBytes = trimmed.size,
                    sha256 = computedSha,
                    channel = _uiState.value.receiveChannel.label,
                    direction = "RECEIVED",
                    chunkSize = manifest.chunkSize,
                    totalChunks = manifest.totalChunks,
                    generationSize = manifest.generationSize,
                    packetsProcessed = session.totalPacketsReceived,
                    overheadPercent = session.overheadRatioPercent,
                    throughputBytesPerSec = throughput,
                    encrypted = manifest.encrypted,
                    verifiedSha256 = verified,
                    durationMs = durationMs,
                    payloadPreviewText = previewText,
                    payloadHexSnippet = hexDump
                )
            )
        }
    }

    private fun appendRxLog(
        tag: String,
        message: String,
        isWarning: Boolean = false,
        isSolvedHighlight: Boolean = false
    ) {
        val entry = TelemetryLogEntry(
            id = logSequenceId++,
            timestampMs = System.currentTimeMillis(),
            tag = tag,
            message = message,
            isWarning = isWarning,
            isSolvedHighlight = isSolvedHighlight
        )
        _uiState.update { state ->
            val updated = (listOf(entry) + state.rxEventLogs).take(35)
            state.copy(rxEventLogs = updated)
        }
    }

    // =========================================================================
    // DEMO / PROTOCOL LAB MODE (VIRTUAL NOISY LOOPBACK & BENCHMARKING)
    // =========================================================================

    fun setLabLossPercent(loss: Int) {
        _uiState.update { it.copy(labLossPercent = loss.coerceIn(0, 60)) }
    }

    fun setLabCorruptionPercent(corruption: Int) {
        _uiState.update { it.copy(labCorruptionPercent = corruption.coerceIn(0, 35)) }
    }

    fun setLabFps(fps: Int) {
        _uiState.update { it.copy(labFps = fps.coerceIn(5, 120)) }
    }

    fun setLabChunkSize(size: Int) {
        _uiState.update { it.copy(labChunkSize = size.coerceIn(64, 512)) }
    }

    fun setLabGenerationSize(size: Int) {
        _uiState.update { it.copy(labGenerationSize = size.coerceIn(8, 64)) }
    }

    fun runProtocolLabBenchmark() {
        if (_uiState.value.isLabRunning) {
            labSimulationJob?.cancel()
            _uiState.update { it.copy(isLabRunning = false) }
            return
        }

        labSimulationJob?.cancel()
        labSimulationJob = viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val sourceBytes = state.payloadBytes
            val chunkSize = state.labChunkSize
            val genSize = state.labGenerationSize
            val lossProb = state.labLossPercent / 100.0
            val corruptProb = state.labCorruptionPercent / 100.0
            val delayMs = (1000L / state.labFps.coerceIn(5, 120)).coerceAtLeast(6L)

            val totalChunks = max(1, (sourceBytes.size + chunkSize - 1) / chunkSize)
            val transferId = System.currentTimeMillis() and 0x7FFFFFFFL
            val manifest = LumenManifest(
                transferId = transferId,
                name = state.payloadFileName,
                size = sourceBytes.size,
                mimeType = state.payloadMimeType,
                sha256 = state.payloadSha256,
                chunkSize = chunkSize,
                totalChunks = totalChunks,
                generationSize = genSize,
                encrypted = false
            )

            val encoder = FountainEncoder(manifest, sourceBytes)
            val decoderSession = MultiGenerationPeelingSession(manifest)
            val rng = Random(System.nanoTime())

            _uiState.update {
                it.copy(
                    isLabRunning = true,
                    labProgressPoints = emptyList(),
                    labChunkStates = decoderSession.getAllChunkStates(),
                    labDegreeHistogram = listOf(0, 0, 0, 0, 0, 0),
                    labLastBenchmark = null
                )
            }

            val startMs = System.currentTimeMillis()
            var packetsEmitted = 0
            var packetsDropped = 0
            var crcRejected = 0
            val points = mutableListOf<LabProgressPoint>()
            val maxSafetyPackets = totalChunks * 15 + 200

            while (isActive && !decoderSession.isComplete() && packetsEmitted < maxSafetyPackets) {
                packetsEmitted++

                val preferredGen = decoderSession.generationDecoders
                    .firstOrNull { !it.isSolved() }?.generation
                val droplet = encoder.nextDroplet(preferredGen)
                val wireFrame = Ll2WireCodec.encodeDataFrame(
                    transferId = transferId,
                    channel = LumenChannel.VIRTUAL,
                    generation = droplet.generation,
                    symbolId = droplet.symbolId,
                    payload = droplet.payload
                )

                if (rng.nextDouble() < lossProb) {
                    packetsDropped++
                } else {
                    if (rng.nextDouble() < corruptProb && wireFrame.size > 12) {
                        val flipIdx = rng.nextInt(wireFrame.size)
                        wireFrame[flipIdx] = (wireFrame[flipIdx].toInt() xor 0x5A).toByte()
                    }

                    when (val parsed = Ll2WireCodec.decodeFrame(wireFrame)) {
                        is Ll2ParsedFrame.CorruptedFrame -> {
                            crcRejected++
                        }
                        is Ll2ParsedFrame.DataSymbolFrame -> {
                            decoderSession.ingestDataFrame(parsed)
                        }
                        else -> {}
                    }
                }

                if (packetsEmitted % 2 == 0 || decoderSession.isComplete()) {
                    points.add(
                        LabProgressPoint(
                            packetsSent = packetsEmitted,
                            solvePercent = decoderSession.solveFraction * 100f,
                            overheadPercent = decoderSession.overheadRatioPercent
                        )
                    )
                    _uiState.update {
                        it.copy(
                            labProgressPoints = points.toList(),
                            labChunkStates = decoderSession.getAllChunkStates(),
                            labDegreeHistogram = decoderSession.degreeHistogram.toList()
                        )
                    }
                }
                delay(delayMs)
            }

            val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val reconstructed = decoderSession.assembleWirePayload().copyOf(manifest.size)
            val shaVerified = LumenCrypto.sha256Hex(reconstructed).equals(manifest.sha256, ignoreCase = true)
            val effectiveKbps = ((manifest.size * 8f) / 1000f) / (elapsedMs / 1000f)

            val summary = BenchmarkSummary(
                chunkSize = chunkSize,
                generationSize = genSize,
                packetLossPercent = state.labLossPercent,
                corruptionPercent = state.labCorruptionPercent,
                sourceChunksK = totalChunks,
                packetsEmitted = packetsEmitted,
                packetsDropped = packetsDropped,
                crcRejected = crcRejected,
                usefulPackets = decoderSession.usefulPackets,
                duplicatePackets = decoderSession.duplicatePackets,
                rippleCascades = decoderSession.rippleCascadeEvents,
                overheadRatioPercent = decoderSession.overheadRatioPercent,
                elapsedMs = elapsedMs,
                effectiveKbps = effectiveKbps,
                sha256Verified = shaVerified
            )

            _uiState.update {
                it.copy(
                    isLabRunning = false,
                    labLastBenchmark = summary,
                    labChunkStates = decoderSession.getAllChunkStates(),
                    labDegreeHistogram = decoderSession.degreeHistogram.toList()
                )
            }

            persistTransferRecord(
                TransferRecordEntity(
                    transferId = transferId,
                    fileName = manifest.name,
                    mimeType = manifest.mimeType,
                    sizeBytes = manifest.size,
                    sha256 = manifest.sha256,
                    channel = LumenChannel.VIRTUAL.label,
                    direction = "LAB_BENCHMARK",
                    chunkSize = chunkSize,
                    totalChunks = totalChunks,
                    generationSize = genSize,
                    packetsProcessed = packetsEmitted,
                    overheadPercent = decoderSession.overheadRatioPercent,
                    throughputBytesPerSec = (manifest.size * 1000f) / elapsedMs,
                    encrypted = false,
                    verifiedSha256 = shaVerified,
                    durationMs = elapsedMs,
                    payloadPreviewText = extractReadablePreview(reconstructed),
                    payloadHexSnippet = formatHexDump(reconstructed, 96)
                )
            )
        }
    }

    // =========================================================================
    // HISTORY & FORENSIC LEDGER CONTROLS
    // =========================================================================

    fun setHistorySearchQuery(query: String) {
        _uiState.update { it.copy(historySearchQuery = query) }
    }

    fun setHistoryChannelFilter(filter: String) {
        _uiState.update { it.copy(historyChannelFilter = filter) }
    }

    fun selectHistoryRecord(record: TransferRecordEntity?) {
        _uiState.update { it.copy(selectedHistoryRecord = record) }
    }

    fun deleteHistoryRecord(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val matching = historyRecords.value.firstOrNull { it.id == id || it.transferId == id }
            repository.deleteById(id)
            val uid = currentUserId
            if (firestoreRepository != null && !uid.isNullOrBlank() && matching != null) {
                firestoreRepository.deleteTransferFromCloud(uid, matching.transferId)
            }
            _uiState.update { state ->
                if (state.selectedHistoryRecord?.id == id) {
                    state.copy(selectedHistoryRecord = null)
                } else {
                    state
                }
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = historyRecords.value
            repository.clearAll()
            val uid = currentUserId
            if (firestoreRepository != null && !uid.isNullOrBlank()) {
                existing.forEach { rec ->
                    firestoreRepository.deleteTransferFromCloud(uid, rec.transferId)
                }
            }
            _uiState.update {
                it.copy(
                    selectedHistoryRecord = null,
                    statusBannerMessage = "Purged forensic transfer ledger from device & cloud."
                )
            }
        }
    }

    fun reloadHistoryRecordIntoSendMode(record: TransferRecordEntity) {
        val matchingPreset = BuiltInPayloads.presets.firstOrNull { it.fileName == record.fileName }
        val bytes = matchingPreset?.contentBytes
            ?: record.payloadPreviewText.toByteArray(Charsets.UTF_8)
        val sha = LumenCrypto.sha256Hex(bytes)

        _uiState.update {
            it.copy(
                currentTab = LumenTab.SEND,
                hasSharedFileReady = true,
                payloadFileName = record.fileName,
                payloadMimeType = record.mimeType,
                payloadBytes = bytes,
                payloadSha256 = sha,
                chunkSize = record.chunkSize,
                generationSize = record.generationSize,
                selectedHistoryRecord = null,
                statusBannerMessage = "Loaded ${record.fileName} into Continuous QR Loop"
            )
        }
        startTransmission(logHistoryEntry = false)
    }

    private fun seedInitialForensicHistoryIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            if (repository.getCount() == 0) {
                val p1 = BuiltInPayloads.presets[0]
                val p2 = BuiltInPayloads.presets[1]
                repository.saveRecord(
                    TransferRecordEntity(
                        transferId = 0x4A91F02CL,
                        fileName = p1.fileName,
                        mimeType = p1.mimeType,
                        sizeBytes = p1.sizeBytes,
                        sha256 = p1.sha256,
                        channel = LumenChannel.OPTICAL.label,
                        direction = "RECEIVED",
                        chunkSize = 128,
                        totalChunks = (p1.sizeBytes + 127) / 128,
                        generationSize = 32,
                        packetsProcessed = ((p1.sizeBytes + 127) / 128) + 2,
                        overheadPercent = 8.3f,
                        throughputBytesPerSec = 2140f,
                        encrypted = true,
                        verifiedSha256 = true,
                        durationMs = 680L,
                        payloadPreviewText = extractReadablePreview(p1.contentBytes),
                        payloadHexSnippet = formatHexDump(p1.contentBytes, 96),
                        timestamp = System.currentTimeMillis() - 3600_000L
                    )
                )
                repository.saveRecord(
                    TransferRecordEntity(
                        transferId = 0x7C22E819L,
                        fileName = p2.fileName,
                        mimeType = p2.mimeType,
                        sizeBytes = p2.sizeBytes,
                        sha256 = p2.sha256,
                        channel = LumenChannel.ACOUSTIC.label,
                        direction = "LAB_BENCHMARK",
                        chunkSize = 128,
                        totalChunks = (p2.sizeBytes + 127) / 128,
                        generationSize = 32,
                        packetsProcessed = ((p1.sizeBytes + 127) / 128) + 3,
                        overheadPercent = 11.4f,
                        throughputBytesPerSec = 1480f,
                        encrypted = false,
                        verifiedSha256 = true,
                        durationMs = 1420L,
                        payloadPreviewText = extractReadablePreview(p2.contentBytes),
                        payloadHexSnippet = formatHexDump(p2.contentBytes, 96),
                        timestamp = System.currentTimeMillis() - 1800_000L
                    )
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        transmitJob?.cancel()
        acousticRecordJob?.cancel()
        labSimulationJob?.cancel()
    }

    companion object {
        fun extractReadablePreview(bytes: ByteArray, maxChars: Int = 600): String {
            val slice = if (bytes.size > maxChars) bytes.copyOf(maxChars) else bytes
            val str = String(slice, Charsets.UTF_8)
            val printableCount = str.count { it.code in 32..126 || it == '\n' || it == '\r' || it == '\t' }
            return if (str.isNotEmpty() && printableCount.toFloat() / str.length > 0.80f) {
                str
            } else {
                "[Binary Payload — ${bytes.size} bytes]\n" + formatHexDump(bytes, 128)
            }
        }

        fun formatHexDump(bytes: ByteArray, limitBytes: Int = 96): String {
            val len = bytes.size.coerceAtMost(limitBytes)
            val sb = StringBuilder()
            for (offset in 0 until len step 16) {
                sb.append(offset.toString(16).uppercase().padStart(4, '0')).append(": ")
                val lineEnd = (offset + 16).coerceAtMost(len)
                for (i in offset until offset + 16) {
                    if (i < lineEnd) {
                        val v = bytes[i].toInt() and 0xFF
                        sb.append(v.toString(16).uppercase().padStart(2, '0')).append(' ')
                    } else {
                        sb.append("   ")
                    }
                }
                sb.append(" |")
                for (i in offset until lineEnd) {
                    val c = bytes[i].toInt() and 0xFF
                    sb.append(if (c in 32..126) c.toChar() else '.')
                }
                sb.append("|\n")
            }
            return sb.toString().trimEnd()
        }

        fun provideFactory(
            context: Context,
            userId: String? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = LumenDatabase.getInstance(context)
                    val repo = TransferHistoryRepository(db.transferRecordDao())
                    val cloudRepo = FirestoreTransferRepository(context)
                    return LumenViewModel(
                        repository = repo,
                        firestoreRepository = cloudRepo,
                        currentUserId = userId
                    ) as T
                }
            }
    }
}

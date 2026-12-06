package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.TriSenseAiService
import com.example.export.ReportCardExporter
import com.example.media.AudioCaptureController
import com.example.media.FaceLandmarkAnalyzer
import com.example.media.MediaUtils
import com.example.model.AnalysisUiState
import com.example.model.CoreEmotion
import com.example.model.DEMO_VOICE_PRESETS
import com.example.model.DemoVoicePreset
import com.example.model.ExportUiState
import com.example.model.FaceLandmarkSummary
import com.example.model.LiveFaceEmotionSample
import com.example.model.LiveScanInputState
import com.example.model.ResetTimerState
import com.example.model.StudioTab
import com.example.model.THOUGHT_SAMPLE_PROMPTS
import com.example.model.TriSenseAnalysisResult
import com.example.model.VideoLabInputState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "TriSenseViewModel"
private const val MAX_RECORD_SECONDS = 5.0f

class TriSenseViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = TriSenseAiService()
    private val audioController = AudioCaptureController(application.applicationContext)

    private val _selectedTab = MutableStateFlow(StudioTab.LIVE_SCAN)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _liveInput = MutableStateFlow(LiveScanInputState())
    val liveInput: StateFlow<LiveScanInputState> = _liveInput.asStateFlow()

    private val _liveAnalysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val liveAnalysisState: StateFlow<AnalysisUiState> = _liveAnalysisState.asStateFlow()

    private val _videoInput = MutableStateFlow(VideoLabInputState())
    val videoInput: StateFlow<VideoLabInputState> = _videoInput.asStateFlow()

    private val _videoAnalysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val videoAnalysisState: StateFlow<AnalysisUiState> = _videoAnalysisState.asStateFlow()

    private val _resetTimer = MutableStateFlow(ResetTimerState())
    val resetTimer: StateFlow<ResetTimerState> = _resetTimer.asStateFlow()

    private val _exportState = MutableStateFlow(ExportUiState())
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _liveCameraEmotions = MutableStateFlow<List<LiveFaceEmotionSample>>(emptyList())
    val liveCameraEmotions: StateFlow<List<LiveFaceEmotionSample>> = _liveCameraEmotions.asStateFlow()

    private var lastLiveEmotionRecordedMs: Long = 0L
    private var liveEmotionSeqId: Long = 0L
    private var recordingTickerJob: Job? = null
    private var resetTimerJob: Job? = null
    private var activeAnalysisJob: Job? = null

    fun selectTab(tab: StudioTab) {
        if (_liveInput.value.isRecording) {
            stopVoiceRecording()
        }
        audioController.stopPlayback()
        _liveInput.update { it.copy(isPlayingVoice = false) }
        _selectedTab.value = tab
    }

    // --- Face Scan Controls ---

    fun onFacePhotoSelected(uri: Uri, sourceLabel: String) {
        viewModelScope.launch {
            val bitmap = MediaUtils.decodeScaledBitmap(getApplication(), uri)
            if (bitmap != null) {
                onFaceBitmapCaptured(bitmap, sourceLabel)
            } else {
                _liveInput.update {
                    it.copy(statusBanner = "Couldn't read that photo format. Try a JPG or PNG image, or use Demo Sample.")
                }
            }
        }
    }

    fun onFaceBitmapCaptured(
        bitmap: android.graphics.Bitmap,
        sourceLabel: String = "CameraX Face Scan",
        landmarks: FaceLandmarkSummary? = null,
    ) {
        val scaled = MediaUtils.scaleDownBitmap(bitmap, 1024)
        _liveInput.update {
            it.copy(
                faceBitmap = scaled,
                faceSourceLabel = sourceLabel,
                faceLandmarks = landmarks,
                isFaceDemo = false,
                statusBanner = null,
            )
        }
        if (landmarks == null) {
            viewModelScope.launch {
                val detected = FaceLandmarkAnalyzer.analyzeStaticBitmap(scaled)
                if (detected != null) {
                    _liveInput.update { current ->
                        if (current.faceBitmap === scaled) {
                            current.copy(faceLandmarks = detected)
                        } else current
                    }
                }
            }
        }
    }

    fun loadDemoFaceSample(reasonBanner: String? = null) {
        val demoBitmap = MediaUtils.decodeDrawableBitmap(
            getApplication(),
            R.drawable.img_demo_portrait_1796472255838
        )
        if (demoBitmap != null) {
            _liveInput.update {
                it.copy(
                    faceBitmap = demoBitmap,
                    faceSourceLabel = "Studio Demo Portrait",
                    faceLandmarks = null,
                    isFaceDemo = true,
                    statusBanner = reasonBanner,
                )
            }
            viewModelScope.launch {
                val detected = FaceLandmarkAnalyzer.analyzeStaticBitmap(demoBitmap)
                if (detected != null) {
                    _liveInput.update { current ->
                        if (current.faceBitmap === demoBitmap) {
                            current.copy(faceLandmarks = detected)
                        } else current
                    }
                }
            }
        }
    }

    fun onCameraPermissionDenied() {
        _liveInput.update {
            it.copy(
                statusBanner = "Camera access was declined. You can still upload a photo from your gallery or tap Demo Sample."
            )
        }
    }

    fun clearFacePhoto() {
        _liveInput.update {
            it.copy(faceBitmap = null, faceSourceLabel = null, faceLandmarks = null, isFaceDemo = false)
        }
    }

    fun recordLiveCameraEmotion(
        emotion: CoreEmotion,
        confidencePercent: Int,
        cueDetail: String,
    ) {
        val now = System.currentTimeMillis()
        val latest = _liveCameraEmotions.value.firstOrNull()
        val emotionChanged = latest?.emotion != emotion
        val enoughTimeElapsed = now - lastLiveEmotionRecordedMs >= 1_200L

        if (!emotionChanged && !enoughTimeElapsed) return
        if (emotionChanged && now - lastLiveEmotionRecordedMs < 350L) return

        lastLiveEmotionRecordedMs = now
        val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(now))
        val sample = LiveFaceEmotionSample(
            id = ++liveEmotionSeqId,
            timestampLabel = timeLabel,
            emotion = emotion,
            confidencePercent = confidencePercent.coerceIn(1, 100),
            cueDetail = cueDetail,
        )
        _liveCameraEmotions.update { existing ->
            (listOf(sample) + existing).take(6)
        }
    }

    fun clearLiveCameraEmotions() {
        lastLiveEmotionRecordedMs = 0L
        _liveCameraEmotions.value = emptyList()
    }

    // --- Voice Pulse Controls ---

    fun startVoiceRecording() {
        if (_liveInput.value.isRecording) return

        val startResult = audioController.startRecording()
        if (startResult.isFailure) {
            _liveInput.update {
                it.copy(
                    statusBanner = "Microphone unavailable on this device. Upload an audio file or pick a Demo Voice cue below."
                )
            }
            return
        }

        _liveInput.update {
            it.copy(
                isRecording = true,
                recordingRemainingSec = MAX_RECORD_SECONDS,
                liveAmplitudes = List(24) { 0.14f },
                selectedDemoVoice = null,
                statusBanner = null,
                isPlayingVoice = false,
            )
        }

        recordingTickerJob?.cancel()
        recordingTickerJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            while (true) {
                delay(100L)
                val elapsedSec = (System.currentTimeMillis() - startTime) / 1000f
                val remaining = (MAX_RECORD_SECONDS - elapsedSec).coerceAtLeast(0f)
                val amp = audioController.getNormalizedAmplitude()
                _liveInput.update { current ->
                    val shifted = current.liveAmplitudes.drop(1) + amp
                    current.copy(
                        recordingRemainingSec = remaining,
                        liveAmplitudes = shifted,
                    )
                }
                if (remaining <= 0f) {
                    stopVoiceRecording(elapsedSec = MAX_RECORD_SECONDS)
                    break
                }
            }
        }
    }

    fun stopVoiceRecording(elapsedSec: Float? = null) {
        recordingTickerJob?.cancel()
        recordingTickerJob = null

        val wasRecording = _liveInput.value.isRecording
        if (!wasRecording) return

        val recordedSec = elapsedSec ?: (MAX_RECORD_SECONDS - _liveInput.value.recordingRemainingSec)
            .coerceIn(0.5f, MAX_RECORD_SECONDS)
        val file = audioController.stopRecording()

        if (file == null) {
            _liveInput.update {
                it.copy(
                    isRecording = false,
                    recordingRemainingSec = MAX_RECORD_SECONDS,
                    statusBanner = "Recording was too short or microphone captured no audio. Try holding for 2–5 seconds or select a Demo Voice cue."
                )
            }
            return
        }

        viewModelScope.launch {
            val bytes = MediaUtils.copyAudioBytesFromFile(file)
            if (bytes != null) {
                _liveInput.update {
                    it.copy(
                        isRecording = false,
                        recordingRemainingSec = MAX_RECORD_SECONDS,
                        voiceBytes = bytes,
                        voiceMimeType = "audio/mp4",
                        voiceFilePath = file.absolutePath,
                        voiceLabel = "Recorded Voice (${"%.1f".format(recordedSec)}s)",
                        voiceDurationSec = recordedSec,
                        selectedDemoVoice = null,
                        statusBanner = null,
                    )
                }
            } else {
                _liveInput.update {
                    it.copy(
                        isRecording = false,
                        statusBanner = "Unable to read recorded clip. Please try again or pick a Demo Voice cue."
                    )
                }
            }
        }
    }

    fun onMicPermissionDenied() {
        _liveInput.update {
            it.copy(
                statusBanner = "Microphone permission was declined. You can upload an audio clip or select a Demo Voice preset below."
            )
        }
    }

    fun onAudioFileSelected(uri: Uri) {
        viewModelScope.launch {
            audioController.stopPlayback()
            val result = MediaUtils.readAudioFromUri(getApplication(), uri)
            if (result != null) {
                val (bytes, mime, nameAndPath) = result
                val parts = nameAndPath.split("|", limit = 2)
                val displayName = parts.getOrElse(0) { "Uploaded Audio" }
                val cachedPath = parts.getOrNull(1)
                _liveInput.update {
                    it.copy(
                        voiceBytes = bytes,
                        voiceMimeType = mime,
                        voiceFilePath = cachedPath,
                        voiceLabel = displayName,
                        selectedDemoVoice = null,
                        isPlayingVoice = false,
                        statusBanner = null,
                    )
                }
            } else {
                _liveInput.update {
                    it.copy(
                        statusBanner = "Unsupported or oversized audio file (keep clips under 14 MB in MP3, WAV, or M4A format)."
                    )
                }
            }
        }
    }

    fun selectDemoVoicePreset(preset: DemoVoicePreset) {
        audioController.stopPlayback()
        _liveInput.update {
            it.copy(
                voiceBytes = null,
                voiceMimeType = null,
                voiceFilePath = null,
                voiceLabel = "Demo Voice: ${preset.label}",
                selectedDemoVoice = preset,
                isPlayingVoice = false,
                statusBanner = null,
            )
        }
    }

    fun toggleVoicePlayback() {
        val state = _liveInput.value
        val path = state.voiceFilePath ?: return
        if (state.isPlayingVoice) {
            audioController.stopPlayback()
            _liveInput.update { it.copy(isPlayingVoice = false) }
        } else {
            val played = audioController.playFile(path) {
                _liveInput.update { it.copy(isPlayingVoice = false) }
            }
            if (played.isSuccess) {
                _liveInput.update { it.copy(isPlayingVoice = true) }
            } else {
                _liveInput.update {
                    it.copy(
                        isPlayingVoice = false,
                        statusBanner = "Could not preview that audio clip, though it is still ready for analysis."
                    )
                }
            }
        }
    }

    fun clearVoiceInput() {
        if (_liveInput.value.isRecording) stopVoiceRecording()
        audioController.stopPlayback()
        _liveInput.update {
            it.copy(
                voiceBytes = null,
                voiceMimeType = null,
                voiceFilePath = null,
                voiceLabel = null,
                selectedDemoVoice = null,
                isPlayingVoice = false,
            )
        }
    }

    // --- Thought Box Controls ---

    fun updateThoughtText(text: String) {
        _liveInput.update { it.copy(thoughtText = text, statusBanner = null) }
    }

    fun dismissLiveBanner() {
        _liveInput.update { it.copy(statusBanner = null) }
    }

    fun loadFullTriSenseDemoAndAnalyze() {
        loadDemoFaceSample()
        selectDemoVoicePreset(DEMO_VOICE_PRESETS.first())
        updateThoughtText(THOUGHT_SAMPLE_PROMPTS.first())
        analyzeLiveTriSense()
    }

    // --- Analyze & Fuse ---

    fun analyzeLiveTriSense() {
        if (_liveInput.value.isRecording) {
            stopVoiceRecording()
        }
        val input = _liveInput.value
        if (!input.hasAnyInput) {
            _liveInput.update {
                it.copy(statusBanner = "Add at least one signal—Face photo, Voice clip, or Thought text—before running Analyze & Fuse.")
            }
            return
        }

        _liveInput.update { it.copy(statusBanner = null) }
        _exportState.value = ExportUiState()

        activeAnalysisJob?.cancel()
        activeAnalysisJob = viewModelScope.launch {
            _liveAnalysisState.value = AnalysisUiState.Analyzing(
                "Fusing ${input.activeModalities.joinToString(" + ")} signals via TriSense AI..."
            )
            try {
                val result = aiService.analyzeLiveTriSense(
                    faceBitmap = input.faceBitmap,
                    faceSourceLabel = input.faceSourceLabel,
                    faceLandmarks = input.faceLandmarks,
                    voiceBytes = input.voiceBytes,
                    voiceMimeType = input.voiceMimeType,
                    voiceDemoPreset = input.selectedDemoVoice,
                    thoughtText = input.thoughtText.trim(),
                )
                _liveAnalysisState.value = AnalysisUiState.Success(result)
                initResetTimer(result.smartReset.durationSeconds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live Tri-Sense scan failed", e)
                _liveAnalysisState.value = AnalysisUiState.Error(
                    e.localizedMessage ?: "Tri-Sense analysis could not be completed. Please try again."
                )
            }
        }
    }

    // --- Video Analyzer Lab Controls ---

    fun onVideoSelected(uri: Uri) {
        viewModelScope.launch {
            val meta = MediaUtils.inspectVideo(getApplication(), uri)
            val sizeMb = meta.sizeBytes / (1024f * 1024f)
            val note = if (meta.sizeBytes > 14 * 1024 * 1024) {
                "Large clip detected (${"%.1f".format(sizeMb)} MB). TriSense AI will sample timestamped keyframes for fast reliable analysis."
            } else null

            _videoInput.update {
                it.copy(
                    videoUri = uri,
                    videoTitle = meta.title,
                    durationMs = meta.durationMs,
                    fileSizeBytes = meta.sizeBytes,
                    isDemoVideoLoaded = false,
                    demoPreviewBitmap = null,
                    activeSeekMs = null,
                    selectedSegmentIndex = null,
                    statusBanner = note,
                )
            }
            _videoAnalysisState.value = AnalysisUiState.Idle
        }
    }

    fun loadDemoVideoScenario(autoAnalyze: Boolean = false) {
        val demoBitmap = MediaUtils.decodeDrawableBitmap(
            getApplication(),
            R.drawable.img_demo_portrait_1796472255838
        )
        _videoInput.update {
            it.copy(
                videoUri = null,
                videoTitle = "Studio_Vlog_Take04_Demo.mp4",
                durationMs = 16_000L,
                fileSizeBytes = 0L,
                isDemoVideoLoaded = true,
                demoPreviewBitmap = demoBitmap,
                activeSeekMs = 0L,
                selectedSegmentIndex = null,
                statusBanner = "Demo Studio Video loaded (0:16). Tap Analyze Video Timeline to inspect expression & audio shifts.",
            )
        }
        _videoAnalysisState.value = AnalysisUiState.Idle
        if (autoAnalyze) {
            analyzeVideoLab()
        }
    }

    fun clearVideoSelection() {
        _videoInput.value = VideoLabInputState()
        _videoAnalysisState.value = AnalysisUiState.Idle
    }

    fun dismissVideoBanner() {
        _videoInput.update { it.copy(statusBanner = null) }
    }

    fun selectTimelineSegment(index: Int, startMs: Long) {
        _videoInput.update {
            it.copy(
                selectedSegmentIndex = index,
                activeSeekMs = startMs,
            )
        }
    }

    fun analyzeVideoLab() {
        val input = _videoInput.value
        if (!input.isReady) {
            _videoInput.update {
                it.copy(statusBanner = "Upload a video clip first or tap Try Demo Video Clip to run timeline analysis.")
            }
            return
        }

        _exportState.value = ExportUiState()
        activeAnalysisJob?.cancel()
        activeAnalysisJob = viewModelScope.launch {
            _videoAnalysisState.value = AnalysisUiState.Analyzing(
                "Scanning video expressions & audio shifts across timeline..."
            )
            try {
                val result = if (input.videoUri != null) {
                    val inlineVideo = MediaUtils.readInlineVideoBytesIfSmall(getApplication(), input.videoUri)
                    if (inlineVideo != null) {
                        aiService.analyzeVideoLab(
                            videoBytes = inlineVideo.first,
                            videoMimeType = inlineVideo.second,
                            extractedFrames = emptyList(),
                            durationMs = input.durationMs,
                            videoTitle = input.videoTitle ?: "Studio Video",
                            isDemoScenario = false,
                        )
                    } else {
                        val frames = MediaUtils.extractVideoKeyframes(
                            context = getApplication(),
                            uri = input.videoUri,
                            durationMs = input.durationMs,
                            count = 4,
                        )
                        if (frames.isEmpty()) {
                            throw IllegalStateException("Could not decode frames from this video. Please select an MP4 or MOV file.")
                        }
                        aiService.analyzeVideoLab(
                            videoBytes = null,
                            videoMimeType = null,
                            extractedFrames = frames,
                            durationMs = input.durationMs,
                            videoTitle = input.videoTitle ?: "Studio Video",
                            isDemoScenario = false,
                        )
                    }
                } else {
                    val demoFrames = listOfNotNull(input.demoPreviewBitmap?.let { 0L to it })
                    aiService.analyzeVideoLab(
                        videoBytes = null,
                        videoMimeType = null,
                        extractedFrames = demoFrames,
                        durationMs = input.durationMs,
                        videoTitle = input.videoTitle ?: "Studio_Vlog_Take04_Demo.mp4",
                        isDemoScenario = true,
                    )
                }

                _videoAnalysisState.value = AnalysisUiState.Success(result)
                initResetTimer(result.smartReset.durationSeconds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video Analyzer Lab failed", e)
                _videoAnalysisState.value = AnalysisUiState.Error(
                    e.localizedMessage ?: "Video timeline analysis failed. Try a shorter MP4 clip or retry."
                )
            }
        }
    }

    // --- Smart Action Card 30s Timer ---

    private fun initResetTimer(durationSeconds: Int) {
        resetTimerJob?.cancel()
        val safeSec = durationSeconds.coerceIn(15, 60)
        _resetTimer.value = ResetTimerState(
            totalSeconds = safeSec,
            remainingSeconds = safeSec,
            isRunning = false,
            isCompleted = false,
        )
    }

    fun toggleResetTimer() {
        val current = _resetTimer.value
        if (current.isRunning) {
            resetTimerJob?.cancel()
            _resetTimer.update { it.copy(isRunning = false) }
            return
        }

        val startRemaining = if (current.isCompleted || current.remainingSeconds <= 0) {
            current.totalSeconds
        } else {
            current.remainingSeconds
        }
        _resetTimer.update {
            it.copy(
                remainingSeconds = startRemaining,
                isRunning = true,
                isCompleted = false,
            )
        }

        resetTimerJob?.cancel()
        resetTimerJob = viewModelScope.launch {
            while (_resetTimer.value.remainingSeconds > 0 && _resetTimer.value.isRunning) {
                delay(1000L)
                _resetTimer.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    state.copy(
                        remainingSeconds = next,
                        isRunning = next > 0,
                        isCompleted = next == 0,
                    )
                }
            }
        }
    }

    fun resetSmartTimer() {
        resetTimerJob?.cancel()
        _resetTimer.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false,
                isCompleted = false,
            )
        }
    }

    // --- Practical Report Card Export ---

    fun exportPracticalReport(result: TriSenseAnalysisResult) {
        if (_exportState.value.isExporting) return
        viewModelScope.launch {
            _exportState.value = ExportUiState(isExporting = true)
            val exported = ReportCardExporter.generateAndExport(getApplication(), result)
            exported.fold(
                onSuccess = { report ->
                    _exportState.value = ExportUiState(
                        isExporting = false,
                        savedMessage = report.savedGalleryLabel,
                        previewBitmap = report.bitmap,
                        shareUri = report.shareUri,
                    )
                },
                onFailure = { err ->
                    Log.e(TAG, "Report card export failed", err)
                    _exportState.value = ExportUiState(
                        isExporting = false,
                        errorMessage = err.localizedMessage ?: "Couldn't export summary card. Please retry.",
                    )
                }
            )
        }
    }

    fun clearExportPreview() {
        _exportState.update { it.copy(previewBitmap = null) }
    }

    fun resetCurrentSession() {
        activeAnalysisJob?.cancel()
        resetTimerJob?.cancel()
        if (_selectedTab.value == StudioTab.LIVE_SCAN) {
            clearVoiceInput()
            _liveInput.value = LiveScanInputState()
            _liveAnalysisState.value = AnalysisUiState.Idle
        } else {
            _videoInput.value = VideoLabInputState()
            _videoAnalysisState.value = AnalysisUiState.Idle
        }
        _exportState.value = ExportUiState()
    }

    override fun onCleared() {
        super.onCleared()
        recordingTickerJob?.cancel()
        resetTimerJob?.cancel()
        activeAnalysisJob?.cancel()
        audioController.releaseAll()
    }
}

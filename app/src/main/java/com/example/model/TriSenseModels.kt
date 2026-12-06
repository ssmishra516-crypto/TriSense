package com.example.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EmotionAngryColor
import com.example.ui.theme.EmotionDisgustColor
import com.example.ui.theme.EmotionFearColor
import com.example.ui.theme.EmotionHappyColor
import com.example.ui.theme.EmotionNeutralColor
import com.example.ui.theme.EmotionSadColor
import com.example.ui.theme.EmotionSurpriseColor

enum class StudioTab {
    LIVE_SCAN,
    VIDEO_LAB,
}

enum class CoreEmotion(val label: String, val accentColor: Color) {
    HAPPY("Happy", EmotionHappyColor),
    SAD("Sad", EmotionSadColor),
    ANGRY("Angry", EmotionAngryColor),
    FEAR("Fear", EmotionFearColor),
    SURPRISE("Surprise", EmotionSurpriseColor),
    DISGUST("Disgust", EmotionDisgustColor),
    NEUTRAL("Neutral", EmotionNeutralColor);

    companion object {
        fun fromString(raw: String): CoreEmotion {
            val cleaned = raw.trim().lowercase()
            return entries.firstOrNull { it.label.lowercase() == cleaned || it.name.lowercase() == cleaned }
                ?: when {
                    cleaned.contains("joy") || cleaned.contains("happy") || cleaned.contains("excit") -> HAPPY
                    cleaned.contains("sad") || cleaned.contains("down") || cleaned.contains("tired") -> SAD
                    cleaned.contains("ang") || cleaned.contains("frustrat") -> ANGRY
                    cleaned.contains("fear") || cleaned.contains("anxi") || cleaned.contains("stress") || cleaned.contains("tense") -> FEAR
                    cleaned.contains("surpris") || cleaned.contains("amaze") -> SURPRISE
                    cleaned.contains("disgust") -> DISGUST
                    else -> NEUTRAL
                }
        }
    }
}

data class EmotionScore(
    val emotion: CoreEmotion,
    val percentage: Int,
)

data class VocalMetrics(
    val toneSummary: String,
    val pitchEnergy: String,
    val speakingPace: String,
    val stressConfidence: String,
)

data class MaskedEmotionInfo(
    val isMismatch: Boolean,
    val headline: String,
    val explanation: String,
    val faceSignal: String,
    val voiceSignal: String,
    val textSignal: String,
)

data class SmartResetAction(
    val title: String,
    val category: String,
    val description: String,
    val durationSeconds: Int,
    val phaseCues: List<String>,
)

data class TimelineSegment(
    val startLabel: String,
    val endLabel: String,
    val startMs: Long,
    val dominantEmotion: CoreEmotion,
    val intensityPercent: Int,
    val visualCue: String,
    val audioCue: String,
    val summary: String,
)

data class TriSenseAnalysisResult(
    val id: String,
    val timestampLabel: String,
    val modeLabel: String,
    val modalitiesAnalyzed: List<String>,
    val overallMood: String,
    val dominantEmotion: CoreEmotion,
    val fusionConfidence: Int,
    val studioInsight: String,
    val emotionBreakdown: List<EmotionScore>,
    val vocalMetrics: VocalMetrics?,
    val maskedEmotion: MaskedEmotionInfo,
    val smartReset: SmartResetAction,
    val timelineSegments: List<TimelineSegment> = emptyList(),
    val keyTakeaways: List<String> = emptyList(),
)

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data class Analyzing(val stageMessage: String) : AnalysisUiState
    data class Success(val result: TriSenseAnalysisResult) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

data class DemoVoicePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val acousticDescription: String,
)

val DEMO_VOICE_PRESETS = listOf(
    DemoVoicePreset(
        id = "tense_fast",
        label = "Tense & Fast-Paced",
        subtitle = "High energy, slightly strained pitch, rushed cadence",
        acousticDescription = "Demo vocal recording sample: Rapid speaking pace (~168 WPM), elevated pitch with slight vocal tension and short breath intervals, suggesting underlying stress despite steady volume."
    ),
    DemoVoicePreset(
        id = "upbeat_confident",
        label = "Upbeat Studio Intro",
        subtitle = "Warm resonance, crisp pacing, lively pitch variation",
        acousticDescription = "Demo vocal recording sample: Energetic, well-paced delivery (~138 WPM), bright pitch inflection, warm tonal resonance, and confident emphasis."
    ),
    DemoVoicePreset(
        id = "low_fatigued",
        label = "Low Energy & Quiet",
        subtitle = "Slower cadence, softer volume, downward intonation",
        acousticDescription = "Demo vocal recording sample: Slow speaking pace (~96 WPM), flattened pitch contour, softer energy with trailing sighs at sentence endings."
    ),
)

val THOUGHT_SAMPLE_PROMPTS = listOf(
    "I keep smiling on camera, but honestly I'm exhausted and way behind on edits.",
    "Feeling super energized for today's creator shoot — every take is clicking!",
    "The export failed twice right before deadline and I'm really frustrated.",
    "Steady focus session today — just outlining ideas and organizing clips.",
)

data class FaceLandmarkSummary(
    val faceCount: Int,
    val detectedLandmarks: List<String>,
    val smilingPercent: Int?,
    val leftEyeOpenPercent: Int?,
    val rightEyeOpenPercent: Int?,
    val headYawDegrees: Float,
    val headTiltDegrees: Float,
) {
    val averageEyeOpenPercent: Int?
        get() = when {
            leftEyeOpenPercent != null && rightEyeOpenPercent != null ->
                (leftEyeOpenPercent + rightEyeOpenPercent) / 2
            leftEyeOpenPercent != null -> leftEyeOpenPercent
            else -> rightEyeOpenPercent
        }
}

data class LiveFaceEmotionSample(
    val id: Long,
    val timestampLabel: String,
    val emotion: CoreEmotion,
    val confidencePercent: Int,
    val cueDetail: String,
)

data class LiveScanInputState(
    val faceBitmap: Bitmap? = null,
    val faceSourceLabel: String? = null,
    val faceLandmarks: FaceLandmarkSummary? = null,
    val isFaceDemo: Boolean = false,
    val voiceBytes: ByteArray? = null,
    val voiceMimeType: String? = null,
    val voiceFilePath: String? = null,
    val voiceLabel: String? = null,
    val voiceDurationSec: Float = 0f,
    val selectedDemoVoice: DemoVoicePreset? = null,
    val isRecording: Boolean = false,
    val recordingRemainingSec: Float = 5.0f,
    val liveAmplitudes: List<Float> = List(24) { 0.12f },
    val isPlayingVoice: Boolean = false,
    val thoughtText: String = "",
    val statusBanner: String? = null,
) {
    val hasFace: Boolean get() = faceBitmap != null
    val hasVoice: Boolean get() = voiceBytes != null || selectedDemoVoice != null
    val hasText: Boolean get() = thoughtText.isNotBlank()
    val hasAnyInput: Boolean get() = hasFace || hasVoice || hasText
    val activeModalities: List<String>
        get() = buildList {
            if (hasFace) add("Face")
            if (hasVoice) add("Voice")
            if (hasText) add("Text")
        }
}

data class VideoLabInputState(
    val videoUri: Uri? = null,
    val videoTitle: String? = null,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val isDemoVideoLoaded: Boolean = false,
    val demoPreviewBitmap: Bitmap? = null,
    val activeSeekMs: Long? = null,
    val selectedSegmentIndex: Int? = null,
    val statusBanner: String? = null,
) {
    val isReady: Boolean get() = videoUri != null || isDemoVideoLoaded
}

data class ResetTimerState(
    val totalSeconds: Int = 30,
    val remainingSeconds: Int = 30,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
)

data class ExportUiState(
    val isExporting: Boolean = false,
    val savedMessage: String? = null,
    val errorMessage: String? = null,
    val previewBitmap: Bitmap? = null,
    val shareUri: Uri? = null,
)

package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.CoreEmotion
import com.example.model.DemoVoicePreset
import com.example.model.EmotionScore
import com.example.model.FaceLandmarkSummary
import com.example.model.MaskedEmotionInfo
import com.example.model.SmartResetAction
import com.example.model.TimelineSegment
import com.example.model.TriSenseAnalysisResult
import com.example.model.VocalMetrics
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "TriSenseAiService"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

class TriSenseAiService {

    private val emotionBreakdownSchema = Schema.obj(
        properties = mapOf(
            "happy" to Schema.integer(description = "Percentage score 0-100 for Happy"),
            "sad" to Schema.integer(description = "Percentage score 0-100 for Sad"),
            "angry" to Schema.integer(description = "Percentage score 0-100 for Angry"),
            "fear" to Schema.integer(description = "Percentage score 0-100 for Fear"),
            "surprise" to Schema.integer(description = "Percentage score 0-100 for Surprise"),
            "disgust" to Schema.integer(description = "Percentage score 0-100 for Disgust"),
            "neutral" to Schema.integer(description = "Percentage score 0-100 for Neutral"),
        )
    )

    private val vocalMetricsSchema = Schema.obj(
        properties = mapOf(
            "toneSummary" to Schema.string(description = "Short label for vocal tone, e.g. Warm & Expressive or Tense & Rushed"),
            "pitchEnergy" to Schema.string(description = "Pitch and vocal energy cue, e.g. Elevated pitch, high energy"),
            "speakingPace" to Schema.string(description = "Speaking pace cue, e.g. Fast cadence (~165 WPM) or Steady measured pace"),
            "stressConfidence" to Schema.string(description = "Vocal confidence vs stress cue, e.g. Moderate tension • 74% vocal clarity"),
        )
    )

    private val maskedEmotionSchema = Schema.obj(
        properties = mapOf(
            "isMismatch" to Schema.boolean(description = "True if face, voice, and/or text contradict each other (e.g., polite smile paired with stressed/sad voice or text). False if signals align or only one signal is provided."),
            "headline" to Schema.string(description = "Short punchy alert headline (3-6 words)"),
            "explanation" to Schema.string(description = "1-2 concise sentences comparing the signals clearly without clinical language"),
            "faceSignal" to Schema.string(description = "Brief detected facial cue or 'Not provided'"),
            "voiceSignal" to Schema.string(description = "Brief detected vocal cue or 'Not provided'"),
            "textSignal" to Schema.string(description = "Brief detected text cue or 'Not provided'"),
        )
    )

    private val smartResetSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Practical non-clinical reset title, e.g. 30-Second Paced Breathing Reset or Studio Focus Recalibration"),
            "category" to Schema.enumeration(
                values = listOf("Paced Breathing", "Focus Reset", "Energy Boost", "Creative Momentum"),
                description = "Category of practical non-clinical creator reset"
            ),
            "description" to Schema.string(description = "Practical, encouraging 1-2 sentence reset tip tailored to the detected mood for a creator/student"),
            "durationSeconds" to Schema.integer(description = "Duration in seconds for the quick reset timer, typically 30"),
            "phaseCues" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 short actionable step cues that rotate during the 30-second timer"
            ),
        )
    )

    private val timelineSegmentSchema = Schema.obj(
        properties = mapOf(
            "startLabel" to Schema.string(description = "Start timestamp formatted as M:SS, e.g. 0:00"),
            "endLabel" to Schema.string(description = "End timestamp formatted as M:SS, e.g. 0:04"),
            "startMs" to Schema.integer(description = "Segment start time in milliseconds"),
            "dominantEmotion" to Schema.enumeration(
                values = listOf("Happy", "Sad", "Angry", "Fear", "Surprise", "Disgust", "Neutral"),
                description = "Dominant emotion during this timestamp window"
            ),
            "intensityPercent" to Schema.integer(description = "Intensity score 0-100"),
            "visualCue" to Schema.string(description = "Concise visual expression cue observed"),
            "audioCue" to Schema.string(description = "Concise vocal/audio tone cue observed"),
            "summary" to Schema.string(description = "One-line takeaway for this segment"),
        )
    )

    private val liveScanResponseSchema = Schema.obj(
        properties = mapOf(
            "overallMood" to Schema.string(description = "Short 2-4 word expressive mood title, e.g. Masked Fatigue, Upbeat Creative Flow, High-Alert Tension"),
            "dominantEmotion" to Schema.enumeration(
                values = listOf("Happy", "Sad", "Angry", "Fear", "Surprise", "Disgust", "Neutral"),
                description = "Single strongest emotion across fused signals"
            ),
            "fusionConfidence" to Schema.integer(description = "Overall fusion confidence percentage 0-100"),
            "studioInsight" to Schema.string(description = "2 concise sentences explaining how the active inputs fused into this mood reading"),
            "emotionBreakdown" to emotionBreakdownSchema,
            "vocalMetrics" to vocalMetricsSchema,
            "maskedEmotion" to maskedEmotionSchema,
            "smartReset" to smartResetSchema,
            "keyTakeaways" to Schema.array(
                items = Schema.string(),
                description = "3 short bullet takeaways suitable for a practical lab report card"
            ),
        ),
        optionalProperties = listOf("vocalMetrics")
    )

    private val videoLabResponseSchema = Schema.obj(
        properties = mapOf(
            "overallMood" to Schema.string(description = "Short 2-4 word overall mood title across the video"),
            "dominantEmotion" to Schema.enumeration(
                values = listOf("Happy", "Sad", "Angry", "Fear", "Surprise", "Disgust", "Neutral"),
                description = "Overall dominant emotion across the full video"
            ),
            "fusionConfidence" to Schema.integer(description = "Overall video+audio fusion confidence 0-100"),
            "studioInsight" to Schema.string(description = "2 concise sentences summarizing how expressions and audio tone evolve across the video"),
            "emotionBreakdown" to emotionBreakdownSchema,
            "vocalMetrics" to vocalMetricsSchema,
            "maskedEmotion" to maskedEmotionSchema,
            "smartReset" to smartResetSchema,
            "timelineSegments" to Schema.array(
                items = timelineSegmentSchema,
                description = "3 to 6 sequential timestamp segments covering the video duration, e.g. 0:00-0:04, 0:04-0:08"
            ),
            "keyTakeaways" to Schema.array(
                items = Schema.string(),
                description = "3 short bullet takeaways suitable for a practical lab summary card"
            ),
        )
    )

    private val liveModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = liveScanResponseSchema
                temperature = 0.35f
            }
        )
    }

    private val videoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = videoLabResponseSchema
                temperature = 0.35f
            }
        )
    }

    suspend fun analyzeLiveTriSense(
        faceBitmap: Bitmap?,
        faceSourceLabel: String?,
        faceLandmarks: FaceLandmarkSummary? = null,
        voiceBytes: ByteArray?,
        voiceMimeType: String?,
        voiceDemoPreset: DemoVoicePreset?,
        thoughtText: String,
    ): TriSenseAnalysisResult {
        val activeModalities = buildList {
            if (faceBitmap != null) add("Face")
            if (voiceBytes != null || voiceDemoPreset != null) add("Voice")
            if (thoughtText.isNotBlank()) add("Text")
        }
        require(activeModalities.isNotEmpty()) {
            "Provide at least one input (Face, Voice, or Thought Text) to run TriSense analysis."
        }

        val prompt = buildString {
            appendLine("You are TriSense AI, a modern Creator & AI Studio multimodal emotion intelligence engine.")
            appendLine("STRICT RULE: This is a creative studio & educational practical tool — NEVER use medical, hospital, clinical, psychiatric, or diagnostic terminology.")
            appendLine("Analyze ONLY the provided modalities (${activeModalities.joinToString(", ")}) and fuse them into a unified emotion profile.")
            appendLine("Return realistic, nuanced percentages for all 7 core emotions (Happy, Sad, Angry, Fear, Surprise, Disgust, Neutral) totaling roughly 100.")
            appendLine("For Masked Emotion Alert: carefully compare visual facial expression vs vocal tone vs typed text sentiment. If there is a contradiction (such as smiling on camera while voice or text reveals exhaustion, stress, sadness, or frustration), set isMismatch=true and explain the exact contrast clearly. If signals align or only 1 modality is present, set isMismatch=false and confirm alignment.")
            appendLine("For Smart Action Card: suggest a practical 30-second non-clinical creator reset (Paced Breathing, Focus Reset, Energy Boost, or Creative Momentum) with 3-4 concise phase cues.")
            if (faceBitmap != null) {
                appendLine("MODALITY 1 (FACE): Analyze facial expression cues in the attached image (${faceSourceLabel ?: "captured photo"}).")
                faceLandmarks?.let { lm ->
                    appendLine(
                        "ON-DEVICE ML KIT FACE TELEMETRY: ${lm.faceCount} face(s), ${lm.detectedLandmarks.size} landmarks (${lm.detectedLandmarks.joinToString(", ")}), " +
                            "smileProbability=${lm.smilingPercent ?: "N/A"}%, eyeOpenness=${lm.averageEyeOpenPercent ?: "N/A"}%, " +
                            "headYaw=${"%.1f".format(lm.headYawDegrees)}deg, headTilt=${"%.1f".format(lm.headTiltDegrees)}deg."
                    )
                }
            } else {
                appendLine("MODALITY 1 (FACE): Not provided.")
            }
            if (voiceBytes != null && !voiceMimeType.isNullOrBlank()) {
                appendLine("MODALITY 2 (VOICE): Analyze vocal tone, pitch/energy, speaking pace, and confidence/stress cues from the attached audio recording.")
            } else if (voiceDemoPreset != null) {
                appendLine("MODALITY 2 (VOICE - DEMO STUDIO SAMPLE): ${voiceDemoPreset.acousticDescription}")
            } else {
                appendLine("MODALITY 2 (VOICE): Not provided.")
            }
            if (thoughtText.isNotBlank()) {
                appendLine("MODALITY 3 (THOUGHT BOX TEXT): \"$thoughtText\"")
            } else {
                appendLine("MODALITY 3 (THOUGHT BOX TEXT): Not provided.")
            }
        }

        val inputContent = content {
            text(prompt)
            if (faceBitmap != null) {
                image(faceBitmap)
            }
            if (voiceBytes != null && !voiceMimeType.isNullOrBlank()) {
                inlineData(voiceBytes, voiceMimeType)
            }
        }

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                liveModel.generateContent(inputContent)
            }
            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("TriSense AI returned an empty response. Please try again.")
            parseAnalysisJson(
                rawJson = rawJson,
                modeLabel = "Live Tri-Sense Scan",
                modalitiesAnalyzed = activeModalities,
                expectTimeline = false,
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Live Tri-Sense analysis timed out", e)
            throw IllegalStateException("Analysis timed out after 60 seconds. Try a shorter clip or retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live Tri-Sense analysis failed", e)
            throw IllegalStateException(
                e.localizedMessage ?: "Unable to complete Tri-Sense analysis. Check connection and try again."
            )
        }
    }

    suspend fun analyzeVideoLab(
        videoBytes: ByteArray?,
        videoMimeType: String?,
        extractedFrames: List<Pair<Long, Bitmap>>,
        durationMs: Long,
        videoTitle: String,
        isDemoScenario: Boolean,
    ): TriSenseAnalysisResult {
        val effectiveDurationSec = (durationMs / 1000L).coerceAtLeast(12L)
        val prompt = buildString {
            appendLine("You are TriSense AI Video Analyzer Lab, a modern Creator & AI Studio multimodal video emotion analyzer.")
            appendLine("STRICT RULE: Strictly non-medical, non-clinical creator studio tool.")
            appendLine("Video title: \"$videoTitle\" (duration ~${effectiveDurationSec}s).")
            if (videoBytes != null && !videoMimeType.isNullOrBlank()) {
                appendLine("Analyze BOTH visual facial expressions AND vocal/audio tone across the full attached video file.")
            } else if (isDemoScenario) {
                appendLine("This is a Creator Studio Demo Video clip (~16 seconds) featuring the creator shown in the attached studio frame recording a behind-the-scenes vlog take:")
                appendLine("- 0:00-0:04: Energetic intro wave and bright vocal greeting.")
                appendLine("- 0:04-0:08: Slight hesitation while checking edit notes; polite smile remains while voice cadence speeds up slightly.")
                appendLine("- 0:08-0:12: Brief frustration sigh over render delays; brow subtly knits and tone drops.")
                appendLine("- 0:12-0:16: Resets posture, laughs it off with a genuine relieved grin and warm sign-off.")
                appendLine("Produce a cohesive timeline analysis anchored to the attached frame and studio clip cues.")
            } else {
                appendLine("Analyze the attached timestamped video keyframes extracted evenly across ${effectiveDurationSec}s and infer expression shifts plus pacing cues.")
            }
            appendLine("Create 4 evenly spaced sequential timelineSegments covering 0:00 to the video end (e.g., 0:00-0:04, 0:04-0:08, etc.) with accurate startMs values in milliseconds.")
            appendLine("Provide full 7-emotion breakdown, vocalMetrics, Masked Emotion Alert comparing visual expression vs audio tone, a 30-second Smart Action Card reset, and 3 concise keyTakeaways.")
        }

        val inputContent = content {
            text(prompt)
            if (videoBytes != null && !videoMimeType.isNullOrBlank()) {
                inlineData(videoBytes, videoMimeType)
            } else {
                extractedFrames.forEach { (timestampMs, bitmap) ->
                    text("Video frame at ${timestampMs / 1000}s:")
                    image(bitmap)
                }
            }
        }

        val modalities = when {
            videoBytes != null -> listOf("Video", "Audio Track")
            isDemoScenario -> listOf("Demo Video", "Audio Cues")
            else -> listOf("Video Frames", "Pacing Cues")
        }

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                videoModel.generateContent(inputContent)
            }
            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Video Analyzer Lab returned an empty response. Please try again.")
            parseAnalysisJson(
                rawJson = rawJson,
                modeLabel = "Video Analyzer Lab",
                modalitiesAnalyzed = modalities,
                expectTimeline = true,
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Video Analyzer Lab timed out", e)
            throw IllegalStateException("Video analysis timed out after 60 seconds. Try a shorter clip under 20 seconds.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Video Analyzer Lab failed", e)
            throw IllegalStateException(
                e.localizedMessage ?: "Unable to analyze video clip. Ensure format is MP4/MOV and try again."
            )
        }
    }

    private fun parseAnalysisJson(
        rawJson: String,
        modeLabel: String,
        modalitiesAnalyzed: List<String>,
        expectTimeline: Boolean,
    ): TriSenseAnalysisResult {
        val json = JSONObject(rawJson)

        val overallMood = json.optString("overallMood", "Balanced Studio Focus")
        val dominantEmotion = CoreEmotion.fromString(json.optString("dominantEmotion", "Neutral"))
        val fusionConfidence = json.optInt("fusionConfidence", 82).coerceIn(1, 100)
        val studioInsight = json.optString(
            "studioInsight",
            "Signals were fused across active studio modalities to estimate your current creative energy."
        )

        val breakdownObj = json.optJSONObject("emotionBreakdown")
        val rawScores = listOf(
            EmotionScore(CoreEmotion.HAPPY, breakdownObj?.optInt("happy", 0)?.coerceIn(0, 100) ?: 0),
            EmotionScore(CoreEmotion.SAD, breakdownObj?.optInt("sad", 0)?.coerceIn(0, 100) ?: 0),
            EmotionScore(CoreEmotion.ANGRY, breakdownObj?.optInt("angry", 0)?.coerceIn(0, 100) ?: 0),
            EmotionScore(CoreEmotion.FEAR, breakdownObj?.optInt("fear", 0)?.coerceIn(0, 100) ?: 0),
            EmotionScore(CoreEmotion.SURPRISE, breakdownObj?.optInt("surprise", 0)?.coerceIn(0, 100) ?: 0),
            EmotionScore(CoreEmotion.DISGUST, breakdownObj?.optInt("disgust", 0)?.coerceIn(0, 100) ?: 0),
            EmotionScore(CoreEmotion.NEUTRAL, breakdownObj?.optInt("neutral", 0)?.coerceIn(0, 100) ?: 0),
        )
        val sortedBreakdown = normalizeScores(rawScores, dominantEmotion)

        val vocalObj = json.optJSONObject("vocalMetrics")
        val vocalMetrics = vocalObj?.let {
            VocalMetrics(
                toneSummary = it.optString("toneSummary", "Measured Studio Tone"),
                pitchEnergy = it.optString("pitchEnergy", "Balanced pitch & energy"),
                speakingPace = it.optString("speakingPace", "Moderate speaking pace"),
                stressConfidence = it.optString("stressConfidence", "Steady vocal clarity"),
            )
        }

        val maskedObj = json.optJSONObject("maskedEmotion")
        val maskedInfo = MaskedEmotionInfo(
            isMismatch = maskedObj?.optBoolean("isMismatch", false) ?: false,
            headline = maskedObj?.optString("headline", "Signals Aligned") ?: "Signals Aligned",
            explanation = maskedObj?.optString(
                "explanation",
                "Active inputs reflect a consistent emotional direction."
            ) ?: "Active inputs reflect a consistent emotional direction.",
            faceSignal = maskedObj?.optString("faceSignal", "Not provided") ?: "Not provided",
            voiceSignal = maskedObj?.optString("voiceSignal", "Not provided") ?: "Not provided",
            textSignal = maskedObj?.optString("textSignal", "Not provided") ?: "Not provided",
        )

        val resetObj = json.optJSONObject("smartReset")
        val phaseCues = parseStringList(resetObj?.optJSONArray("phaseCues"))
            .ifEmpty { listOf("Inhale slowly for 4s", "Hold steady for 2s", "Exhale cleanly for 4s") }
        val smartReset = SmartResetAction(
            title = resetObj?.optString("title", "30-Second Paced Breathing Reset")
                ?: "30-Second Paced Breathing Reset",
            category = resetObj?.optString("category", "Paced Breathing") ?: "Paced Breathing",
            description = resetObj?.optString(
                "description",
                "Step back from the screen for 30 seconds and follow the guided rhythm to clear creative friction."
            ) ?: "Step back for 30 seconds to reset your creative focus.",
            durationSeconds = (resetObj?.optInt("durationSeconds", 30) ?: 30).coerceIn(15, 60),
            phaseCues = phaseCues,
        )

        val timelineSegments = if (expectTimeline) {
            parseTimelineSegments(json.optJSONArray("timelineSegments"))
        } else {
            emptyList()
        }

        val takeaways = parseStringList(json.optJSONArray("keyTakeaways"))
            .ifEmpty {
                listOf(
                    "Dominant detected state: ${dominantEmotion.label} ($fusionConfidence% fusion confidence).",
                    maskedInfo.headline,
                    "Recommended quick reset: ${smartReset.title}."
                )
            }

        val timestampLabel = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
            .format(Date())

        return TriSenseAnalysisResult(
            id = UUID.randomUUID().toString().take(8).uppercase(Locale.US),
            timestampLabel = timestampLabel,
            modeLabel = modeLabel,
            modalitiesAnalyzed = modalitiesAnalyzed,
            overallMood = overallMood,
            dominantEmotion = dominantEmotion,
            fusionConfidence = fusionConfidence,
            studioInsight = studioInsight,
            emotionBreakdown = sortedBreakdown,
            vocalMetrics = vocalMetrics,
            maskedEmotion = maskedInfo,
            smartReset = smartReset,
            timelineSegments = timelineSegments,
            keyTakeaways = takeaways,
        )
    }

    private fun normalizeScores(
        scores: List<EmotionScore>,
        dominant: CoreEmotion,
    ): List<EmotionScore> {
        val total = scores.sumOf { it.percentage }
        val adjusted = if (total <= 0) {
            scores.map {
                if (it.emotion == dominant) it.copy(percentage = 64)
                else if (it.emotion == CoreEmotion.NEUTRAL) it.copy(percentage = 24)
                else it.copy(percentage = 2)
            }
        } else {
            scores
        }
        return adjusted.sortedByDescending { it.percentage }
    }

    private fun parseTimelineSegments(array: JSONArray?): List<TimelineSegment> {
        if (array == null) return emptyList()
        val result = mutableListOf<TimelineSegment>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            result.add(
                TimelineSegment(
                    startLabel = obj.optString("startLabel", "0:0${i * 4}"),
                    endLabel = obj.optString("endLabel", "0:0${(i + 1) * 4}"),
                    startMs = obj.optLong("startMs", i * 4000L).coerceAtLeast(0L),
                    dominantEmotion = CoreEmotion.fromString(obj.optString("dominantEmotion", "Neutral")),
                    intensityPercent = obj.optInt("intensityPercent", 70).coerceIn(1, 100),
                    visualCue = obj.optString("visualCue", "Subtle facial shift"),
                    audioCue = obj.optString("audioCue", "Steady vocal tone"),
                    summary = obj.optString("summary", "Expression and vocal cues tracked."),
                )
            )
        }
        return result
    }

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length())
            .mapNotNull { idx -> array.optString(idx).takeIf { it.isNotBlank() } }
    }
}

package com.example.media

import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import com.example.model.CoreEmotion
import com.example.model.FaceLandmarkSummary
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TAG = "FaceLandmarkAnalyzer"

data class DetectedLandmarkPoint(
    val type: Int,
    val label: String,
    val x: Float,
    val y: Float,
)

data class LiveEmotionReading(
    val emotion: CoreEmotion,
    val confidencePercent: Int,
    val cueDetail: String,
)

data class DetectedFaceOverlay(
    val boundingBox: RectF,
    val landmarks: List<DetectedLandmarkPoint>,
    val smilingPercent: Int?,
    val leftEyeOpenPercent: Int?,
    val rightEyeOpenPercent: Int?,
    val headYawDegrees: Float,
    val headTiltDegrees: Float,
    val liveEmotion: LiveEmotionReading,
    val summary: FaceLandmarkSummary,
)

object FaceLandmarkAnalyzer {

    private val trackedLandmarkTypes = listOf(
        FaceLandmark.LEFT_EYE to "Left Eye",
        FaceLandmark.RIGHT_EYE to "Right Eye",
        FaceLandmark.NOSE_BASE to "Nose",
        FaceLandmark.MOUTH_LEFT to "Mouth L",
        FaceLandmark.MOUTH_RIGHT to "Mouth R",
        FaceLandmark.MOUTH_BOTTOM to "Mouth Base",
        FaceLandmark.LEFT_CHEEK to "Left Cheek",
        FaceLandmark.RIGHT_CHEEK to "Right Cheek",
        FaceLandmark.LEFT_EAR to "Left Ear",
        FaceLandmark.RIGHT_EAR to "Right Ear",
    )

    fun createLiveFaceDetector(): FaceDetector {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.15f)
            .enableTracking()
            .build()
        return FaceDetection.getClient(options)
    }

    fun extractOverlay(face: Face): DetectedFaceOverlay {
        val points = trackedLandmarkTypes.mapNotNull { (type, label) ->
            val landmark = face.getLandmark(type) ?: return@mapNotNull null
            DetectedLandmarkPoint(
                type = type,
                label = label,
                x = landmark.position.x,
                y = landmark.position.y,
            )
        }
        val smilePct = face.smilingProbability?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
        val leftEyePct = face.leftEyeOpenProbability?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
        val rightEyePct = face.rightEyeOpenProbability?.let { (it * 100f).roundToInt().coerceIn(0, 100) }

        val summary = FaceLandmarkSummary(
            faceCount = 1,
            detectedLandmarks = points.map { it.label },
            smilingPercent = smilePct,
            leftEyeOpenPercent = leftEyePct,
            rightEyeOpenPercent = rightEyePct,
            headYawDegrees = face.headEulerAngleY,
            headTiltDegrees = face.headEulerAngleZ,
        )

        val liveEmotion = inferLiveEmotion(
            smilePct = smilePct,
            avgEyeOpenPct = summary.averageEyeOpenPercent,
            headPitchDeg = face.headEulerAngleX,
            headTiltDeg = face.headEulerAngleZ,
        )

        return DetectedFaceOverlay(
            boundingBox = RectF(face.boundingBox),
            landmarks = points,
            smilingPercent = smilePct,
            leftEyeOpenPercent = leftEyePct,
            rightEyeOpenPercent = rightEyePct,
            headYawDegrees = face.headEulerAngleY,
            headTiltDegrees = face.headEulerAngleZ,
            liveEmotion = liveEmotion,
            summary = summary,
        )
    }

    private fun inferLiveEmotion(
        smilePct: Int?,
        avgEyeOpenPct: Int?,
        headPitchDeg: Float,
        headTiltDeg: Float,
    ): LiveEmotionReading {
        val smile = smilePct ?: 25
        val eyes = avgEyeOpenPct ?: 80

        return when {
            smile >= 65 -> LiveEmotionReading(
                emotion = CoreEmotion.HAPPY,
                confidencePercent = (68 + (smile - 65) * 0.85f).roundToInt().coerceIn(68, 98),
                cueDetail = "Smile $smile% • Eyes $eyes%",
            )
            smile in 40..64 -> LiveEmotionReading(
                emotion = CoreEmotion.HAPPY,
                confidencePercent = (58 + (smile - 40) * 0.6f).roundToInt().coerceIn(58, 74),
                cueDetail = "Warm smile $smile%",
            )
            eyes >= 92 && smile < 25 && headPitchDeg > 6f -> LiveEmotionReading(
                emotion = CoreEmotion.SURPRISE,
                confidencePercent = (64 + (eyes - 90) * 2).coerceIn(64, 86),
                cueDetail = "Wide gaze $eyes% • Raised head",
            )
            eyes < 38 && smile < 25 -> LiveEmotionReading(
                emotion = CoreEmotion.SAD,
                confidencePercent = (62 + (38 - eyes) * 0.7f).roundToInt().coerceIn(62, 84),
                cueDetail = "Low gaze • Eyes $eyes%",
            )
            eyes in 38..58 && smile < 12 && abs(headTiltDeg) < 10f -> LiveEmotionReading(
                emotion = CoreEmotion.ANGRY,
                confidencePercent = (60 + (60 - eyes)).coerceIn(60, 82),
                cueDetail = "Focused squint • Tight mouth",
            )
            else -> LiveEmotionReading(
                emotion = CoreEmotion.NEUTRAL,
                confidencePercent = (72 + (100 - abs(smile - 20)) / 6).coerceIn(68, 90),
                cueDetail = "Steady neutral • Eyes $eyes%",
            )
        }
    }

    suspend fun analyzeStaticBitmap(bitmap: Bitmap): FaceLandmarkSummary? =
        suspendCancellableCoroutine { continuation ->
            val detector = FaceDetection.getClient(
                FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                    .build()
            )
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            detector.process(inputImage)
                .addOnSuccessListener { faces ->
                    val primary = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                    val summary = primary?.let {
                        extractOverlay(it).summary.copy(faceCount = faces.size)
                    }
                    detector.close()
                    if (continuation.isActive) continuation.resume(summary)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Static bitmap ML Kit face landmark scan failed", e)
                    detector.close()
                    if (continuation.isActive) continuation.resume(null)
                }
        }
}

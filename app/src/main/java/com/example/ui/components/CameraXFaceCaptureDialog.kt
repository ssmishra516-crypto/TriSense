package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.media.DetectedFaceOverlay
import com.example.media.FaceLandmarkAnalyzer
import com.example.model.CoreEmotion
import com.example.model.FaceLandmarkSummary
import com.example.model.LiveFaceEmotionSample
import com.example.ui.theme.AlignedEmerald
import com.example.ui.theme.CrispCyan
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioCharcoal
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioGlassBorder
import com.example.ui.theme.StudioInputSurface
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.google.mlkit.vision.face.FaceLandmark

private const val TAG = "CameraXFaceCapture"

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraXFaceCaptureDialog(
    liveEmotions: List<LiveFaceEmotionSample>,
    onLiveEmotionDetected: (CoreEmotion, Int, String) -> Unit,
    onClearLiveEmotions: () -> Unit,
    onBitmapCaptured: (Bitmap, FaceLandmarkSummary?) -> Unit,
    onUseDemoPortrait: () -> Unit,
    onPermissionDenied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var hasRequestedPermission by remember { mutableStateOf(false) }

    val cameraPermissionState = rememberPermissionState(
        permission = Manifest.permission.CAMERA
    ) { granted ->
        if (!granted) {
            onPermissionDenied()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = StudioSlate,
            border = BorderStroke(
                1.2.dp,
                Brush.linearGradient(listOf(ElectricViolet, CrispCyan))
            ),
        ) {
            if (cameraPermissionState.status.isGranted) {
                CameraXLivePreviewContent(
                    liveEmotions = liveEmotions,
                    onLiveEmotionDetected = onLiveEmotionDetected,
                    onClearLiveEmotions = onClearLiveEmotions,
                    onBitmapCaptured = onBitmapCaptured,
                    onUseDemoPortrait = onUseDemoPortrait,
                    onDismiss = onDismiss,
                )
            } else {
                val isPermanentlyDenied =
                    hasRequestedPermission && !cameraPermissionState.status.shouldShowRationale

                CameraPermissionRequestContent(
                    shouldShowRationale = cameraPermissionState.status.shouldShowRationale,
                    isPermanentlyDenied = isPermanentlyDenied,
                    onRequestPermission = {
                        hasRequestedPermission = true
                        cameraPermissionState.launchPermissionRequest()
                    },
                    onOpenSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(intent)
                    },
                    onUseDemoPortrait = {
                        onUseDemoPortrait()
                        onDismiss()
                    },
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun CameraPermissionRequestContent(
    shouldShowRationale: Boolean,
    isPermanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onUseDemoPortrait: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .testTag("camera_permission_gate"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Camera Access",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(StudioElevated)
                    .testTag("close_camera_permission_dialog"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close camera permission prompt",
                    tint = TextPrimary,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = StudioInputSurface,
            border = BorderStroke(1.dp, StudioGlassBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(VioletContainer)
                        .border(1.5.dp, ElectricViolet, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPermanentlyDenied) Icons.Rounded.Settings else Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = CyanGlow,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Text(
                    text = when {
                        isPermanentlyDenied -> "Enable Camera in Settings"
                        shouldShowRationale -> "Camera Permission Needed for Face Scan"
                        else -> "Allow Camera for Live Face Scan"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = when {
                        isPermanentlyDenied ->
                            "Camera permission was disabled for TriSense AI. Open App Settings to allow Camera access, or continue with a Studio Demo Portrait."
                        shouldShowRationale ->
                            "TriSense AI uses your device camera only when you capture a frame to detect facial landmarks and expressions."
                        else ->
                            "Grant camera access to launch the live CameraX viewfinder with real-time ML Kit facial landmark tracking."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Button(
            onClick = if (isPermanentlyDenied) onOpenSettings else onRequestPermission,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .semantics(mergeDescendants = true) {}
                .testTag("grant_camera_permission_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricViolet,
                contentColor = Color.White,
            ),
        ) {
            Icon(
                imageVector = if (isPermanentlyDenied) Icons.Rounded.Settings else Icons.Rounded.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPermanentlyDenied) "Open App Settings" else "Allow Camera Access",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        OutlinedButton(
            onClick = onUseDemoPortrait,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("permission_fallback_demo_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CrispCyan.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanGlow),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = VioletGlow,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Use Studio Demo Portrait Instead",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun CameraXLivePreviewContent(
    liveEmotions: List<LiveFaceEmotionSample>,
    onLiveEmotionDetected: (CoreEmotion, Int, String) -> Unit,
    onClearLiveEmotions: () -> Unit,
    onBitmapCaptured: (Bitmap, FaceLandmarkSummary?) -> Unit,
    onUseDemoPortrait: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var canSwitchLens by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var detectedFace by remember { mutableStateOf<DetectedFaceOverlay?>(null) }

    val faceDetector = remember { FaceLandmarkAnalyzer.createLiveFaceDetector() }

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(
                CameraController.IMAGE_CAPTURE or CameraController.IMAGE_ANALYSIS
            )
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        }
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            controller = cameraController
        }
    }

    LaunchedEffect(Unit) {
        try {
            cameraController.setImageAnalysisAnalyzer(
                mainExecutor,
                MlKitAnalyzer(
                    listOf(faceDetector),
                    CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                    mainExecutor,
                ) { result ->
                    val faces = result.getValue(faceDetector).orEmpty()
                    val primary = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                    val overlay = primary?.let {
                        val extracted = FaceLandmarkAnalyzer.extractOverlay(it)
                        extracted.copy(summary = extracted.summary.copy(faceCount = faces.size))
                    }
                    detectedFace = overlay
                    if (overlay != null) {
                        val reading = overlay.liveEmotion
                        onLiveEmotionDetected(
                            reading.emotion,
                            reading.confidencePercent,
                            reading.cueDetail,
                        )
                    }
                }
            )
            cameraController.bindToLifecycle(lifecycleOwner)
            cameraController.initializationFuture.addListener(
                {
                    try {
                        val hasFront = cameraController.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                        val hasBack = cameraController.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                        canSwitchLens = hasFront && hasBack

                        when {
                            hasFront -> {
                                lensFacing = CameraSelector.LENS_FACING_FRONT
                                cameraController.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                            }
                            hasBack -> {
                                lensFacing = CameraSelector.LENS_FACING_BACK
                                cameraController.cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            else -> {
                                cameraError = "No camera hardware detected on this device. Use Studio Demo Portrait or upload a photo instead."
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "CameraX controller initialization failed", e)
                        cameraError = "Unable to initialize CameraX (${e.localizedMessage ?: "hardware unavailable"})."
                    }
                },
                mainExecutor
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start CameraX + ML Kit Analyzer", e)
            cameraError = "Unable to start CameraX preview (${e.localizedMessage ?: "hardware unavailable"})."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraController.clearImageAnalysisAnalyzer()
                cameraController.unbind()
            } catch (_: Exception) {
            }
            try {
                faceDetector.close()
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CameraX + ML Kit Face Scan",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "Live facial landmark tracking active on camera feed",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(StudioElevated)
                    .testTag("close_camerax_dialog"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close camera",
                    tint = TextPrimary,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(18.dp))
                .background(StudioCharcoal)
                .border(1.dp, StudioGlassBorder, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (cameraError == null) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )

                // Real-time ML Kit Face Bounding Box + Facial Landmark Nodes Overlay
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mlkit_landmark_overlay")
                ) {
                    val face = detectedFace
                    if (face != null) {
                        val rect = face.boundingBox
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(ElectricViolet, CrispCyan)),
                            topLeft = Offset(rect.left, rect.top),
                            size = Size(rect.width(), rect.height()),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx()),
                        )

                        // Connect key facial geometry (Eyes -> Nose -> Mouth)
                        val byType = face.landmarks.associateBy { it.type }
                        val pairs = listOf(
                            FaceLandmark.LEFT_EYE to FaceLandmark.RIGHT_EYE,
                            FaceLandmark.LEFT_EYE to FaceLandmark.NOSE_BASE,
                            FaceLandmark.RIGHT_EYE to FaceLandmark.NOSE_BASE,
                            FaceLandmark.NOSE_BASE to FaceLandmark.MOUTH_LEFT,
                            FaceLandmark.NOSE_BASE to FaceLandmark.MOUTH_RIGHT,
                            FaceLandmark.MOUTH_LEFT to FaceLandmark.MOUTH_BOTTOM,
                            FaceLandmark.MOUTH_RIGHT to FaceLandmark.MOUTH_BOTTOM,
                        )
                        pairs.forEach { (a, b) ->
                            val p1 = byType[a]
                            val p2 = byType[b]
                            if (p1 != null && p2 != null) {
                                drawLine(
                                    color = CyanGlow.copy(alpha = 0.55f),
                                    start = Offset(p1.x, p1.y),
                                    end = Offset(p2.x, p2.y),
                                    strokeWidth = 1.6.dp.toPx(),
                                )
                            }
                        }

                        // Draw luminous landmark dots
                        face.landmarks.forEach { point ->
                            drawCircle(
                                color = ElectricViolet.copy(alpha = 0.45f),
                                radius = 7.dp.toPx(),
                                center = Offset(point.x, point.y),
                            )
                            drawCircle(
                                color = CyanGlow,
                                radius = 3.5.dp.toPx(),
                                center = Offset(point.x, point.y),
                            )
                        }
                    } else {
                        // Neutral framing guide when no face is currently locked
                        val boxW = size.width * 0.62f
                        val boxH = size.height * 0.50f
                        val left = (size.width - boxW) / 2f
                        val top = (size.height - boxH) / 2.2f
                        drawRoundRect(
                            color = StudioGlassBorder.copy(alpha = 0.7f),
                            topLeft = Offset(left, top),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                // Live ML Kit Telemetry Pill at top-left
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .testTag("mlkit_live_status_badge"),
                    shape = RoundedCornerShape(10.dp),
                    color = StudioCharcoal.copy(alpha = 0.80f),
                    border = BorderStroke(
                        1.dp,
                        if (detectedFace != null) AlignedEmerald else StudioGlassBorder
                    ),
                ) {
                    val face = detectedFace
                    Text(
                        text = if (face != null) {
                            "FACE LOCKED • ${face.landmarks.size} LANDMARKS"
                        } else {
                            "ML KIT SCANNING..."
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (face != null) AlignedEmerald else CyanGlow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                // Bottom Overlay: Live Emotion Results List + Telemetry Strip
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiveEmotionFeedOverlay(
                        liveEmotions = liveEmotions,
                        onClear = onClearLiveEmotions,
                    )

                    detectedFace?.let { face ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = StudioCharcoal.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, CrispCyan.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "SMILE ${face.smilingPercent?.let { "$it%" } ?: "--"}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanGlow,
                                )
                                Text(
                                    text = "EYES ${face.summary.averageEyeOpenPercent?.let { "$it%" } ?: "--"}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VioletGlow,
                                )
                                Text(
                                    text = "TILT ${"%.0f".format(face.headTiltDegrees)}°",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }

                if (canSwitchLens) {
                    IconButton(
                        onClick = {
                            val nextLens = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                CameraSelector.LENS_FACING_BACK
                            } else {
                                CameraSelector.LENS_FACING_FRONT
                            }
                            lensFacing = nextLens
                            detectedFace = null
                            cameraController.cameraSelector = if (nextLens == CameraSelector.LENS_FACING_FRONT) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(StudioCharcoal.copy(alpha = 0.72f))
                            .testTag("switch_camera_lens_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch front or back camera",
                            tint = CyanGlow,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StudioStatusBanner(
                        message = cameraError ?: "Camera unavailable",
                        isError = true,
                    )
                    OutlinedButton(
                        onClick = {
                            onUseDemoPortrait()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CrispCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanGlow),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = VioletGlow,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Studio Demo Portrait")
                    }
                }
            }
        }

        if (cameraError == null) {
            Button(
                onClick = {
                    if (isCapturing) return@Button
                    isCapturing = true
                    val capturedLandmarks = detectedFace?.summary

                    cameraController.takePicture(
                        mainExecutor,
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                try {
                                    val rawBitmap = image.toBitmap()
                                    val corrected = rotateAndMirrorBitmap(
                                        source = rawBitmap,
                                        rotationDegrees = image.imageInfo.rotationDegrees,
                                        mirrorHorizontally = lensFacing == CameraSelector.LENS_FACING_FRONT,
                                    )
                                    onBitmapCaptured(corrected, capturedLandmarks)
                                    onDismiss()
                                } catch (e: Exception) {
                                    Log.e(TAG, "Error processing captured frame", e)
                                    cameraError = "Could not process captured frame. Please retry."
                                } finally {
                                    image.close()
                                    isCapturing = false
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                Log.e(TAG, "CameraX capture error", exception)
                                cameraError = "Capture failed: ${exception.localizedMessage ?: "try again"}"
                                isCapturing = false
                            }
                        }
                    )
                },
                enabled = !isCapturing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("camerax_shutter_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricViolet,
                    contentColor = Color.White,
                ),
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isCapturing) "Capturing Expression..." else "Capture Expression",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun LiveEmotionFeedOverlay(
    liveEmotions: List<LiveFaceEmotionSample>,
    onClear: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("camera_live_emotion_list"),
        shape = RoundedCornerShape(14.dp),
        color = StudioCharcoal.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "LIVE EMOTION RESULTS (${liveEmotions.size})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = VioletGlow,
                )
                if (liveEmotions.isNotEmpty()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("clear_live_emotions_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear live emotion list",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (liveEmotions.isEmpty()) {
                Text(
                    text = "Point camera at a face to stream live emotion readings...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 98.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(items = liveEmotions, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioElevated.copy(alpha = 0.62f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(item.emotion.accentColor)
                                )
                                Text(
                                    text = item.emotion.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = item.emotion.accentColor,
                                )
                                Text(
                                    text = item.cueDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${item.confidencePercent}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = item.timestampLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun rotateAndMirrorBitmap(
    source: Bitmap,
    rotationDegrees: Int,
    mirrorHorizontally: Boolean,
): Bitmap {
    if (rotationDegrees == 0 && !mirrorHorizontally) return source
    val matrix = Matrix().apply {
        if (rotationDegrees != 0) {
            postRotate(rotationDegrees.toFloat())
        }
        if (mirrorHorizontally) {
            postScale(-1f, 1f)
        }
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

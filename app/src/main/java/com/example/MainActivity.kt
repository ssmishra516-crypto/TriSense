package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.AnalysisUiState
import com.example.model.StudioTab
import com.example.ui.components.AnalyzingPulseCard
import com.example.ui.components.CameraXFaceCaptureDialog
import com.example.ui.components.ModeTabSwitcher
import com.example.ui.components.StudioStatusBanner
import com.example.ui.components.TriSenseStudioHeader
import com.example.ui.screens.LiveScanSection
import com.example.ui.screens.ResultDashboardSection
import com.example.ui.screens.VideoLabSection
import com.example.ui.theme.CrispCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StudioCharcoal
import com.example.ui.theme.TriSenseTheme
import com.example.viewmodel.TriSenseViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setContent {
            TriSenseTheme {
                TriSenseApp()
            }
        }
    }
}

@Composable
fun TriSenseApp(
    viewModel: TriSenseViewModel = viewModel(),
) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val liveInput by viewModel.liveInput.collectAsStateWithLifecycle()
    val liveAnalysisState by viewModel.liveAnalysisState.collectAsStateWithLifecycle()
    val videoInput by viewModel.videoInput.collectAsStateWithLifecycle()
    val videoAnalysisState by viewModel.videoAnalysisState.collectAsStateWithLifecycle()
    val resetTimer by viewModel.resetTimer.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val liveCameraEmotions by viewModel.liveCameraEmotions.collectAsStateWithLifecycle()

    val scrollState = rememberScrollState()
    var showCameraXDialog by remember { mutableStateOf(false) }

    // Support intuitive Back navigation from Video Lab back to Live Scan
    BackHandler(enabled = selectedTab == StudioTab.VIDEO_LAB) {
        viewModel.selectTab(StudioTab.LIVE_SCAN)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceRecording()
        } else {
            viewModel.onMicPermissionDenied()
        }
    }

    // Zero-permission Photo Picker for Face Photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onFacePhotoSelected(uri, "Uploaded Gallery Photo")
        }
    }

    // Zero-permission SAF Document Picker for Audio Clips
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onAudioFileSelected(uri)
        }
    }

    // Zero-permission Photo Picker for Video Clips
    val videoGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onVideoSelected(uri)
        }
    }

    // Zero-permission SAF Document Picker for Video Files
    val videoFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onVideoSelected(uri)
        }
    }

    val activeAnalysisState = if (selectedTab == StudioTab.LIVE_SCAN) {
        liveAnalysisState
    } else {
        videoAnalysisState
    }

    // Smoothly bring results into view when analysis succeeds
    LaunchedEffect(activeAnalysisState) {
        if (activeAnalysisState is AnalysisUiState.Success) {
            scrollState.animateScrollTo((scrollState.maxValue * 0.55f).toInt())
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = StudioCharcoal,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ElectricViolet.copy(alpha = 0.08f),
                            StudioCharcoal,
                            CrispCyan.copy(alpha = 0.05f),
                        )
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TriSenseStudioHeader(
                    onResetClick = { viewModel.resetCurrentSession() }
                )

                ModeTabSwitcher(
                    selectedTab = selectedTab,
                    onSelectTab = { viewModel.selectTab(it) }
                )

                if (selectedTab == StudioTab.LIVE_SCAN) {
                    LiveScanSection(
                        input = liveInput,
                        isAnalyzing = liveAnalysisState is AnalysisUiState.Analyzing,
                        onCapturePhotoClick = {
                            showCameraXDialog = true
                        },
                        onUploadPhotoClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onLoadDemoFaceClick = { viewModel.loadDemoFaceSample() },
                        onClearFaceClick = { viewModel.clearFacePhoto() },
                        onRecordVoiceClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                viewModel.startVoiceRecording()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onStopRecordingClick = { viewModel.stopVoiceRecording() },
                        onUploadAudioClick = {
                            audioPickerLauncher.launch(arrayOf("audio/*"))
                        },
                        onTogglePlaybackClick = { viewModel.toggleVoicePlayback() },
                        onSelectDemoVoiceClick = { viewModel.selectDemoVoicePreset(it) },
                        onClearVoiceClick = { viewModel.clearVoiceInput() },
                        onThoughtTextChange = { viewModel.updateThoughtText(it) },
                        onAnalyzeFuseClick = { viewModel.analyzeLiveTriSense() },
                        onTryFullDemoClick = { viewModel.loadFullTriSenseDemoAndAnalyze() },
                        onDismissBanner = { viewModel.dismissLiveBanner() },
                    )
                } else {
                    val segments = (videoAnalysisState as? AnalysisUiState.Success)
                        ?.result
                        ?.timelineSegments
                        .orEmpty()

                    VideoLabSection(
                        input = videoInput,
                        isAnalyzing = videoAnalysisState is AnalysisUiState.Analyzing,
                        timelineSegments = segments,
                        onPickVideoGalleryClick = {
                            videoGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onBrowseVideoFileClick = {
                            videoFileLauncher.launch(arrayOf("video/*"))
                        },
                        onLoadDemoVideoClick = { viewModel.loadDemoVideoScenario(autoAnalyze = false) },
                        onClearVideoClick = { viewModel.clearVideoSelection() },
                        onAnalyzeVideoClick = { viewModel.analyzeVideoLab() },
                        onSelectTimelineSegment = { idx, ms ->
                            viewModel.selectTimelineSegment(idx, ms)
                        },
                        onDismissBanner = { viewModel.dismissVideoBanner() },
                    )
                }

                // Analysis Status / Error / Complete Result Dashboard
                when (val state = activeAnalysisState) {
                    is AnalysisUiState.Idle -> Unit
                    is AnalysisUiState.Analyzing -> {
                        AnalyzingPulseCard(stageMessage = state.stageMessage)
                    }
                    is AnalysisUiState.Error -> {
                        StudioStatusBanner(
                            message = state.message,
                            isError = true,
                        )
                    }
                    is AnalysisUiState.Success -> {
                        AnimatedVisibility(visible = true) {
                            ResultDashboardSection(
                                result = state.result,
                                resetTimer = resetTimer,
                                exportState = exportState,
                                onToggleResetTimer = { viewModel.toggleResetTimer() },
                                onResetSmartTimer = { viewModel.resetSmartTimer() },
                                onExportReportClick = {
                                    viewModel.exportPracticalReport(state.result)
                                },
                                onShareReportClick = {
                                    exportState.shareUri?.let { uri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(
                                                Intent.EXTRA_SUBJECT,
                                                "TriSense AI Practical Report — ${state.result.overallMood}"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share TriSense Practical Report")
                                        )
                                    }
                                },
                                onDismissPreviewDialog = { viewModel.clearExportPreview() },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCameraXDialog) {
        CameraXFaceCaptureDialog(
            liveEmotions = liveCameraEmotions,
            onLiveEmotionDetected = { emotion, confidence, cue ->
                viewModel.recordLiveCameraEmotion(emotion, confidence, cue)
            },
            onClearLiveEmotions = {
                viewModel.clearLiveCameraEmotions()
            },
            onBitmapCaptured = { bitmap, landmarks ->
                viewModel.onFaceBitmapCaptured(bitmap, "CameraX + ML Kit Face Scan", landmarks)
            },
            onUseDemoPortrait = {
                viewModel.loadDemoFaceSample(
                    reasonBanner = "Loaded Studio Demo Portrait for Face Scan."
                )
            },
            onPermissionDenied = {
                viewModel.onCameraPermissionDenied()
            },
            onDismiss = {
                showCameraXDialog = false
                viewModel.clearLiveCameraEmotions()
            },
        )
    }
}

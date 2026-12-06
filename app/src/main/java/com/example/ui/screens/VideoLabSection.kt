package com.example.ui.screens

import android.media.MediaPlayer
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.media.MediaUtils
import com.example.model.TimelineSegment
import com.example.model.VideoLabInputState
import com.example.ui.components.GlassStudioCard
import com.example.ui.components.ModuleOptionHeader
import com.example.ui.components.StudioStatusBanner
import com.example.ui.theme.CrispCyan
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioCharcoal
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioGlassBorder
import com.example.ui.theme.StudioInputSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow
import kotlinx.coroutines.delay

@Composable
fun VideoLabSection(
    input: VideoLabInputState,
    isAnalyzing: Boolean,
    timelineSegments: List<TimelineSegment>,
    onPickVideoGalleryClick: () -> Unit,
    onBrowseVideoFileClick: () -> Unit,
    onLoadDemoVideoClick: () -> Unit,
    onClearVideoClick: () -> Unit,
    onAnalyzeVideoClick: () -> Unit,
    onSelectTimelineSegment: (Int, Long) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!input.statusBanner.isNullOrBlank()) {
            StudioStatusBanner(
                message = input.statusBanner,
                isError = false,
                onDismiss = onDismissBanner,
            )
        }

        // 1. Upload Video Card + Embedded Player
        GlassStudioCard(
            accentBorder = if (input.isReady) CrispCyan else null,
        ) {
            ModuleOptionHeader(
                icon = Icons.Rounded.MovieFilter,
                title = stringResource(R.string.video_upload_title),
                description = stringResource(R.string.video_upload_desc),
                accentColor = CrispCyan,
                trailing = {
                    if (input.isReady) {
                        SignalReadyBadge(text = "LOADED")
                    }
                }
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (input.videoUri != null) {
                EmbeddedVideoPlayerCard(
                    uri = input.videoUri,
                    title = input.videoTitle ?: "Studio Video Clip",
                    fallbackDurationMs = input.durationMs,
                    seekTriggerMs = input.activeSeekMs,
                    onClear = onClearVideoClick,
                )
                Spacer(modifier = Modifier.height(12.dp))
            } else if (input.isDemoVideoLoaded) {
                DemoVideoPreviewCard(
                    input = input,
                    onClear = onClearVideoClick,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPickVideoGalleryClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pick_video_gallery_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrispCyan,
                        contentColor = Color(0xFF041C24),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pick Video",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = onBrowseVideoFileClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("browse_video_file_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VioletGlow),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Browse Files",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLoadDemoVideoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("demo_video_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StudioGlassBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = CyanGlow,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.video_demo_title)} — ${stringResource(R.string.video_demo_desc)}",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 2. Analyze Video Timeline CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    brush = if (!isAnalyzing) {
                        Brush.horizontalGradient(listOf(CrispCyan, ElectricViolet))
                    } else {
                        Brush.horizontalGradient(
                            listOf(CrispCyan.copy(alpha = 0.45f), ElectricViolet.copy(alpha = 0.45f))
                        )
                    }
                )
                .clickable(enabled = !isAnalyzing, onClick = onAnalyzeVideoClick)
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .testTag("analyze_video_button"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAnalyzing) "Analyzing Video Timeline..." else stringResource(R.string.video_analyze_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.video_analyze_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioCharcoal.copy(alpha = 0.42f),
                ) {
                    Text(
                        text = if (input.isReady) MediaUtils.formatMillis(input.durationMs.coerceAtLeast(16_000L)) else "NO CLIP",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // 3. Timestamp Emotion Timeline Module (shown once video analysis completes)
        if (timelineSegments.isNotEmpty()) {
            TimestampEmotionTimelineCard(
                segments = timelineSegments,
                selectedIndex = input.selectedSegmentIndex,
                hasPlayableVideo = input.videoUri != null,
                onSelectSegment = onSelectTimelineSegment,
            )
        }
    }
}

@Composable
private fun EmbeddedVideoPlayerCard(
    uri: android.net.Uri,
    title: String,
    fallbackDurationMs: Long,
    seekTriggerMs: Long?,
    onClear: () -> Unit,
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var totalDurationMs by remember(uri) { mutableLongStateOf(fallbackDurationMs.coerceAtLeast(1000L)) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            videoViewRef?.let { vv ->
                try {
                    currentPosMs = vv.currentPosition.toLong()
                    if (!vv.isPlaying) {
                        isPlaying = false
                    }
                } catch (_: Exception) {
                }
            }
            delay(250L)
        }
    }

    LaunchedEffect(seekTriggerMs) {
        if (seekTriggerMs != null) {
            videoViewRef?.let { vv ->
                try {
                    vv.seekTo(seekTriggerMs.toInt())
                    currentPosMs = seekTriggerMs
                    if (!vv.isPlaying) {
                        vv.start()
                        isPlaying = true
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    DisposableEffect(uri) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {
            }
            mediaPlayerRef = null
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StudioInputSurface,
        border = BorderStroke(1.dp, CrispCyan.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(uri)
                            setOnPreparedListener { mp ->
                                mediaPlayerRef = mp
                                mp.isLooping = false
                                totalDurationMs = mp.duration.toLong().coerceAtLeast(1000L)
                                seekTo(100)
                            }
                            setOnCompletionListener {
                                isPlaying = false
                                currentPosMs = totalDurationMs
                            }
                            videoViewRef = this
                        }
                    },
                    update = { view ->
                        videoViewRef = view
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(StudioCharcoal.copy(alpha = 0.78f))
                        .testTag("clear_video_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove video",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(
                            onClick = {
                                videoViewRef?.let { vv ->
                                    if (vv.isPlaying) {
                                        vv.pause()
                                        isPlaying = false
                                    } else {
                                        vv.start()
                                        isPlaying = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CrispCyan.copy(alpha = 0.22f))
                                .testTag("video_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause video" else "Play video",
                                tint = CyanGlow,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${MediaUtils.formatMillis(currentPosMs)} / ${MediaUtils.formatMillis(totalDurationMs)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = CyanGlow,
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            isMuted = !isMuted
                            val vol = if (isMuted) 0f else 1f
                            try {
                                mediaPlayerRef?.setVolume(vol, vol)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute video" else "Mute video",
                            tint = TextSecondary,
                        )
                    }
                }

                Slider(
                    value = currentPosMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                    onValueChange = { pos ->
                        currentPosMs = pos.toLong()
                        try {
                            videoViewRef?.seekTo(pos.toInt())
                        } catch (_: Exception) {
                        }
                    },
                    valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1000f),
                    colors = SliderDefaults.colors(
                        thumbColor = CyanGlow,
                        activeTrackColor = ElectricViolet,
                        inactiveTrackColor = StudioElevated,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DemoVideoPreviewCard(
    input: VideoLabInputState,
    onClear: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StudioInputSurface,
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(StudioCharcoal),
            ) {
                input.demoPreviewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Demo video clip preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, StudioCharcoal.copy(alpha = 0.85f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VioletContainer.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, ElectricViolet),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "DEMO CLIP PREVIEW • 0:16",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletGlow,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(StudioCharcoal.copy(alpha = 0.8f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear demo clip",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = input.videoTitle ?: "Studio_Vlog_Take04_Demo.mp4",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Active marker: ${MediaUtils.formatMillis(input.activeSeekMs ?: 0L)} / 0:16 • Tap timeline segments below to jump markers",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanGlow,
                    )
                }
            }
        }
    }
}

@Composable
fun TimestampEmotionTimelineCard(
    segments: List<TimelineSegment>,
    selectedIndex: Int?,
    hasPlayableVideo: Boolean,
    onSelectSegment: (Int, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassStudioCard(
        modifier = modifier.testTag("timestamp_timeline_card"),
        accentBorder = CrispCyan,
    ) {
        ModuleOptionHeader(
            icon = Icons.Rounded.Schedule,
            title = stringResource(R.string.video_timeline_title),
            description = stringResource(R.string.video_timeline_desc),
            accentColor = CyanGlow,
        )
        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            segments.forEachIndexed { idx, seg ->
                val isSelected = selectedIndex == idx
                val emoColor = seg.dominantEmotion.accentColor

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectSegment(idx, seg.startMs) }
                        .testTag("timeline_segment_$idx"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) CyanContainer.copy(alpha = 0.65f) else StudioElevated.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) CyanGlow else StudioGlassBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(13.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(emoColor)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StudioCharcoal,
                                ) {
                                    Text(
                                        text = "${seg.startLabel}–${seg.endLabel}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyanGlow,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = emoColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, emoColor.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = "${seg.dominantEmotion.label} • ${seg.intensityPercent}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = emoColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = seg.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TimelineCuePill(
                                icon = Icons.Rounded.Visibility,
                                label = seg.visualCue,
                                tint = VioletGlow,
                                modifier = Modifier.weight(1f),
                            )
                            TimelineCuePill(
                                icon = Icons.Rounded.GraphicEq,
                                label = seg.audioCue,
                                tint = CyanGlow,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (hasPlayableVideo) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isSelected) "Playing from ${seg.startLabel}" else "Tap to jump video to ${seg.startLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) CyanGlow else TextMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineCuePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = StudioCharcoal.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.model.DEMO_VOICE_PRESETS
import com.example.model.DemoVoicePreset
import com.example.model.LiveScanInputState
import com.example.model.THOUGHT_SAMPLE_PROMPTS
import com.example.ui.components.GlassStudioCard
import com.example.ui.components.ModuleOptionHeader
import com.example.ui.components.StudioStatusBanner
import com.example.ui.theme.AlignedEmerald
import com.example.ui.theme.CrispCyan
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioCharcoal
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioErrorRed
import com.example.ui.theme.StudioGlassBorder
import com.example.ui.theme.StudioInputSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveScanSection(
    input: LiveScanInputState,
    isAnalyzing: Boolean,
    onCapturePhotoClick: () -> Unit,
    onUploadPhotoClick: () -> Unit,
    onLoadDemoFaceClick: () -> Unit,
    onClearFaceClick: () -> Unit,
    onRecordVoiceClick: () -> Unit,
    onStopRecordingClick: () -> Unit,
    onUploadAudioClick: () -> Unit,
    onTogglePlaybackClick: () -> Unit,
    onSelectDemoVoiceClick: (DemoVoicePreset) -> Unit,
    onClearVoiceClick: () -> Unit,
    onThoughtTextChange: (String) -> Unit,
    onAnalyzeFuseClick: () -> Unit,
    onTryFullDemoClick: () -> Unit,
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

        // Quick Start Demo Strip when no inputs loaded yet
        AnimatedVisibility(visible = !input.hasAnyInput && !isAnalyzing) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(ElectricViolet.copy(alpha = 0.45f), CrispCyan.copy(alpha = 0.45f))
                        ),
                        shape = RoundedCornerShape(18.dp),
                    )
                    .clickable(onClick = onTryFullDemoClick)
                    .testTag("try_full_demo_button"),
                color = VioletContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CyanGlow,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.action_try_full_demo),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = stringResource(R.string.action_try_full_demo_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CrispCyan.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanGlow,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // 1. FACE SCAN CARD
        GlassStudioCard(
            accentBorder = if (input.hasFace) CrispCyan else null,
        ) {
            ModuleOptionHeader(
                icon = Icons.Rounded.FaceRetouchingNatural,
                title = stringResource(R.string.input_face_title),
                description = stringResource(R.string.input_face_desc),
                accentColor = ElectricViolet,
                trailing = {
                    if (input.hasFace) {
                        SignalReadyBadge(text = "READY")
                    }
                }
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (input.faceBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, CrispCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Image(
                        bitmap = input.faceBitmap.asImageBitmap(),
                        contentDescription = "Selected face scan image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, StudioCharcoal.copy(alpha = 0.88f))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = input.faceSourceLabel ?: "Face photo ready",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                        )
                    }
                    IconButton(
                        onClick = onClearFaceClick,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(StudioCharcoal.copy(alpha = 0.78f))
                            .testTag("clear_face_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove face photo",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                input.faceLandmarks?.let { lm ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("face_landmarks_summary"),
                        shape = RoundedCornerShape(12.dp),
                        color = CyanContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, CrispCyan.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "ML KIT • ${lm.detectedLandmarks.size} LANDMARKS",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanGlow,
                                )
                                val smileText = lm.smilingPercent?.let { "Smile $it%" } ?: ""
                                val eyesText = lm.averageEyeOpenPercent?.let { "Eyes $it%" } ?: ""
                                val metrics = listOf(smileText, eyesText).filter { it.isNotEmpty() }.joinToString(" • ")
                                if (metrics.isNotEmpty()) {
                                    Text(
                                        text = metrics,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = TextPrimary,
                                    )
                                }
                            }
                            if (lm.detectedLandmarks.isNotEmpty()) {
                                Text(
                                    text = lm.detectedLandmarks.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onCapturePhotoClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("capture_face_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricViolet,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_capture_photo),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onUploadPhotoClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("upload_face_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrispCyan.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanGlow),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_upload_photo),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLoadDemoFaceClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("demo_face_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StudioGlassBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = VioletGlow,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Use Studio Demo Portrait (No camera needed)",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        // 2. VOICE PULSE CARD
        GlassStudioCard(
            accentBorder = if (input.hasVoice || input.isRecording) CrispCyan else null,
        ) {
            ModuleOptionHeader(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.input_voice_title),
                description = stringResource(R.string.input_voice_desc),
                accentColor = CrispCyan,
                trailing = {
                    if (input.isRecording) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioErrorRed.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, StudioErrorRed),
                        ) {
                            Text(
                                text = "REC ${"%.1f".format(input.recordingRemainingSec)}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFCA5A5),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    } else if (input.hasVoice) {
                        SignalReadyBadge(text = "READY")
                    }
                }
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Live 5-second Recording Waveform Box
            if (input.isRecording) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = StudioInputSurface,
                    border = BorderStroke(1.dp, StudioErrorRed.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            input.liveAmplitudes.forEachIndexed { idx, amp ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(amp.coerceIn(0.12f, 1f))
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (idx % 2 == 0) CrispCyan else ElectricViolet
                                        )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Speak naturally — auto-stops in ${"%.1f".format(input.recordingRemainingSec)}s",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = CyanGlow,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            } else if (input.hasVoice) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CyanContainer.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, CrispCyan.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (input.voiceFilePath != null) {
                            IconButton(
                                onClick = onTogglePlaybackClick,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CrispCyan.copy(alpha = 0.22f))
                                    .testTag("play_voice_button"),
                            ) {
                                Icon(
                                    imageVector = if (input.isPlayingVoice) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (input.isPlayingVoice) "Stop audio preview" else "Play audio preview",
                                    tint = CyanGlow,
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(VioletContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = VioletGlow,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = input.voiceLabel ?: "Voice clip ready",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = input.selectedDemoVoice?.subtitle
                                    ?: "Acoustic pitch, pace & tone queued for AI fusion",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                            )
                        }
                        IconButton(
                            onClick = onClearVoiceClick,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("clear_voice_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear voice clip",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = if (input.isRecording) onStopRecordingClick else onRecordVoiceClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("record_voice_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (input.isRecording) StudioErrorRed else CrispCyan,
                        contentColor = if (input.isRecording) Color.White else Color(0xFF041C24),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = if (input.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (input.isRecording) {
                            stringResource(R.string.action_stop_recording)
                        } else {
                            stringResource(R.string.action_record_voice)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onUploadAudioClick,
                    enabled = !input.isRecording,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("upload_audio_button"),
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
                        text = stringResource(R.string.action_upload_audio),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Fallback Demo Voice Cues (if mic unavailable):",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DEMO_VOICE_PRESETS.forEach { preset ->
                    val selected = input.selectedDemoVoice?.id == preset.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectDemoVoiceClick(preset) }
                            .testTag("demo_voice_${preset.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) VioletContainer else StudioElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ElectricViolet else StudioGlassBorder
                        ),
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) TextPrimary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // 3. THOUGHT BOX CARD
        GlassStudioCard(
            accentBorder = if (input.hasText) ElectricViolet else null,
        ) {
            ModuleOptionHeader(
                icon = Icons.Rounded.EditNote,
                title = stringResource(R.string.input_text_title),
                description = stringResource(R.string.input_text_desc),
                accentColor = VioletGlow,
                trailing = {
                    if (input.hasText) {
                        SignalReadyBadge(text = "READY")
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = input.thoughtText,
                onValueChange = onThoughtTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 104.dp)
                    .testTag("thought_box_input"),
                placeholder = {
                    Text(
                        text = "Type how your shoot, study session, or project is going...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioInputSurface,
                    unfocusedContainerColor = StudioInputSurface,
                    focusedBorderColor = ElectricViolet,
                    unfocusedBorderColor = StudioGlassBorder,
                    cursorColor = CrispCyan,
                ),
                maxLines = 5,
                trailingIcon = if (input.thoughtText.isNotEmpty()) {
                    {
                        IconButton(onClick = { onThoughtTextChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear text",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else null,
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Quick sample prompts:",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                THOUGHT_SAMPLE_PROMPTS.forEachIndexed { idx, prompt ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onThoughtTextChange(prompt) }
                            .testTag("sample_prompt_$idx"),
                        shape = RoundedCornerShape(12.dp),
                        color = StudioElevated,
                        border = BorderStroke(1.dp, StudioGlassBorder),
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // 4. ANALYZE & FUSE PRIMARY CTA
        val activeCount = input.activeModalities.size
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    brush = if (!isAnalyzing) {
                        Brush.horizontalGradient(listOf(ElectricViolet, CrispCyan))
                    } else {
                        Brush.horizontalGradient(
                            listOf(ElectricViolet.copy(alpha = 0.45f), CrispCyan.copy(alpha = 0.45f))
                        )
                    }
                )
                .clickable(enabled = !isAnalyzing, onClick = onAnalyzeFuseClick)
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .testTag("analyze_fuse_button"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAnalyzing) "Analyzing & Fusing..." else stringResource(R.string.action_analyze_fuse_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.action_analyze_fuse_desc),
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
                        text = if (activeCount == 0) "0 INPUTS" else "$activeCount/3 ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SignalReadyBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AlignedEmerald.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, AlignedEmerald.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = AlignedEmerald,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = AlignedEmerald,
            )
        }
    }
}

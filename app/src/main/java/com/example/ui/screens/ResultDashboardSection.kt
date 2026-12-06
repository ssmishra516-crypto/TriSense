package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ExportUiState
import com.example.model.ResetTimerState
import com.example.model.TriSenseAnalysisResult
import com.example.ui.components.GlassStudioCard
import com.example.ui.components.ModuleOptionHeader
import com.example.ui.components.StudioStatusBanner
import com.example.ui.theme.AlignedEmerald
import com.example.ui.theme.AlignedEmeraldBg
import com.example.ui.theme.CrispCyan
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MismatchAlertBg
import com.example.ui.theme.MismatchAmber
import com.example.ui.theme.MismatchRose
import com.example.ui.theme.StudioCharcoal
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioGlassBorder
import com.example.ui.theme.StudioInputSurface
import com.example.ui.theme.StudioSlate
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletGlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultDashboardSection(
    result: TriSenseAnalysisResult,
    resetTimer: ResetTimerState,
    exportState: ExportUiState,
    onToggleResetTimer: () -> Unit,
    onResetSmartTimer: () -> Unit,
    onExportReportClick: () -> Unit,
    onShareReportClick: () -> Unit,
    onDismissPreviewDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("result_dashboard"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. TRI-MODAL FUSION SCORE MODULE
        GlassStudioCard(
            accentBorder = ElectricViolet,
        ) {
            ModuleOptionHeader(
                icon = Icons.Rounded.Hub,
                title = stringResource(R.string.result_fusion_title),
                description = stringResource(R.string.result_fusion_desc),
                accentColor = VioletGlow,
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioElevated,
                        border = BorderStroke(1.dp, StudioGlassBorder),
                    ) {
                        Text(
                            text = "#${result.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FusionConfidenceGauge(
                    confidence = result.fusionConfidence,
                    accentColor = result.dominantEmotion.accentColor,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = result.overallMood,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = result.dominantEmotion.accentColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, result.dominantEmotion.accentColor.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "DOMINANT: ${result.dominantEmotion.label.uppercase()}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = result.dominantEmotion.accentColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        result.modalitiesAnalyzed.forEach { mod ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StudioElevated,
                            ) {
                                Text(
                                    text = mod,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanGlow,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = result.studioInsight,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            // Vocal Cue Metrics sub-card when voice or video audio was analyzed
            result.vocalMetrics?.let { vocal ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = StudioInputSurface,
                    border = BorderStroke(1.dp, CrispCyan.copy(alpha = 0.32f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = CyanGlow,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Voice Pulse Telemetry • ${vocal.toneSummary}",
                                style = MaterialTheme.typography.titleSmall,
                                color = CyanGlow,
                            )
                        }
                        VocalCueLine(label = "Pitch & Energy", value = vocal.pitchEnergy)
                        VocalCueLine(label = "Speaking Pace", value = vocal.speakingPace)
                        VocalCueLine(label = "Confidence / Tension", value = vocal.stressConfidence)
                    }
                }
            }
        }

        // 2. EMOTION BREAKDOWN CHART MODULE
        GlassStudioCard {
            ModuleOptionHeader(
                icon = Icons.Rounded.BarChart,
                title = stringResource(R.string.result_breakdown_title),
                description = stringResource(R.string.result_breakdown_desc),
                accentColor = CrispCyan,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                result.emotionBreakdown.forEachIndexed { index, item ->
                    val animatedFraction by animateFloatAsState(
                        targetValue = (item.percentage / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 650 + index * 60),
                        label = "bar_${item.emotion.name}",
                    )
                    val isTop = index == 0

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(item.emotion.accentColor)
                                )
                                Text(
                                    text = item.emotion.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isTop) TextPrimary else TextSecondary,
                                    fontWeight = if (isTop) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                            Text(
                                text = "${item.percentage}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTop) item.emotion.accentColor else TextPrimary,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedFraction.coerceAtLeast(0.02f))
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                item.emotion.accentColor.copy(alpha = 0.72f),
                                                item.emotion.accentColor,
                                            )
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }

        // 3. MASKED EMOTION ALERT MODULE
        val masked = result.maskedEmotion
        val alertAccent = if (masked.isMismatch) MismatchAmber else AlignedEmerald
        val alertBg = if (masked.isMismatch) MismatchAlertBg else AlignedEmeraldBg

        GlassStudioCard(
            accentBorder = alertAccent,
            containerColor = alertBg,
            modifier = Modifier.testTag("masked_emotion_card"),
        ) {
            ModuleOptionHeader(
                icon = if (masked.isMismatch) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                title = stringResource(R.string.result_masked_title),
                description = stringResource(R.string.result_masked_desc),
                accentColor = alertAccent,
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = alertAccent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, alertAccent),
                    ) {
                        Text(
                            text = if (masked.isMismatch) "MISMATCH" else "ALIGNED",
                            style = MaterialTheme.typography.labelSmall,
                            color = alertAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = masked.headline,
                style = MaterialTheme.typography.titleMedium,
                color = if (masked.isMismatch) MismatchRose else AlignedEmerald,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = masked.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalCompareRow(label = "Face", value = masked.faceSignal)
                SignalCompareRow(label = "Voice", value = masked.voiceSignal)
                SignalCompareRow(label = "Text", value = masked.textSignal)
            }
        }

        // 4. SMART ACTION CARD (INTERACTIVE 30-SECOND RESET TIMER)
        val reset = result.smartReset
        val cues = reset.phaseCues.ifEmpty { listOf("Inhale slowly", "Hold steady", "Exhale cleanly") }
        val elapsedSec = (resetTimer.totalSeconds - resetTimer.remainingSeconds).coerceAtLeast(0)
        val activeCueIndex = ((elapsedSec / 4) % cues.size).coerceIn(0, cues.lastIndex)
        val timerProgress by animateFloatAsState(
            targetValue = if (resetTimer.totalSeconds > 0) {
                resetTimer.remainingSeconds.toFloat() / resetTimer.totalSeconds.toFloat()
            } else 0f,
            animationSpec = tween(durationMillis = 350),
            label = "resetTimerProgress",
        )

        GlassStudioCard(
            accentBorder = CrispCyan,
            modifier = Modifier.testTag("smart_action_card"),
        ) {
            ModuleOptionHeader(
                icon = Icons.Rounded.Bolt,
                title = stringResource(R.string.result_action_title),
                description = stringResource(R.string.result_action_desc),
                accentColor = CyanGlow,
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyanContainer,
                    ) {
                        Text(
                            text = reset.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = reset.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = reset.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = StudioInputSurface,
                border = BorderStroke(
                    1.dp,
                    if (resetTimer.isCompleted) AlignedEmerald.copy(alpha = 0.6f)
                    else ElectricViolet.copy(alpha = 0.45f)
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier.size(68.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(68.dp)) {
                            val strokeW = 7.dp.toPx()
                            val inset = strokeW / 2f
                            drawArc(
                                color = StudioElevated,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokeW, size.height - strokeW),
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        if (resetTimer.isCompleted) AlignedEmerald else ElectricViolet,
                                        if (resetTimer.isCompleted) AlignedEmerald else CrispCyan,
                                    )
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * timerProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokeW, size.height - strokeW),
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = if (resetTimer.isCompleted) "DONE" else "${resetTimer.remainingSeconds}s",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (resetTimer.isCompleted) AlignedEmerald else TextPrimary,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = when {
                                resetTimer.isCompleted -> "Quick Reset Complete!"
                                resetTimer.isRunning -> cues[activeCueIndex]
                                else -> "Ready: ${cues.first()}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (resetTimer.isCompleted) AlignedEmerald else CyanGlow,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onToggleResetTimer,
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("reset_timer_toggle_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (resetTimer.isRunning) VioletContainer else ElectricViolet,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = if (resetTimer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        resetTimer.isRunning -> "Pause"
                                        resetTimer.isCompleted -> "Run Again"
                                        else -> "Start ${resetTimer.totalSeconds}s"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }

                            IconButton(
                                onClick = onResetSmartTimer,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioElevated)
                                    .testTag("reset_timer_restart_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = "Restart reset timer",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. SAVE PRACTICAL REPORT MODULE
        GlassStudioCard(
            accentBorder = VioletGlow,
            modifier = Modifier.testTag("save_practical_report_card"),
        ) {
            ModuleOptionHeader(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.result_export_title),
                description = stringResource(R.string.result_export_desc),
                accentColor = ElectricViolet,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                result.keyTakeaways.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            if (!exportState.savedMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlignedEmeraldBg,
                    border = BorderStroke(1.dp, AlignedEmerald.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AlignedEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = exportState.savedMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }
                }
            }

            if (!exportState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                StudioStatusBanner(message = exportState.errorMessage, isError = true)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onExportReportClick,
                    enabled = !exportState.isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("export_report_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricViolet,
                        contentColor = Color.White,
                    ),
                ) {
                    if (exportState.isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (exportState.isExporting) "Generating..." else "Export Summary Card",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                if (exportState.shareUri != null) {
                    OutlinedButton(
                        onClick = onShareReportClick,
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("share_report_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CrispCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanGlow),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share summary card",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }

    // Exported PNG Summary Card Preview Modal
    exportState.previewBitmap?.let { bmp ->
        Dialog(
            onDismissRequest = onDismissPreviewDialog,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 24.dp),
                shape = RoundedCornerShape(24.dp),
                color = StudioSlate,
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Practical Report Card Ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = exportState.savedMessage ?: "PNG summary generated",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlignedEmerald,
                            )
                        }
                        IconButton(onClick = onDismissPreviewDialog) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close report preview",
                                tint = TextSecondary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 460.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, StudioGlassBorder, RoundedCornerShape(16.dp))
                            .verticalScroll(rememberScrollState())
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Generated TriSense AI Practical Report Card",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismissPreviewDialog,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, StudioGlassBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        ) {
                            Text("Done")
                        }
                        Button(
                            onClick = onShareReportClick,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrispCyan,
                                contentColor = Color(0xFF041C24),
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share PNG", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FusionConfidenceGauge(
    confidence: Int,
    accentColor: Color,
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (confidence / 100f).coerceIn(0f, 1f) * 280f,
        animationSpec = tween(durationMillis = 850),
        label = "fusionGauge",
    )

    Box(
        modifier = Modifier.size(104.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val strokeW = 10.dp.toPx()
            val inset = strokeW / 2f
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            drawArc(
                color = StudioElevated,
                startAngle = 130f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(ElectricViolet, accentColor, CrispCyan)),
                startAngle = 130f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$confidence%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "FUSION",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun VocalCueLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SignalCompareRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioCharcoal.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label.uppercase(),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CyanGlow,
            modifier = Modifier.width(50.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}

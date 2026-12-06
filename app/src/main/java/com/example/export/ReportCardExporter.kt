package com.example.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.TriSenseAnalysisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReportCardExporter {

    data class ExportedReport(
        val bitmap: Bitmap,
        val shareUri: Uri,
        val savedGalleryLabel: String,
    )

    suspend fun generateAndExport(
        context: Context,
        result: TriSenseAnalysisResult,
    ): Result<ExportedReport> = withContext(Dispatchers.IO) {
        try {
            val bitmap = renderReportCardBitmap(result)

            // 1. Always write shareable PNG into cacheDir/reports/ for FileProvider Share Sheet
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val fileName = "TriSense_Report_${result.id}.png"
            val cacheFile = File(reportsDir, fileName)
            FileOutputStream(cacheFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            // 2. Save into device Pictures/TriSenseAI via MediaStore (zero storage permissions on Android 10+)
            val galleryLabel = saveToPicturesGallery(context, bitmap, fileName)
                ?: "Saved ready to share ($fileName)"

            Result.success(
                ExportedReport(
                    bitmap = bitmap,
                    shareUri = shareUri,
                    savedGalleryLabel = galleryLabel,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun saveToPicturesGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
    ): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/TriSenseAI"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Pictures/TriSenseAI/$fileName"
            } else {
                "Exported $fileName (tap Share to save anywhere)"
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun renderReportCardBitmap(result: TriSenseAnalysisResult): Bitmap {
        val width = 1080
        val extraTimelineHeight = if (result.timelineSegments.isNotEmpty()) {
            120 + result.timelineSegments.take(4).size * 92
        } else 0
        val height = 1660 + extraTimelineHeight

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Charcoal studio background
        canvas.drawColor(Color.parseColor("#0E1117"))

        // Top subtle violet-cyan glow band
        val topGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), 260f,
                Color.parseColor("#2E1D5B"),
                Color.parseColor("#0C2F3D"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 240f, topGlowPaint)

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#161B22")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B3442")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4F7FC")
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4F7FC")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoCyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22D3EE")
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val monoVioletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A78BFA")
            textSize = 25f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // Header
        canvas.drawText("TRISENSE AI • PRACTICAL REPORT CARD", 64f, 82f, monoCyanPaint)
        canvas.drawText("TriSense AI Studio Summary", 64f, 152f, titlePaint)
        canvas.drawText(
            "${result.timestampLabel}  |  ID #${result.id}",
            64f,
            202f,
            subtitlePaint
        )

        var y = 276f
        val left = 56f
        val right = width - 56f

        // 1. Tri-Modal Fusion Card
        val fusionRect = RectF(left, y, right, y + 250f)
        canvas.drawRoundRect(fusionRect, 28f, 28f, cardBgPaint)
        canvas.drawRoundRect(fusionRect, 28f, 28f, borderPaint)

        canvas.drawText("TRI-MODAL FUSION SCORE", left + 36f, y + 54f, monoVioletPaint)
        val moodPaint = Paint(titlePaint).apply { textSize = 44f }
        canvas.drawText(result.overallMood, left + 36f, y + 112f, moodPaint)
        canvas.drawText(
            "Dominant: ${result.dominantEmotion.label}  •  Inputs: ${result.modalitiesAnalyzed.joinToString(", ")}",
            left + 36f,
            y + 158f,
            subtitlePaint
        )

        // Score badge on right
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#22D3EE")
            textSize = 72f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("${result.fusionConfidence}%", right - 36f, y + 116f, scorePaint)
        val confLabelPaint = Paint(subtitlePaint).apply {
            textAlign = Paint.Align.RIGHT
            textSize = 22f
        }
        canvas.drawText("FUSION CONFIDENCE", right - 36f, y + 154f, confLabelPaint)

        drawWrappedText(
            canvas = canvas,
            text = result.studioInsight,
            x = left + 36f,
            startY = y + 200f,
            maxWidth = right - left - 72f,
            paint = bodyPaint,
            lineHeight = 32f,
            maxLines = 2
        )

        y += 282f

        // 2. Emotion Breakdown Chart Card
        val breakdownHeight = 420f
        val breakdownRect = RectF(left, y, right, y + breakdownHeight)
        canvas.drawRoundRect(breakdownRect, 28f, 28f, cardBgPaint)
        canvas.drawRoundRect(breakdownRect, 28f, 28f, borderPaint)
        canvas.drawText("Emotion Breakdown", left + 36f, y + 56f, sectionTitlePaint)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#263040") }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var barY = y + 98f
        val barLeft = left + 210f
        val barRight = right - 125f
        val barWidth = barRight - barLeft

        result.emotionBreakdown.take(7).forEach { score ->
            canvas.drawText(score.emotion.label, left + 36f, barY + 22f, bodyPaint)
            canvas.drawRoundRect(RectF(barLeft, barY, barRight, barY + 24f), 12f, 12f, trackPaint)
            val fillW = (barWidth * (score.percentage / 100f)).coerceAtLeast(10f)
            barPaint.color = emotionHexColor(score.emotion.label)
            canvas.drawRoundRect(RectF(barLeft, barY, barLeft + fillW, barY + 24f), 12f, 12f, barPaint)

            val pctPaint = Paint(monoCyanPaint).apply {
                textAlign = Paint.Align.RIGHT
                color = Color.parseColor("#F4F7FC")
            }
            canvas.drawText("${score.percentage}%", right - 36f, barY + 21f, pctPaint)
            barY += 44f
        }

        y += breakdownHeight + 32f

        // 3. Masked Emotion Alert Card
        val maskedRect = RectF(left, y, right, y + 245f)
        val maskedFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (result.maskedEmotion.isMismatch) {
                Color.parseColor("#2B1922")
            } else {
                Color.parseColor("#102923")
            }
        }
        val maskedBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (result.maskedEmotion.isMismatch) {
                Color.parseColor("#F59E0B")
            } else {
                Color.parseColor("#10B981")
            }
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(maskedRect, 28f, 28f, maskedFill)
        canvas.drawRoundRect(maskedRect, 28f, 28f, maskedBorder)

        val statusTag = if (result.maskedEmotion.isMismatch) "MASKED EMOTION ALERT • MISMATCH" else "MASKED EMOTION CHECK • ALIGNED"
        val statusPaint = Paint(monoCyanPaint).apply {
            color = if (result.maskedEmotion.isMismatch) Color.parseColor("#FBBF24") else Color.parseColor("#34D399")
        }
        canvas.drawText(statusTag, left + 36f, y + 52f, statusPaint)
        canvas.drawText(result.maskedEmotion.headline, left + 36f, y + 100f, sectionTitlePaint)
        drawWrappedText(
            canvas = canvas,
            text = result.maskedEmotion.explanation,
            x = left + 36f,
            startY = y + 144f,
            maxWidth = right - left - 72f,
            paint = bodyPaint,
            lineHeight = 34f,
            maxLines = 3
        )

        y += 277f

        // 4. Optional Video Timeline Highlights
        if (result.timelineSegments.isNotEmpty()) {
            val segments = result.timelineSegments.take(4)
            val tlHeight = 96f + segments.size * 90f
            val tlRect = RectF(left, y, right, y + tlHeight)
            canvas.drawRoundRect(tlRect, 28f, 28f, cardBgPaint)
            canvas.drawRoundRect(tlRect, 28f, 28f, borderPaint)
            canvas.drawText("Timestamp Emotion Timeline", left + 36f, y + 54f, sectionTitlePaint)

            var segY = y + 102f
            segments.forEach { seg ->
                canvas.drawText(
                    "${seg.startLabel}–${seg.endLabel}  •  ${seg.dominantEmotion.label} (${seg.intensityPercent}%)",
                    left + 36f,
                    segY,
                    monoCyanPaint
                )
                drawWrappedText(
                    canvas = canvas,
                    text = seg.summary,
                    x = left + 36f,
                    startY = segY + 34f,
                    maxWidth = right - left - 72f,
                    paint = subtitlePaint,
                    lineHeight = 28f,
                    maxLines = 1
                )
                segY += 86f
            }
            y += tlHeight + 32f
        }

        // 5. Key Takeaways & Smart Reset Card
        val bottomRect = RectF(left, y, right, height - 74f)
        canvas.drawRoundRect(bottomRect, 28f, 28f, cardBgPaint)
        canvas.drawRoundRect(bottomRect, 28f, 28f, borderPaint)
        canvas.drawText("Key Takeaways & Quick Reset", left + 36f, y + 54f, sectionTitlePaint)

        var tipY = y + 102f
        result.keyTakeaways.take(3).forEach { takeaway ->
            tipY = drawWrappedText(
                canvas = canvas,
                text = "• $takeaway",
                x = left + 36f,
                startY = tipY,
                maxWidth = right - left - 72f,
                paint = bodyPaint,
                lineHeight = 34f,
                maxLines = 2
            ) + 12f
        }

        canvas.drawText(
            "Smart Reset: ${result.smartReset.title} (${result.smartReset.durationSeconds}s)",
            left + 36f,
            bottomRect.bottom - 34f,
            monoVioletPaint
        )

        // Footer disclaimer
        val footerPaint = Paint(subtitlePaint).apply {
            textSize = 21f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Generated by TriSense AI Creator Studio • Educational & Creative Insights Only (Non-Clinical)",
            width / 2f,
            height - 28f,
            footerPaint
        )

        return bitmap
    }

    private fun emotionHexColor(label: String): Int = when (label.lowercase()) {
        "happy" -> Color.parseColor("#34D399")
        "sad" -> Color.parseColor("#60A5FA")
        "angry" -> Color.parseColor("#F87171")
        "fear" -> Color.parseColor("#FBBF24")
        "surprise" -> Color.parseColor("#22D3EE")
        "disgust" -> Color.parseColor("#A3E635")
        else -> Color.parseColor("#94A3B8")
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float,
        maxLines: Int,
    ): Float {
        val words = text.split(" ")
        var line = StringBuilder()
        var currentY = startY
        var lineCount = 0

        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                lineCount++
                if (lineCount >= maxLines) {
                    canvas.drawText("${line.toString().trimEnd()}…", x, currentY, paint)
                    return currentY + lineHeight
                }
                canvas.drawText(line.toString(), x, currentY, paint)
                currentY += lineHeight
                line = StringBuilder(word)
            } else {
                line = StringBuilder(candidate)
            }
        }
        if (line.isNotEmpty() && lineCount < maxLines) {
            canvas.drawText(line.toString(), x, currentY, paint)
            currentY += lineHeight
        }
        return currentY
    }
}

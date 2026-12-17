package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.model.HandAnalysisDetail
import com.example.data.model.PalmLineType
import com.example.data.model.PalmReadingReport
import com.example.data.model.PalmSide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReadingExporter {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun exportAnnotatedPalmImage(
        context: Context,
        report: PalmReadingReport,
        side: PalmSide
    ): Uri = withContext(Dispatchers.IO) {
        val photoPath = if (side == PalmSide.LEFT) report.leftHandPhotoPath else report.rightHandPhotoPath
        val handDetail = if (side == PalmSide.LEFT) report.leftHand else report.rightHand
        val palmBitmap = ImageUtils.loadBitmapForDisplay(context, photoPath, maxDim = 1200)
            ?: throw IllegalStateException("Could not load palm photo for export.")

        val outW = 1080
        val imgTargetH = (outW * (palmBitmap.height.toFloat() / palmBitmap.width.coerceAtLeast(1)))
            .toInt()
            .coerceIn(700, 1250)
        val headerH = 190
        val footerH = 380
        val totalH = headerH + imgTargetH + footerH

        val result = Bitmap.createBitmap(outW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Background Indigo
        canvas.drawColor(Color.parseColor("#111633"))

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8C252")
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9DCEF")
            textSize = 28f
        }

        canvas.drawText("HAST REKHA", 48f, 76f, goldPaint)
        canvas.drawText(
            "${report.profile.name} • ${side.label} (${if (side == report.primaryHand) "Primary" else "Supporting"})",
            48f,
            126f,
            subtitlePaint
        )

        // Draw Palm Photo + Colored Overlays
        val photoRect = RectF(48f, headerH.toFloat(), (outW - 48).toFloat(), (headerH + imgTargetH).toFloat())
        canvas.drawBitmap(palmBitmap, null, photoRect, null)
        drawLinesOnCanvas(canvas, handDetail, photoRect)
        palmBitmap.recycle()

        // Footer summary
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F0E6")
            textSize = 26f
        }
        val summaryText = "Personality: ${report.sections.personality}\n\n" +
            "Note: Hasta Samudrika Shastra insights are for entertainment and self-reflection only."
        val layout = StaticLayout.Builder
            .obtain(summaryText, 0, summaryText.length, textPaint, outW - 96)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(6f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(48f, (headerH + imgTargetH + 28).toFloat())
        layout.draw(canvas)
        canvas.restore()

        val outFile = File(exportsDir(context), "hast_rekha_${side.name.lowercase()}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { out ->
            result.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        result.recycle()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    suspend fun exportReportPdf(
        context: Context,
        report: PalmReadingReport
    ): Uri = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        val pageW = 595 // A4 points at 72 dpi
        val pageH = 842

        // Page 1: Header + Both Palms + Core Sections
        val page1Info = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page1 = pdf.startPage(page1Info)
        val c1 = page1.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E2761")
            textSize = 22f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A5908")
            textSize = 11f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F233A")
            textSize = 10.5f
        }

        c1.drawColor(Color.parseColor("#FAF7F0"))
        c1.drawText("Hast Rekha • Hasta Samudrika Shastra Reading", 36f, 44f, titlePaint)
        c1.drawText(
            "Name: ${report.profile.name} | DOB: ${report.profile.dateOfBirth} | Primary Hand: ${report.primaryHand.label}",
            36f,
            64f,
            subPaint
        )

        val leftBmp = ImageUtils.loadBitmapForDisplay(context, report.leftHandPhotoPath, 700)
        val rightBmp = ImageUtils.loadBitmapForDisplay(context, report.rightHandPhotoPath, 700)

        val imgY = 82f
        val imgW = 245f
        val imgH = 290f

        if (leftBmp != null) {
            val leftRect = RectF(36f, imgY, 36f + imgW, imgY + imgH)
            c1.drawBitmap(leftBmp, null, leftRect, null)
            drawLinesOnCanvas(c1, report.leftHand, leftRect, strokeScale = 0.5f)
            c1.drawText("Left Palm", 36f, imgY + imgH + 14f, subPaint)
            leftBmp.recycle()
        }
        if (rightBmp != null) {
            val rightRect = RectF(314f, imgY, 314f + imgW, imgY + imgH)
            c1.drawBitmap(rightBmp, null, rightRect, null)
            drawLinesOnCanvas(c1, report.rightHand, rightRect, strokeScale = 0.5f)
            c1.drawText("Right Palm", 314f, imgY + imgH + 14f, subPaint)
            rightBmp.recycle()
        }

        val page1Text = buildString {
            append("Tradition & Convention:\n${report.sections.traditionConventionNote}\n\n")
            append("Personality:\n${report.sections.personality}\n\n")
            append("Career & Dharma:\n${report.sections.career}\n\n")
            append("Money & Stewardship:\n${report.sections.money}")
        }
        drawWrappedText(c1, page1Text, bodyPaint, 36f, imgY + imgH + 30f, pageW - 72)
        pdf.finishPage(page1)

        // Page 2: Remaining Sections & Disclaimer
        val page2Info = PdfDocument.PageInfo.Builder(pageW, pageH, 2).create()
        val page2 = pdf.startPage(page2Info)
        val c2 = page2.canvas
        c2.drawColor(Color.parseColor("#FAF7F0"))
        c2.drawText("Detailed Insights & Comparison", 36f, 44f, titlePaint)

        val page2Text = buildString {
            append("Marriage & Relationships:\n${report.sections.marriageAndRelationships}\n\n")
            append("General Vitality:\n${report.sections.generalVitality}\n\n")
            append("Strengths:\n${report.sections.strengths}\n\n")
            append("Cautions:\n${report.sections.cautions}\n\n")
            append("Left vs Right Comparison:\n${report.sections.leftVsRightComparison}\n\n")
            append("Disclaimer: Traditional Hasta Samudrika Shastra insights for entertainment and self-reflection only. Not medical, financial, or legal advice.")
        }
        drawWrappedText(c2, page2Text, bodyPaint, 36f, 70f, pageW - 72)
        pdf.finishPage(page2)

        val outFile = File(exportsDir(context), "hast_rekha_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun launchShareIntent(context: Context, uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun drawLinesOnCanvas(
        canvas: Canvas,
        hand: HandAnalysisDetail,
        rect: RectF,
        strokeScale: Float = 1f
    ) {
        val w = rect.width()
        val h = rect.height()
        hand.lines.forEach { line ->
            if (!line.isVisible || line.points.size < 2) return@forEach
            val path = Path()
            val first = line.points.first()
            path.moveTo(rect.left + first.x * w, rect.top + first.y * h)
            for (i in 1 until line.points.size) {
                val pt = line.points[i]
                path.lineTo(rect.left + pt.x * w, rect.top + pt.y * h)
            }
            val colorInt = PalmLineType.fromKey(line.lineKey)?.color?.toArgb()
                ?: Color.parseColor("#E8C252")

            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 9f * strokeScale
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = Color.argb(140, 0, 0, 0)
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f * strokeScale
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = colorInt
            }
            canvas.drawPath(path, shadowPaint)
            canvas.drawPath(path, linePaint)
        }
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int
    ) {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.2f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}

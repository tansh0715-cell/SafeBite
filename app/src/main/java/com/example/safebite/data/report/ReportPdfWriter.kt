package com.example.safebite.data.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.safebite.model.GeneratedReport
import com.example.safebite.model.ReportType
import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Creates a simple, readable PDF for a generated report. */
object ReportPdfWriter {
    fun write(context: Context, uri: Uri, report: GeneratedReport) {
        val output = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open the selected file")
        output.use { ReportPdfDocument(report).writeTo(it) }
    }
}

private class ReportPdfDocument(private val report: GeneratedReport) {
    companion object {
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN = 40f
        private const val CONTENT_WIDTH = 515f
        private const val CONTENT_BOTTOM = 782f
        private const val ROW_HEIGHT = 24f
        private const val HEADER_ROW_HEIGHT = 26f
        private const val FOOTER_TOP = 806f
    }

    private val document = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var canvas: Canvas? = null
    private var pageNumber = 0
    private var cursorY = 0f

    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
    private val dateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy h:mm a", Locale.ENGLISH)

    private val primary = Color.rgb(37, 99, 235)
    private val textPrimary = Color.rgb(30, 41, 59)
    private val textSecondary = Color.rgb(100, 116, 139)
    private val border = Color.rgb(226, 232, 240)
    private val lightBlue = Color.rgb(239, 246, 255)
    private val white = Color.WHITE

    private val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
    private val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = white
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = white
        textSize = 21f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val bannerSubtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = white
        textSize = 11f
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondary
        textSize = 10f
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 10.5f
    }
    private val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primary
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 9.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val tableRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 9.5f
    }
    private val smallRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 8f
    }
    private val headerBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightBlue }
    private val rowBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = white }
    private val alternateRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(248, 250, 252)
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = border
        strokeWidth = 0.7f
    }
    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondary
        textSize = 8.5f
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(220, 38, 38)
        textSize = 11f
    }

    fun writeTo(output: OutputStream) {
        try {
            startPage(first = true)
            drawSummary()

            if (!report.hasRecords) {
                drawEmptyMessage()
            } else {
                when (report.type) {
                    ReportType.STAFF_PERFORMANCE -> drawStaffPerformance()
                    ReportType.HYGIENE_ISSUES -> drawHygieneIssues()
                }
            }

            finishPage()
            document.writeTo(output)
        } finally {
            val openPage = page
            if (openPage != null) runCatching { document.finishPage(openPage) }
            page = null
            canvas = null
            document.close()
        }
    }

    private fun startPage(first: Boolean) {
        finishPage()

        pageNumber++
        val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        val newPage = document.startPage(info)
        page = newPage
        canvas = newPage.canvas

        if (first) {
            drawFirstBanner(newPage.canvas)
            cursorY = 142f
        } else {
            drawContinuedBanner(newPage.canvas)
            cursorY = 96f
        }
    }

    private fun finishPage() {
        val currentPage = page ?: return
        val currentCanvas = currentPage.canvas

        currentCanvas.drawLine(MARGIN, FOOTER_TOP, PAGE_WIDTH - MARGIN, FOOTER_TOP, dividerPaint)
        currentCanvas.drawText(
            "SafeBite · ${report.type.label} · Generated ${formatDateTime(report.generatedAt)}",
            MARGIN,
            FOOTER_TOP + 14f,
            footerPaint
        )
        val pageText = "Page $pageNumber"
        currentCanvas.drawText(
            pageText,
            PAGE_WIDTH - MARGIN - footerPaint.measureText(pageText),
            FOOTER_TOP + 14f,
            footerPaint
        )

        document.finishPage(currentPage)
        page = null
        canvas = null
    }

    private fun drawFirstBanner(currentCanvas: Canvas) {
        currentCanvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, bannerPaint)
        currentCanvas.drawText("SafeBite", MARGIN, 30f, brandPaint)
        currentCanvas.drawText(report.type.label, MARGIN, 66f, titlePaint)
        currentCanvas.drawText(
            "${formatDate(report.startDate)} to ${formatDate(report.endDate)}",
            MARGIN,
            94f,
            bannerSubtitlePaint
        )
    }

    private fun drawContinuedBanner(currentCanvas: Canvas) {
        currentCanvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 72f, bannerPaint)
        currentCanvas.drawText("${report.type.label} (continued)", MARGIN, 46f, titlePaint)
    }

    private fun drawSummary() {
        drawValueRow("Report period", "${formatDate(report.startDate)} to ${formatDate(report.endDate)}")
        drawValueRow("Generated at", formatDateTime(report.generatedAt))

        when (report.type) {
            ReportType.STAFF_PERFORMANCE -> {
                val totalTasks = report.staffRows.sumOf { it.totalTasks }
                val completed = report.staffRows.sumOf { it.completedTasks }
                val overdue = report.staffRows.sumOf { it.overdueTasks }
                drawValueRow(
                    "Summary",
                    "Staff: ${report.staffRows.size}   Total tasks: $totalTasks   " +
                            "Completed: $completed   Overdue: $overdue"
                )
            }

            ReportType.HYGIENE_ISSUES -> {
                drawValueRow("Summary", "Total hygiene issues: ${report.totalIssues}")
            }
        }

        cursorY += 4f
    }

    private fun drawValueRow(label: String, value: String) {
        val currentCanvas = canvas ?: return
        currentCanvas.drawText(label, MARGIN, cursorY, labelPaint)
        currentCanvas.drawText(value, MARGIN + 105f, cursorY, bodyPaint)
        cursorY += 18f
    }

    private fun drawEmptyMessage() {
        if (cursorY + 40f > CONTENT_BOTTOM) startPage(first = false)
        cursorY += 10f
        cursorY = drawWrappedText(
            "No matching records were found for the selected dates and report type.",
            MARGIN,
            cursorY + 12f,
            CONTENT_WIDTH,
            emptyPaint,
            16f
        )
    }

    private fun drawStaffPerformance() {
        drawSectionTitle("Staff performance")

        val widths = floatArrayOf(190f, 95f, 95f, 135f)
        val headers = arrayOf("Staff", "Completed", "Overdue", "Active")
        drawTableHeader(headers, widths)

        report.staffRows.forEachIndexed { index, row ->
            if (cursorY + ROW_HEIGHT > CONTENT_BOTTOM) {
                startPage(first = false)
                drawTableHeader(headers, widths)
            }
            drawTableRow(
                values = arrayOf(
                    row.name,
                    row.completedTasks.toString(),
                    row.overdueTasks.toString(),
                    "${row.activenessPercent}%"
                ),
                widths = widths,
                shaded = index % 2 == 1
            )
        }
    }

    private fun drawHygieneIssues() {
        drawSectionTitle("Issues by problem type")

        val typeWidths = floatArrayOf(295f, 100f, 120f)
        val typeHeaders = arrayOf("Problem type", "Issues", "Share")
        drawTableHeader(typeHeaders, typeWidths)

        report.issueTypeCounts.forEachIndexed { index, row ->
            if (cursorY + ROW_HEIGHT > CONTENT_BOTTOM) {
                startPage(first = false)
                drawTableHeader(typeHeaders, typeWidths)
            }
            drawTableRow(
                values = arrayOf(row.problemType, row.count.toString(), "${row.percentOfTotal}%"),
                widths = typeWidths,
                shaded = index % 2 == 1
            )
        }

        drawSectionTitle("Reports included")

        val detailWidths = floatArrayOf(180f, 130f, 85f, 120f)
        val detailHeaders = arrayOf("Report ID", "Problem type", "Date", "Status")
        drawTableHeader(detailHeaders, detailWidths)

        report.issueRows.forEachIndexed { index, row ->
            if (cursorY + ROW_HEIGHT > CONTENT_BOTTOM) {
                startPage(first = false)
                drawTableHeader(detailHeaders, detailWidths)
            }
            drawTableRow(
                values = arrayOf(
                    row.reportId,
                    row.problemType,
                    formatIsoDate(row.submitDate),
                    row.status
                ),
                widths = detailWidths,
                shaded = index % 2 == 1,
                paint = smallRowPaint
            )
        }
    }

    private fun drawSectionTitle(title: String) {
        if (cursorY + 40f > CONTENT_BOTTOM) startPage(first = false)
        cursorY += 12f
        canvas?.drawText(title, MARGIN, cursorY + 10f, sectionTitlePaint)
        cursorY += 28f
    }

    private fun drawTableHeader(headers: Array<String>, widths: FloatArray) {
        if (cursorY + HEADER_ROW_HEIGHT > CONTENT_BOTTOM) startPage(first = false)

        val currentCanvas = canvas ?: return
        currentCanvas.drawRect(
            MARGIN,
            cursorY,
            MARGIN + CONTENT_WIDTH,
            cursorY + HEADER_ROW_HEIGHT,
            headerBackgroundPaint
        )

        var x = MARGIN
        headers.forEachIndexed { index, header ->
            val width = widths[index]
            currentCanvas.drawText(
                fitText(header, width - 10f, tableHeaderPaint),
                x + 5f,
                cursorY + 17f,
                tableHeaderPaint
            )
            x += width
        }

        currentCanvas.drawLine(
            MARGIN,
            cursorY + HEADER_ROW_HEIGHT,
            MARGIN + CONTENT_WIDTH,
            cursorY + HEADER_ROW_HEIGHT,
            dividerPaint
        )
        cursorY += HEADER_ROW_HEIGHT
    }

    private fun drawTableRow(
        values: Array<String>,
        widths: FloatArray,
        shaded: Boolean,
        paint: Paint = tableRowPaint
    ) {
        val currentCanvas = canvas ?: return
        currentCanvas.drawRect(
            MARGIN,
            cursorY,
            MARGIN + CONTENT_WIDTH,
            cursorY + ROW_HEIGHT,
            if (shaded) alternateRowPaint else rowBackgroundPaint
        )

        var x = MARGIN
        values.forEachIndexed { index, value ->
            val width = widths[index]
            currentCanvas.drawText(
                fitText(value, width - 10f, paint),
                x + 5f,
                cursorY + 16f,
                paint
            )
            x += width
        }

        currentCanvas.drawLine(
            MARGIN,
            cursorY + ROW_HEIGHT,
            MARGIN + CONTENT_WIDTH,
            cursorY + ROW_HEIGHT,
            dividerPaint
        )
        cursorY += ROW_HEIGHT
    }

    private fun fitText(value: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(value) <= maxWidth) return value

        var end = value.length
        while (end > 0) {
            val shortened = value.take(end).trimEnd() + "..."
            if (paint.measureText(shortened) <= maxWidth) return shortened
            end--
        }
        return value.take(1)
    }

    private fun drawWrappedText(
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        val currentCanvas = canvas ?: return startY
        val words = text.split(" ")
        var line = ""
        var baseline = startY

        words.forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) {
                line = candidate
            } else {
                if (line.isNotEmpty()) {
                    currentCanvas.drawText(line, x, baseline, paint)
                    baseline += lineHeight
                }
                line = word
            }
        }

        if (line.isNotEmpty()) {
            currentCanvas.drawText(line, x, baseline, paint)
            baseline += lineHeight
        }
        return baseline
    }

    private fun formatDate(value: LocalDate): String = value.format(dateFormatter)

    private fun formatDateTime(value: LocalDateTime): String =
        value.format(dateTimeFormatter)

    private fun formatIsoDate(value: String): String {
        return runCatching {
            OffsetDateTime.parse(value)
                .atZoneSameInstant(ZoneId.systemDefault())
                .toLocalDate()
                .format(dateFormatter)
        }.getOrElse {
            runCatching {
                LocalDate.parse(value.take(10)).format(dateFormatter)
            }.getOrDefault(value.take(10))
        }
    }
}

package com.example.safebite.data.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.safebite.model.GeneratedReport
import com.example.safebite.model.HygieneReportStatus
import com.example.safebite.model.ReportType
import com.example.safebite.model.StaffPerformanceRow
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
        private const val STAFF_CHART_ROW_HEIGHT = 34f
        private const val STAFF_BAR_START = MARGIN + 130f
        private const val STAFF_BAR_WIDTH = 295f
        private const val VERTICAL_CHART_HEIGHT = 140f
        private const val VERTICAL_CHART_LABEL_LINES = 3
        private const val VERTICAL_CHART_LABEL_LINE_HEIGHT = 9.5f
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
    private val chartBluePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
    private val chartGreenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(22, 163, 74)
    }
    private val chartRedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(220, 38, 38)
    }
    private val chartOrangePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(245, 158, 11)
    }
    private val chartTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(241, 245, 249)
    }
    private val chartBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = border
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
    }
    private val chartLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 9f
    }
    private val chartCategoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 8f
    }
    private val chartValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondary
        textSize = 8.5f
    }
    private val chartLegendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondary
        textSize = 8.5f
    }
    private val chartSegmentLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = white
        textSize = 8f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val chartPercentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primary
        textSize = 9f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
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
        drawStaffPerformanceChart()

        drawSectionTitle("Staff performance details")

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
        drawHygieneTypeChart()
        drawHygieneStatusChart()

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

    private fun drawStaffPerformanceChart() {
        val rows = report.staffRows.filter { it.totalTasks > 0 }
        if (rows.isEmpty()) return

        val maxValue = rows.maxOfOrNull { maxOf(it.completedTasks, it.overdueTasks) }
            ?.coerceAtLeast(1) ?: 1

        if (cursorY + 70f > CONTENT_BOTTOM) startPage(first = false)
        drawSectionTitle("Completed vs overdue by staff")
        drawStaffChartLegend()

        rows.forEach { row ->
            if (cursorY + STAFF_CHART_ROW_HEIGHT > CONTENT_BOTTOM) {
                startPage(first = false)
                drawSectionTitle("Completed vs overdue by staff (continued)")
                drawStaffChartLegend()
            }
            drawStaffChartRow(row, maxValue)
        }

        cursorY += 8f
    }

    private fun drawStaffChartLegend() {
        val overdueX = drawChartLegendItem(MARGIN, cursorY, chartGreenPaint, "Completed")
        drawChartLegendItem(overdueX, cursorY, chartRedPaint, "Overdue")

        val currentCanvas = canvas
        if (currentCanvas != null) {
            val activeLabel = "Active"
            currentCanvas.drawText(
                activeLabel,
                PAGE_WIDTH - MARGIN - chartLegendPaint.measureText(activeLabel),
                cursorY + 8f,
                chartLegendPaint
            )
        }

        cursorY += 18f
    }

    private fun drawStaffChartRow(row: StaffPerformanceRow, maxValue: Int) {
        val currentCanvas = canvas ?: return
        val label = fitText(row.name, 120f, chartLabelPaint)
        currentCanvas.drawText(label, MARGIN, cursorY + 16f, chartLabelPaint)

        val completedWidth = (row.completedTasks.toFloat() / maxValue) * STAFF_BAR_WIDTH
        val overdueWidth = (row.overdueTasks.toFloat() / maxValue) * STAFF_BAR_WIDTH

        drawChartBar(
            left = STAFF_BAR_START,
            top = cursorY + 3f,
            trackWidth = STAFF_BAR_WIDTH,
            barWidth = completedWidth,
            height = 9f,
            paint = chartGreenPaint
        )
        drawChartBar(
            left = STAFF_BAR_START,
            top = cursorY + 17f,
            trackWidth = STAFF_BAR_WIDTH,
            barWidth = overdueWidth,
            height = 9f,
            paint = chartRedPaint
        )

        currentCanvas.drawText(
            row.completedTasks.toString(),
            STAFF_BAR_START + completedWidth + 5f,
            cursorY + 11f,
            chartValuePaint
        )
        currentCanvas.drawText(
            row.overdueTasks.toString(),
            STAFF_BAR_START + overdueWidth + 5f,
            cursorY + 25f,
            chartValuePaint
        )

        val activeText = "${row.activenessPercent}%"
        currentCanvas.drawText(
            activeText,
            PAGE_WIDTH - MARGIN - chartPercentPaint.measureText(activeText),
            cursorY + 16f,
            chartPercentPaint
        )

        cursorY += STAFF_CHART_ROW_HEIGHT
    }

    private fun drawHygieneTypeChart() {
        val rows = report.issueTypeCounts
        if (rows.isEmpty()) return

        val maxCount = rows.maxOf { it.count }.coerceAtLeast(1)
        val scaleMax = ((maxCount + 1) / 2 * 2).coerceAtLeast(2)
        val labelAreaHeight =
            12f + VERTICAL_CHART_LABEL_LINES * VERTICAL_CHART_LABEL_LINE_HEIGHT
        val requiredHeight = 28f + 20f + VERTICAL_CHART_HEIGHT + labelAreaHeight + 6f

        if (cursorY + requiredHeight > CONTENT_BOTTOM) startPage(first = false)
        drawSectionTitle("Issue count by problem type")

        val currentCanvas = canvas ?: return
        val plotLeft = MARGIN + 26f
        val plotRight = PAGE_WIDTH - MARGIN
        val plotWidth = plotRight - plotLeft
        val chartTop = cursorY + 20f
        val chartBottom = chartTop + VERTICAL_CHART_HEIGHT

        drawVerticalChartGrid(
            plotLeft = plotLeft,
            plotRight = plotRight,
            chartTop = chartTop,
            chartBottom = chartBottom,
            midValue = scaleMax / 2,
            maxValue = scaleMax
        )

        val slotWidth = plotWidth / rows.size
        val barWidth = minOf(40f, slotWidth * 0.6f)

        rows.forEachIndexed { index, row ->
            val centerX = plotLeft + slotWidth * (index + 0.5f)
            val barHeight = (row.count.toFloat() / scaleMax) * VERTICAL_CHART_HEIGHT
            val barTop = chartBottom - barHeight

            if (barHeight > 0f) {
                currentCanvas.drawRoundRect(
                    centerX - barWidth / 2f,
                    barTop,
                    centerX + barWidth / 2f,
                    chartBottom,
                    4f,
                    4f,
                    chartBluePaint
                )
            }

            val value = row.count.toString()
            currentCanvas.drawText(
                value,
                centerX - chartValuePaint.measureText(value) / 2f,
                barTop - 5f,
                chartValuePaint
            )

            val lines = wrapChartLabel(
                value = row.problemType,
                maxWidth = slotWidth - 4f,
                paint = chartCategoryPaint,
                maxLines = VERTICAL_CHART_LABEL_LINES
            )
            var labelBaseline = chartBottom + 12f
            lines.forEach { line ->
                currentCanvas.drawText(
                    line,
                    centerX - chartCategoryPaint.measureText(line) / 2f,
                    labelBaseline,
                    chartCategoryPaint
                )
                labelBaseline += VERTICAL_CHART_LABEL_LINE_HEIGHT
            }
        }

        cursorY = chartBottom + labelAreaHeight + 6f
    }

    private fun drawVerticalChartGrid(
        plotLeft: Float,
        plotRight: Float,
        chartTop: Float,
        chartBottom: Float,
        midValue: Int,
        maxValue: Int
    ) {
        val currentCanvas = canvas ?: return
        val midY = (chartTop + chartBottom) / 2f

        currentCanvas.drawLine(plotLeft, chartTop, plotRight, chartTop, dividerPaint)
        currentCanvas.drawLine(plotLeft, midY, plotRight, midY, dividerPaint)
        currentCanvas.drawLine(plotLeft, chartBottom, plotRight, chartBottom, dividerPaint)
        currentCanvas.drawLine(plotLeft, chartTop, plotLeft, chartBottom, dividerPaint)

        val maxLabel = maxValue.toString()
        val midLabel = midValue.toString()
        val zeroLabel = "0"

        currentCanvas.drawText(
            maxLabel,
            plotLeft - 5f - chartValuePaint.measureText(maxLabel),
            chartTop + 3f,
            chartValuePaint
        )
        currentCanvas.drawText(
            midLabel,
            plotLeft - 5f - chartValuePaint.measureText(midLabel),
            midY + 3f,
            chartValuePaint
        )
        currentCanvas.drawText(
            zeroLabel,
            plotLeft - 5f - chartValuePaint.measureText(zeroLabel),
            chartBottom + 3f,
            chartValuePaint
        )
    }

    private fun wrapChartLabel(
        value: String,
        maxWidth: Float,
        paint: Paint,
        maxLines: Int
    ): List<String> {
        val words = value.split(" ")
        val lines = mutableListOf<String>()
        var current = ""

        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = if (paint.measureText(word) <= maxWidth) {
                    word
                } else {
                    fitText(word, maxWidth, paint)
                }
            }
        }

        if (current.isNotEmpty()) lines.add(current)

        if (lines.size > maxLines) {
            val kept = lines.take(maxLines - 1).toMutableList()
            kept.add(fitText(lines.drop(maxLines - 1).joinToString(" "), maxWidth, paint))
            return kept
        }

        return lines
    }

    private fun drawHygieneStatusChart() {
        val rows = report.issueRows
        if (rows.isEmpty()) return

        val newCount = rows.count { it.status == HygieneReportStatus.NEW }
        val reviewCount = rows.count { it.status == HygieneReportStatus.UNDER_REVIEW }
        val actionCount = rows.count { it.status == HygieneReportStatus.ACTION_TAKEN }
        val total = rows.size

        if (cursorY + 90f > CONTENT_BOTTOM) startPage(first = false)
        drawSectionTitle("Report status distribution")

        val currentCanvas = canvas ?: return
        val barTop = cursorY
        val barHeight = 18f
        var x = MARGIN

        val segments = listOf(
            newCount to chartOrangePaint,
            reviewCount to chartBluePaint,
            actionCount to chartGreenPaint
        )

        segments.forEach { (count, paint) ->
            val segmentWidth = (count.toFloat() / total) * CONTENT_WIDTH
            if (segmentWidth > 0f) {
                currentCanvas.drawRect(x, barTop, x + segmentWidth, barTop + barHeight, paint)
                if (segmentWidth > 24f) {
                    val value = count.toString()
                    currentCanvas.drawText(
                        value,
                        x + (segmentWidth / 2f) - (chartSegmentLabelPaint.measureText(value) / 2f),
                        barTop + 12f,
                        chartSegmentLabelPaint
                    )
                }
                x += segmentWidth
            }
        }

        currentCanvas.drawRect(
            MARGIN,
            barTop,
            MARGIN + CONTENT_WIDTH,
            barTop + barHeight,
            chartBorderPaint
        )

        cursorY += barHeight + 10f

        val reviewX = drawChartLegendItem(
            MARGIN,
            cursorY,
            chartOrangePaint,
            "New ($newCount)"
        )
        val actionX = drawChartLegendItem(
            reviewX,
            cursorY,
            chartBluePaint,
            "Under Review ($reviewCount)"
        )
        drawChartLegendItem(
            actionX,
            cursorY,
            chartGreenPaint,
            "Action Taken ($actionCount)"
        )

        cursorY += 18f + 8f
    }

    private fun drawChartBar(
        left: Float,
        top: Float,
        trackWidth: Float,
        barWidth: Float,
        height: Float,
        paint: Paint
    ) {
        val currentCanvas = canvas ?: return
        currentCanvas.drawRoundRect(
            left,
            top,
            left + trackWidth,
            top + height,
            4f,
            4f,
            chartTrackPaint
        )
        if (barWidth > 0f) {
            currentCanvas.drawRoundRect(
                left,
                top,
                left + barWidth.coerceAtMost(trackWidth),
                top + height,
                4f,
                4f,
                paint
            )
        }
    }

    private fun drawChartLegendItem(
        x: Float,
        y: Float,
        paint: Paint,
        label: String
    ): Float {
        val currentCanvas = canvas ?: return x
        currentCanvas.drawRect(x, y, x + 8f, y + 8f, paint)
        currentCanvas.drawText(label, x + 12f, y + 8f, chartLegendPaint)
        return x + 12f + chartLegendPaint.measureText(label) + 16f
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

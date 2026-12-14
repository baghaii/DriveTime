package com.sepidehmiller.drivetime.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withTranslation
import com.sepidehmiller.drivetime.R
import com.sepidehmiller.drivetime.ui.drivelog.DriveTimeState
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDate

fun printDriveLogs(context: Context, state: DriveTimeState.Loaded): Boolean {
    val activity = context.findActivity()
    val printManager = (activity ?: context).getSystemService(PrintManager::class.java)
        ?: return false
    val jobName = context.getString(R.string.print_job_name)
    printManager.print(
        jobName,
        DriveLogPrintDocumentAdapter(context, state),
        null
    )
    return true
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class DriveLogPrintDocumentAdapter(
    private val context: Context,
    private val state: DriveTimeState.Loaded,
    private val printedDate: LocalDate = LocalDate.now()
) : PrintDocumentAdapter() {

    private var currentAttributes: PrintAttributes? = null
    private var currentSpec: PdfLayoutSpec? = null
    private var pages: List<PdfPageContent> = emptyList()
    private val commentLayouts = mutableMapOf<Int, StaticLayout>()

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(90, 90, 90)
        textSize = 10f
        typeface = Typeface.DEFAULT
    }

    private val summaryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(80, 80, 80)
        textSize = 9.5f
        typeface = Typeface.DEFAULT
    }

    private val summaryValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(50, 50, 50)
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val rowTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 10f
        typeface = Typeface.DEFAULT
    }

    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(110, 110, 110)
        textSize = 9f
        typeface = Typeface.DEFAULT
    }

    private val summaryBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(245, 246, 248)
        style = Paint.Style.FILL
    }

    private val summaryBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(210, 214, 220)
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
    }

    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(220, 224, 230)
        strokeWidth = 0.6f
    }

    private val headerDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(140, 145, 155)
        strokeWidth = 1f
    }

    private val alternateRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(250, 251, 252)
        style = Paint.Style.FILL
    }

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }

        val tempDoc = PrintedPdfDocument(context, newAttributes)
        val pageWidth = tempDoc.pageWidth.toFloat()
        val pageHeight = tempDoc.pageHeight.toFloat()
        tempDoc.close()

        val minMargins = newAttributes.minMargins
        val leftMarginPt = ((minMargins?.leftMils ?: 0) * 72f) / 1000f
        val rightMarginPt = ((minMargins?.rightMils ?: 0) * 72f) / 1000f
        val topMarginPt = ((minMargins?.topMils ?: 0) * 72f) / 1000f
        val bottomMarginPt = ((minMargins?.bottomMils ?: 0) * 72f) / 1000f

        val spec = PdfLayoutSpec(
            pageWidth = pageWidth,
            pageHeight = pageHeight,
            marginHorizontal = maxOf(36f, leftMarginPt, rightMarginPt),
            marginTop = maxOf(36f, topMarginPt),
            marginBottom = maxOf(36f, bottomMarginPt)
        )

        val printableRows = DriveLogPdfFormatter.toPrintableRows(state)
        val columns = computeColumnLayout(spec)
        commentLayouts.clear()

        val measuredRows = printableRows.mapIndexed { index, row ->
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val commentLayout = StaticLayout.Builder
                .obtain(row.comments, 0, row.comments.length, rowTextPaint, columns.commentsWidth.toInt().coerceAtLeast(40))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.15f)
                .setIncludePad(false)
                .build()
            commentLayouts[index] = commentLayout

            val textHeight = maxOf(commentLayout.height.toFloat(), rowTextPaint.fontSpacing)
            val totalRowHeight = textHeight + ROW_VERTICAL_PADDING * 2f
            MeasuredDriveLogRow(row = row, rowHeight = totalRowHeight)
        }

        currentAttributes = newAttributes
        currentSpec = spec
        pages = DriveLogPdfFormatter.paginate(measuredRows, spec)

        val info = PrintDocumentInfo.Builder(PDF_FILE_NAME)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pages.size)
            .build()

        callback.onLayoutFinished(info, oldAttributes != newAttributes)
    }

    override fun onWrite(
        pageRanges: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val attributes = currentAttributes
        val spec = currentSpec
        if (attributes == null || spec == null) {
            callback.onWriteFailed(context.getString(R.string.print_error_layout_missing))
            return
        }

        val pdfDocument = PrintedPdfDocument(context, attributes)
        val writtenPages = mutableListOf<PageRange>()
        var globalRowOffset = 0

        try {
            for (pageIndex in pages.indices) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                val pageContent = pages[pageIndex]
                if (isPageInRange(pageRanges, pageIndex)) {
                    val page = pdfDocument.startPage(pageIndex)
                    drawPage(
                        canvas = page.canvas,
                        pageContent = pageContent,
                        totalPages = pages.size,
                        spec = spec,
                        startingRowIndex = globalRowOffset
                    )
                    pdfDocument.finishPage(page)
                    writtenPages.add(PageRange(pageIndex, pageIndex))
                }
                globalRowOffset += pageContent.rows.size
            }

            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }

            FileOutputStream(destination.fileDescriptor).use { output ->
                pdfDocument.writeTo(output)
            }
            callback.onWriteFinished(writtenPages.toTypedArray())
        } catch (e: IOException) {
            callback.onWriteFailed(e.message ?: context.getString(R.string.print_error_write_failed))
        } finally {
            pdfDocument.close()
        }
    }

    override fun onFinish() {
        commentLayouts.clear()
        pages = emptyList()
        currentAttributes = null
        currentSpec = null
    }

    private fun drawPage(
        canvas: Canvas,
        pageContent: PdfPageContent,
        totalPages: Int,
        spec: PdfLayoutSpec,
        startingRowIndex: Int
    ) {
        val left = spec.marginHorizontal
        val right = spec.pageWidth - spec.marginHorizontal
        var y = spec.marginTop

        if (pageContent.includeSummaryHeader) {
            y = drawSummaryHeader(canvas, left, right, y)
        }

        val columns = computeColumnLayout(spec)
        y = drawTableHeader(canvas, left, right, y, columns)

        pageContent.rows.forEachIndexed { localIndex, measuredRow ->
            val rowIndex = startingRowIndex + localIndex
            val rowTop = y
            val rowBottom = y + measuredRow.rowHeight

            if (localIndex % 2 == 1) {
                canvas.drawRect(left, rowTop, right, rowBottom, alternateRowPaint)
            }

            val baselineY = rowTop + ROW_VERTICAL_PADDING - rowTextPaint.ascent()
            canvas.drawText(measuredRow.row.date, columns.dateX, baselineY, rowTextPaint)
            canvas.drawText(measuredRow.row.dayDuration, columns.dayX, baselineY, rowTextPaint)
            canvas.drawText(measuredRow.row.nightDuration, columns.nightX, baselineY, rowTextPaint)

            val commentLayout = commentLayouts[rowIndex]
            if (commentLayout != null) {
                canvas.withTranslation(columns.commentsX, rowTop + ROW_VERTICAL_PADDING) {
                    commentLayout.draw(this)
                }
            } else {
                canvas.drawText(measuredRow.row.comments, columns.commentsX, baselineY, rowTextPaint)
            }

            canvas.drawLine(left, rowBottom, right, rowBottom, dividerPaint)
            y = rowBottom
        }

        drawFooter(canvas, left, right, spec, pageContent.pageNumber, totalPages)
    }

    private fun drawSummaryHeader(
        canvas: Canvas,
        left: Float,
        right: Float,
        startY: Float
    ): Float {
        var y = startY
        canvas.drawText(
            context.getString(R.string.print_report_title),
            left,
            y - titlePaint.ascent(),
            titlePaint
        )
        y += 22f

        val printedDateFormatted = AppDateFormatter.format(printedDate)
        canvas.drawText(
            context.getString(R.string.print_generated_on, printedDateFormatted),
            left,
            y - subtitlePaint.ascent(),
            subtitlePaint
        )
        y += 20f

        val boxTop = y
        val boxBottom = y + 54f
        val boxRect = RectF(left, boxTop, right, boxBottom)
        canvas.drawRoundRect(boxRect, 6f, 6f, summaryBgPaint)
        canvas.drawRoundRect(boxRect, 6f, 6f, summaryBorderPaint)

        val colWidth = (right - left) / 3f
        val labelY = boxTop + 18f
        val valueY = boxTop + 39f

        val dayTotal = DriveLogPdfFormatter.formatTotalHours(state.daySum)
        val nightTotal = DriveLogPdfFormatter.formatTotalHours(state.nightSum)
        val combinedTotal = DriveLogPdfFormatter.formatTotalHours(state.daySum + state.nightSum)

        drawSummaryMetric(
            canvas = canvas,
            x = left + 12f,
            labelY = labelY,
            valueY = valueY,
            label = context.getString(R.string.print_total_day_hours),
            value = context.getString(R.string.print_hours_value, dayTotal)
        )
        drawSummaryMetric(
            canvas = canvas,
            x = left + colWidth + 12f,
            labelY = labelY,
            valueY = valueY,
            label = context.getString(R.string.print_total_night_hours),
            value = context.getString(R.string.print_hours_value, nightTotal)
        )
        drawSummaryMetric(
            canvas = canvas,
            x = left + colWidth * 2f + 12f,
            labelY = labelY,
            valueY = valueY,
            label = context.getString(R.string.print_total_combined_hours, state.driveTimes.size),
            value = context.getString(R.string.print_hours_value, combinedTotal)
        )

        return boxBottom + 16f
    }

    private fun drawSummaryMetric(
        canvas: Canvas,
        x: Float,
        labelY: Float,
        valueY: Float,
        label: String,
        value: String
    ) {
        canvas.drawText(label, x, labelY, summaryLabelPaint)
        canvas.drawText(value, x, valueY, summaryValuePaint)
    }

    private fun drawTableHeader(
        canvas: Canvas,
        left: Float,
        right: Float,
        startY: Float,
        columns: ColumnLayout
    ): Float {
        val baselineY = startY + 16f
        canvas.drawText(context.getString(R.string.print_col_date), columns.dateX, baselineY, tableHeaderPaint)
        canvas.drawText(context.getString(R.string.print_col_day), columns.dayX, baselineY, tableHeaderPaint)
        canvas.drawText(context.getString(R.string.print_col_night), columns.nightX, baselineY, tableHeaderPaint)
        canvas.drawText(context.getString(R.string.print_col_comments), columns.commentsX, baselineY, tableHeaderPaint)

        val lineY = startY + 24f
        canvas.drawLine(left, lineY, right, lineY, headerDividerPaint)
        return lineY + 2f
    }

    private fun drawFooter(
        canvas: Canvas,
        left: Float,
        right: Float,
        spec: PdfLayoutSpec,
        pageNumber: Int,
        totalPages: Int
    ) {
        val footerY = spec.pageHeight - spec.marginBottom
        canvas.drawText(context.getString(R.string.app_name), left, footerY, footerPaint)

        val pageText = context.getString(R.string.print_page_number, pageNumber, totalPages)
        val textWidth = footerPaint.measureText(pageText)
        canvas.drawText(pageText, right - textWidth, footerY, footerPaint)
    }

    private fun computeColumnLayout(spec: PdfLayoutSpec): ColumnLayout {
        val left = spec.marginHorizontal
        val dateWidth = 76f
        val dayWidth = 74f
        val nightWidth = 74f
        val gap = 8f

        val dateX = left + 4f
        val dayX = dateX + dateWidth + gap
        val nightX = dayX + dayWidth + gap
        val commentsX = nightX + nightWidth + gap
        val commentsWidth = (spec.pageWidth - spec.marginHorizontal - 4f) - commentsX

        return ColumnLayout(
            dateX = dateX,
            dayX = dayX,
            nightX = nightX,
            commentsX = commentsX,
            commentsWidth = commentsWidth
        )
    }

    private fun isPageInRange(pageRanges: Array<out PageRange>, pageIndex: Int): Boolean {
        return pageRanges.any { range ->
            pageIndex >= range.start && pageIndex <= range.end
        }
    }

    private data class ColumnLayout(
        val dateX: Float,
        val dayX: Float,
        val nightX: Float,
        val commentsX: Float,
        val commentsWidth: Float
    )

    companion object {
        private const val PDF_FILE_NAME = "DriveTime_Logs.pdf"
        private const val ROW_VERTICAL_PADDING = 7f
    }
}

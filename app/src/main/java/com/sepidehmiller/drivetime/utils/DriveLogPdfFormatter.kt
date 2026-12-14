package com.sepidehmiller.drivetime.utils

import com.sepidehmiller.drivetime.data.source.DriveTimeUi
import com.sepidehmiller.drivetime.ui.drivelog.DriveTimeState
import java.util.Locale

data class PrintableDriveLogRow(
    val date: String,
    val dayDuration: String,
    val nightDuration: String,
    val comments: String
)

data class PdfPageContent(
    val pageNumber: Int,
    val includeSummaryHeader: Boolean,
    val rows: List<MeasuredDriveLogRow>
)

data class MeasuredDriveLogRow(
    val row: PrintableDriveLogRow,
    val rowHeight: Float
)

data class PdfLayoutSpec(
    val pageWidth: Float,
    val pageHeight: Float,
    val marginHorizontal: Float = 36f,
    val marginTop: Float = 36f,
    val marginBottom: Float = 36f,
    val reportHeaderHeight: Float = 112f,
    val tableHeaderHeight: Float = 26f,
    val footerHeight: Float = 24f
) {
    val usableBottom: Float
        get() = pageHeight - marginBottom - footerHeight
}

object DriveLogPdfFormatter {

    fun toPrintableRows(state: DriveTimeState.Loaded): List<PrintableDriveLogRow> {
        return state.driveTimes.map { item -> toPrintableRow(item) }
    }

    fun toPrintableRow(item: DriveTimeUi): PrintableDriveLogRow {
        return PrintableDriveLogRow(
            date = item.date,
            dayDuration = formatDuration(item.dayHours, item.dayMinutes),
            nightDuration = formatDuration(item.nightHours, item.nightMinutes),
            comments = item.comments.trim().ifEmpty { "—" }
        )
    }

    fun formatDuration(hoursText: String, minutesText: String): String {
        val hours = hoursText.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val minutes = minutesText.toIntOrNull()?.coerceAtLeast(0) ?: 0
        return when {
            hours == 0 && minutes == 0 -> "—"
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatTotalHours(hours: Double, locale: Locale = Locale.getDefault()): String {
        return String.format(locale, "%.2f", hours)
    }

    fun paginate(
        rows: List<MeasuredDriveLogRow>,
        spec: PdfLayoutSpec
    ): List<PdfPageContent> {
        if (rows.isEmpty()) {
            return listOf(
                PdfPageContent(
                    pageNumber = 1,
                    includeSummaryHeader = true,
                    rows = emptyList()
                )
            )
        }

        val pages = mutableListOf<PdfPageContent>()
        var currentRows = mutableListOf<MeasuredDriveLogRow>()
        var isFirstPage = true
        var currentY = spec.marginTop + spec.reportHeaderHeight + spec.tableHeaderHeight

        for (measuredRow in rows) {
            if (currentRows.isNotEmpty() && currentY + measuredRow.rowHeight > spec.usableBottom) {
                pages.add(
                    PdfPageContent(
                        pageNumber = pages.size + 1,
                        includeSummaryHeader = isFirstPage,
                        rows = currentRows
                    )
                )
                currentRows = mutableListOf()
                isFirstPage = false
                currentY = spec.marginTop + spec.tableHeaderHeight
            }
            currentRows.add(measuredRow)
            currentY += measuredRow.rowHeight
        }

        if (currentRows.isNotEmpty()) {
            pages.add(
                PdfPageContent(
                    pageNumber = pages.size + 1,
                    includeSummaryHeader = isFirstPage,
                    rows = currentRows
                )
            )
        }

        return pages
    }
}

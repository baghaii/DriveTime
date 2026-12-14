package com.sepidehmiller.drivetime.utils

import com.sepidehmiller.drivetime.data.source.DriveTimeUi
import com.sepidehmiller.drivetime.ui.drivelog.DriveTimeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DriveLogPdfFormatterTest {

    @Test
    fun `formatDuration formats combinations and defaults properly`() {
        assertEquals("—", DriveLogPdfFormatter.formatDuration("0", "0"))
        assertEquals("—", DriveLogPdfFormatter.formatDuration("", ""))
        assertEquals("2h", DriveLogPdfFormatter.formatDuration("2", "0"))
        assertEquals("45m", DriveLogPdfFormatter.formatDuration("0", "45"))
        assertEquals("1h 30m", DriveLogPdfFormatter.formatDuration("1", "30"))
        assertEquals("—", DriveLogPdfFormatter.formatDuration("-1", "abc"))
    }

    @Test
    fun `formatTotalHours formats to two decimal places`() {
        assertEquals("12.50", DriveLogPdfFormatter.formatTotalHours(12.5, Locale.US))
        assertEquals("0.00", DriveLogPdfFormatter.formatTotalHours(0.0, Locale.US))
        assertEquals("3.75", DriveLogPdfFormatter.formatTotalHours(3.75, Locale.US))
    }

    @Test
    fun `toPrintableRows trims comments and falls back to em dash when blank`() {
        val state = DriveTimeState.Loaded(
            driveTimes = listOf(
                DriveTimeUi(
                    id = 1,
                    date = "04/12/2026",
                    dayHours = "1",
                    dayMinutes = "15",
                    nightHours = "0",
                    nightMinutes = "0",
                    comments = "  Highway practice  "
                ),
                DriveTimeUi(
                    id = 2,
                    date = "04/13/2026",
                    dayHours = "0",
                    dayMinutes = "0",
                    nightHours = "2",
                    nightMinutes = "5",
                    comments = "   "
                )
            ),
            daySum = 1.25,
            nightSum = 2.0833
        )

        val rows = DriveLogPdfFormatter.toPrintableRows(state)
        assertEquals(2, rows.size)
        assertEquals(
            PrintableDriveLogRow(
                date = "04/12/2026",
                dayDuration = "1h 15m",
                nightDuration = "—",
                comments = "Highway practice"
            ),
            rows[0]
        )
        assertEquals(
            PrintableDriveLogRow(
                date = "04/13/2026",
                dayDuration = "—",
                nightDuration = "2h 5m",
                comments = "—"
            ),
            rows[1]
        )
    }

    @Test
    fun `paginate splits rows across pages and puts summary header only on first page`() {
        // US Letter: 612 x 792
        // Usable bottom = 792 - 36 - 24 = 732
        // Page 1 startY = 36 + 112 + 26 = 174 -> available = 732 - 174 = 558
        // Page 2+ startY = 36 + 26 = 62 -> available = 732 - 62 = 670
        val spec = PdfLayoutSpec(pageWidth = 612f, pageHeight = 792f)
        val row = PrintableDriveLogRow("04/12/2026", "1h", "—", "Practice")
        val measuredRows = List(15) { MeasuredDriveLogRow(row, rowHeight = 100f) }

        val pages = DriveLogPdfFormatter.paginate(measuredRows, spec)

        // Page 1 fits 5 rows (500 <= 558), Page 2 fits 6 rows (600 <= 670), Page 3 fits 4 rows
        assertEquals(3, pages.size)
        assertEquals(1, pages[0].pageNumber)
        assertTrue(pages[0].includeSummaryHeader)
        assertEquals(5, pages[0].rows.size)

        assertEquals(2, pages[1].pageNumber)
        assertFalse(pages[1].includeSummaryHeader)
        assertEquals(6, pages[1].rows.size)

        assertEquals(3, pages[2].pageNumber)
        assertFalse(pages[2].includeSummaryHeader)
        assertEquals(4, pages[2].rows.size)
    }

    @Test
    fun `paginate handles oversized row without infinite loop`() {
        val spec = PdfLayoutSpec(pageWidth = 612f, pageHeight = 792f)
        val normal = MeasuredDriveLogRow(PrintableDriveLogRow("04/12/2026", "1h", "—", "Short"), 50f)
        val huge = MeasuredDriveLogRow(PrintableDriveLogRow("04/13/2026", "1h", "—", "Very long comment"), 900f)

        val pages = DriveLogPdfFormatter.paginate(listOf(normal, huge, normal), spec)

        assertEquals(3, pages.size)
        assertEquals(1, pages[0].rows.size)
        assertEquals(huge, pages[1].rows.single())
        assertEquals(1, pages[2].rows.size)
    }

    @Test
    fun `paginate returns single empty page when rows list is empty`() {
        val spec = PdfLayoutSpec(pageWidth = 612f, pageHeight = 792f)
        val pages = DriveLogPdfFormatter.paginate(emptyList(), spec)

        assertEquals(1, pages.size)
        assertTrue(pages[0].includeSummaryHeader)
        assertTrue(pages[0].rows.isEmpty())
    }
}

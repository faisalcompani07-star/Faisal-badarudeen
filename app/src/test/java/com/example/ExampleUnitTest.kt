package com.example

import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryEntryWithDetails
import com.example.export.DiaryExporter
import com.example.ui.addDaysToKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun wordExport_includesHeadlineHighlightAndBody() {
        val entry = DiaryEntryWithDetails(
            entry = DiaryEntryEntity(
                date = "2026-12-06",
                title = "Morning Walk",
                content = "Peaceful sunrise by the backwaters.",
                location = "Kochi",
                highlight = "Fresh cardamom tea"
            ),
            moments = emptyList(),
            photos = emptyList()
        )
        val doc = DiaryExporter.buildWordDocumentHtml(listOf(entry), "test@gmail.com")
        assertTrue(doc.contains("Date: 2026-12-06"))
        assertTrue(doc.contains("Morning Walk"))
        assertTrue(doc.contains("Fresh cardamom tea"))
        assertTrue(doc.contains("Peaceful sunrise by the backwaters."))
        assertTrue(doc.contains("test@gmail.com"))
    }

    @Test
    fun markdownExport_formatsEntry() {
        val entry = DiaryEntryWithDetails(
            entry = DiaryEntryEntity(
                date = "2026-12-06",
                title = "Evening Notes",
                content = "Finished diary export.",
                location = "Dubai",
                highlight = "Great progress"
            ),
            moments = emptyList(),
            photos = emptyList()
        )
        val md = DiaryExporter.buildMarkdown(listOf(entry))
        assertTrue(md.contains("# 2026-12-06 — Evening Notes"))
        assertTrue(md.contains("Location: Dubai"))
        assertTrue(md.contains("Highlight: Great progress"))
    }

    @Test
    fun addDaysToKey_shiftsDatesCorrectly() {
        assertEquals("2026-12-07", addDaysToKey("2026-12-06", 1))
        assertEquals("2026-12-05", addDaysToKey("2026-12-06", -1))
    }
}

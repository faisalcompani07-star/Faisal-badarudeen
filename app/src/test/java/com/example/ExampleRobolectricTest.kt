package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryEntryWithDetails
import com.example.export.DiaryExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Dinacharyam", appName)
    }

    @Test
    fun `word export includes headline highlight and diary body`() {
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
}

package com.example.export

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.DiaryEntryWithDetails
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiaryExporter {

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun formatLinesToWordParagraphs(text: String): String {
        val lines = text.split(Regex("\\r?\\n"))
        return lines.joinToString("") { line ->
            val safe = escapeXml(line)
            """<p style="margin:6px 0; font-size:11.5pt; line-height:1.6; mso-line-height-rule:exactly; color:#1e293b;">${if (safe.isEmpty()) "&nbsp;" else safe}</p>"""
        }
    }

    fun buildWordDocumentHtml(
        entries: List<DiaryEntryWithDetails>,
        gmailId: String
    ): String {
        val sections = entries.sortedBy { it.entry.date }.joinToString("") { item ->
            val e = item.entry
            val headingText = escapeXml("Date: ${e.date}")
            val todayHeadline = escapeXml(e.title)
            val todayHighlight = escapeXml(e.highlight)
            val locationText = escapeXml(e.location)
            val bodyParagraphs = formatLinesToWordParagraphs(e.content)

            val locationHtml = if (locationText.isNotBlank()) {
                """<p style="font-size:10.5pt; color:#475569; margin:4px 0 8px 0;"><b>Location / സ്ഥലം:</b> $locationText</p>"""
            } else {
                ""
            }

            """
            <div style="margin-bottom:24px; padding-bottom:14px; border-bottom:1.5pt solid #0f766e;">
              <h2 style="font-size:14pt; color:#0f766e; margin:0 0 6px 0;">$headingText</h2>
              <p style="font-size:12pt; color:#0f172a; margin:4px 0;">
                <b>Today's Headline / തലക്കെട്ട്:</b> ${todayHeadline.ifBlank { "-" }}
              </p>
              <p style="font-size:11pt; color:#0f766e; margin:4px 0 8px 0;">
                <b>Today's Highlight / പ്രത്യേക ഓർമ്മ:</b> ${todayHighlight.ifBlank { "-" }}
              </p>
              $locationHtml
              <div style="background:#fefaf0; border:1pt solid #e2e8f0; border-left:3pt solid #e11d48; padding:10px 12px; margin-top:6px;">
                $bodyParagraphs
              </div>
            </div>
            """.trimIndent()
        }

        val nowLabel = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val gmailMeta = if (gmailId.isNotBlank()) " | Gmail: ${escapeXml(gmailId)}" else ""
        val bodyContent = sections.ifBlank { "<p>No diary details written yet.</p>" }

        return """
            <!DOCTYPE html>
            <html xmlns:o="urn:schemas-microsoft-com:office:office"
                  xmlns:w="urn:schemas-microsoft-com:office:word"
                  xmlns="http://www.w3.org/TR/REC-html40">
            <head>
              <meta http-equiv="Content-Type" content="text/html; charset=utf-8" />
              <meta name="ProgId" content="Word.Document" />
              <meta name="Generator" content="Microsoft Word 15" />
              <title>ദിനചര്യം · Daily Diary</title>
              <!--[if gte mso 9]><xml><w:WordDocument><w:View>Print</w:View><w:Zoom>100</w:Zoom></w:WordDocument></xml><![endif]-->
              <style>
                body {
                  font-family: "Noto Sans Malayalam", "Nirmala UI", Calibri, Arial, sans-serif;
                  color: #1e293b;
                  margin: 24px;
                }
                h1 {
                  font-size: 18pt;
                  color: #0f766e;
                  border-bottom: 2pt solid #0f766e;
                  padding-bottom: 6px;
                  margin-bottom: 10px;
                }
              </style>
            </head>
            <body>
              <h1>ദിനചര്യം · Daily Diary</h1>
              <p style="font-size:10pt; color:#64748b; margin-bottom:16px;">
                Exported: ${escapeXml(nowLabel)}$gmailMeta
              </p>
              $bodyContent
            </body>
            </html>
        """.trimIndent()
    }

    fun buildMarkdown(entries: List<DiaryEntryWithDetails>): String {
        if (entries.isEmpty()) return "# ദിനചര്യം · Daily Diary\n\nNo diary entries yet.\n"
        return entries.sortedBy { it.entry.date }.joinToString("\n---\n\n") { item ->
            val e = item.entry
            buildString {
                appendLine("# ${e.date} — ${e.title}")
                appendLine("Location: ${e.location.ifBlank { "-" }}")
                appendLine("Highlight: ${e.highlight.ifBlank { "-" }}")
                appendLine()
                appendLine(e.content)
            }
        }
    }

    fun writeCacheExportAndGetUri(
        context: Context,
        filename: String,
        content: String
    ): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, filename)
        file.writeText(content, Charsets.UTF_8)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun launchEmailWithAttachment(
        context: Context,
        gmailId: String,
        subject: String,
        bodyText: String,
        attachmentUri: Uri,
        mimeType: String
    ): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            if (gmailId.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(gmailId))
            }
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, bodyText)
            putExtra(Intent.EXTRA_STREAM, attachmentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        // Prefer Gmail directly if installed
        val gmailPkg = "com.google.android.gm"
        val pm = context.packageManager
        val isGmailInstalled = try {
            pm.getPackageInfo(gmailPkg, PackageManager.PackageInfoFlags.of(0))
            true
        } catch (_: Throwable) {
            try {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(gmailPkg, 0)
                true
            } catch (_: Throwable) {
                false
            }
        }

        return try {
            if (isGmailInstalled) {
                sendIntent.setPackage(gmailPkg)
                context.startActivity(sendIntent)
            } else {
                val chooser = Intent.createChooser(sendIntent, subject)
                chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(chooser)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }
}

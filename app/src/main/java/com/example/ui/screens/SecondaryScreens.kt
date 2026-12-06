package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DiaryUiState
import com.example.ui.DiaryViewModel
import com.example.ui.components.DiaryBookSheet
import com.example.ui.components.FlipDirection
import com.example.ui.strings.DiaryUiStrings
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.todayDateKey
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarTabScreen(
    uiState: DiaryUiState,
    viewModel: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiaryColors.current
    val isMl = uiState.prefs.language == "ml"
    val cal = remember(uiState.calYear, uiState.calMonth) {
        Calendar.getInstance().apply { set(uiState.calYear, uiState.calMonth, 1) }
    }
    val monthLabel = remember(uiState.calYear, uiState.calMonth, isMl) {
        val locale = if (isMl) Locale("ml", "IN") else Locale.US
        SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
    }
    val startDayOffset = cal.get(Calendar.DAY_OF_WEEK) - 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val weekdayLabels = listOf("S", "M", "T", "W", "T", "F", "S")

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        DiaryBookSheet(
            flipTriggerKey = 0,
            flipDirection = FlipDirection.NONE
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 26.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.prevCalendarMonth() },
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev month")
                }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary
                )
                OutlinedButton(
                    onClick = { viewModel.nextCalendarMonth() },
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
            }

            // Weekday header
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEach { w ->
                    Text(
                        text = w,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            val totalCells = startDayOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c
                        val dayNum = idx - startDayOffset + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val dk = "%04d-%02d-%02d".format(uiState.calYear, uiState.calMonth + 1, dayNum)
                            val isActive = dk == uiState.selectedDate
                            val e = uiState.entriesMap[dk]
                            val hasEntry = e != null && (
                                e.entry.content.isNotBlank() ||
                                    e.entry.title.isNotBlank() ||
                                    e.moments.isNotEmpty()
                                )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isActive) colors.accentTeal
                                        else colors.diaryPaperStrong.copy(alpha = 0.65f)
                                    )
                                    .clickable { viewModel.flipToDate(dk) }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) Color.White else colors.inkPrimary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                !hasEntry -> Color.Transparent
                                                isActive -> Color.White
                                                else -> colors.accentTeal
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTabScreen(
    uiState: DiaryUiState,
    strings: DiaryUiStrings,
    viewModel: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiaryColors.current
    val q = uiState.searchQuery.trim().lowercase()

    val matching = remember(uiState.entriesMap, q) {
        uiState.entriesMap.values
            .sortedByDescending { it.entry.date }
            .filter { item ->
                val e = item.entry
                val hasBody = e.title.isNotBlank() || e.content.isNotBlank() ||
                    e.highlight.isNotBlank() || item.moments.isNotEmpty()
                if (!hasBody) return@filter false
                if (q.isEmpty()) return@filter true
                val hay = "${e.date} ${e.title} ${e.content} ${e.location} ${e.highlight}".lowercase()
                hay.contains(q)
            }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        DiaryBookSheet(flipTriggerKey = 0, flipDirection = FlipDirection.NONE) {
            Text(
                text = strings.searchLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colors.inkMuted,
                modifier = Modifier.padding(bottom = 8.dp, end = 24.dp)
            )

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text(strings.searchPlaceholder, color = colors.inkMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.diaryPaperStrong,
                    unfocusedContainerColor = colors.diaryPaperStrong,
                    focusedBorderColor = colors.accentTeal,
                    unfocusedBorderColor = colors.glassBorder,
                    focusedTextColor = colors.inkPrimary,
                    unfocusedTextColor = colors.inkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("history_search_input")
            )

            if (matching.isEmpty()) {
                Text(
                    text = strings.noMatchingEntries,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            } else {
                matching.forEach { item ->
                    val e = item.entry
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.diaryPaperStrong)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
                            .clickable { viewModel.flipToDate(e.date) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${e.date} · ${e.title.ifBlank { "(No Title)" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val preview = (e.content.ifBlank { e.highlight }).take(95)
                            if (preview.isNotBlank()) {
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpensesTabScreen(
    uiState: DiaryUiState,
    strings: DiaryUiStrings,
    viewModel: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiaryColors.current
    val expenses = uiState.expenses
    val totalAll = remember(expenses) { expenses.sumOf { it.amount } }
    val daySubtotal = remember(expenses, uiState.selectedDate) {
        expenses.filter { it.date == uiState.selectedDate }.sumOf { it.amount }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        DiaryBookSheet(flipTriggerKey = 0, flipDirection = FlipDirection.NONE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 26.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.expensesHeader,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accentTeal.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Total: %.2f".format(totalAll),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentTeal
                    )
                }
            }

            Text(
                text = "Date (${uiState.selectedDate}): %.2f".format(daySubtotal),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            if (expenses.isEmpty()) {
                Text(
                    text = strings.noExpensesYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            } else {
                expenses.forEach { exp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.diaryPaperStrong)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${exp.date} · ${exp.text}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "💸 Expense",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "%.2f".format(exp.amount),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )
                            IconButton(
                                onClick = { viewModel.deleteMoment(exp.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = colors.inkMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryTabScreen(
    uiState: DiaryUiState,
    strings: DiaryUiStrings,
    viewModel: DiaryViewModel,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiaryColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var gmailInput by remember { mutableStateOf(uiState.prefs.gmailId) }
    LaunchedEffect(uiState.prefs.gmailId) {
        if (uiState.prefs.gmailId.isNotBlank() && gmailInput.isBlank()) {
            gmailInput = uiState.prefs.gmailId
        }
    }

    var pendingFileContent by remember { mutableStateOf<String?>(null) }

    val saveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val content = pendingFileContent
        pendingFileContent = null
        if (uri != null && content != null) {
            writeTextToUri(context, uri, content)
            viewModel.triggerPopup(
                title = "✅ File Saved",
                message = "Exported document saved successfully to phone storage."
            )
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = readTextFromUri(context, uri)
            if (text != null) {
                viewModel.restoreFromJson(text)
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.diaryPaperStrong,
        unfocusedContainerColor = colors.diaryPaperStrong,
        focusedBorderColor = colors.accentTeal,
        unfocusedBorderColor = colors.glassBorder,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        DiaryBookSheet(flipTriggerKey = 0, flipDirection = FlipDirection.NONE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 26.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.memoryHeader,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accentTeal.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Unlocked",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentTeal
                    )
                }
            }

            // Phone Memory Backup Section
            DiarySectionCard(label = strings.phoneMemTitle) {
                Text(
                    text = "${uiState.entriesMap.size} day(s) safely persisted on device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val json = viewModel.generateJsonBackup()
                                pendingFileContent = json
                                saveDocLauncher.launch("dinacharyam-phone-${todayDateKey()}.json")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentTeal),
                        modifier = Modifier.testTag("backup_json_button")
                    ) {
                        Text(strings.backupJsonBtn, color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.testTag("restore_json_button")
                    ) {
                        Text(strings.restoreJsonBtn, color = colors.inkPrimary)
                    }
                }
            }

            // Gmail ID Connect & Send Section
            DiarySectionCard(label = strings.gmailSectionTitle) {
                Text(
                    text = strings.gmailSectionDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = gmailInput,
                        onValueChange = { gmailInput = it },
                        placeholder = { Text(strings.gmailPlaceholder, color = colors.inkMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gmail_input")
                    )
                    Button(
                        onClick = { viewModel.saveGmailId(gmailInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentTeal),
                        modifier = Modifier.testTag("connect_gmail_button")
                    ) {
                        Text(strings.connectGmailBtn, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (uiState.prefs.gmailId.isNotBlank()) {
                        "✅ Connected Gmail ID: ${uiState.prefs.gmailId}"
                    } else {
                        "Gmail ID not connected yet."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accentTeal
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.sendJsonToGmail(context) },
                        modifier = Modifier.testTag("send_json_gmail_button")
                    ) {
                        Text(strings.sendJsonGmailBtn, color = colors.inkPrimary)
                    }
                    OutlinedButton(
                        onClick = { viewModel.sendWordToGmail(context) },
                        modifier = Modifier.testTag("send_word_gmail_button")
                    ) {
                        Text(strings.sendWordGmailBtn, color = colors.inkPrimary)
                    }
                }
            }

            // Word Export (.doc) & Markdown Section
            DiarySectionCard(label = strings.wordSectionTitle) {
                Text(
                    text = strings.wordSectionDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val (fname, html) = viewModel.generateWordDocument(allDays = true)
                                pendingFileContent = html
                                saveDocLauncher.launch(fname)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentTeal),
                        modifier = Modifier.testTag("export_all_word_button")
                    ) {
                        Text(strings.exportAllWordBtn, color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val (fname, html) = viewModel.generateWordDocument(allDays = false)
                                pendingFileContent = html
                                saveDocLauncher.launch(fname)
                            }
                        },
                        modifier = Modifier.testTag("export_day_word_button")
                    ) {
                        Text(strings.exportDayWordBtn, color = colors.inkPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val (fname, md) = viewModel.generateMarkdownDocument()
                                pendingFileContent = md
                                saveDocLauncher.launch(fname)
                            }
                        },
                        modifier = Modifier.testTag("export_md_button")
                    ) {
                        Text(strings.exportMdBtn, color = colors.inkPrimary)
                    }
                }
            }

            // Popup Notification & Task Alarm Test Section
            DiarySectionCard(label = strings.popupSectionTitle) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onRequestNotificationPermission()
                            viewModel.triggerPopup(
                                title = "🔔 Popup Ready",
                                message = "Popup notifications work inside Dinacharyam APK."
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentTeal),
                        modifier = Modifier.testTag("test_popup_button")
                    ) {
                        Text(strings.testPopupBtn, color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            onRequestNotificationPermission()
                            viewModel.triggerPopup(
                                title = "⏰ Task Alarm Test",
                                message = "Scheduled task reminder popup test.",
                                clock = "NOW",
                                isAlarm = true
                            )
                        },
                        modifier = Modifier.testTag("test_alarm_button")
                    ) {
                        Text(strings.testAlarmBtn, color = colors.inkPrimary)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

private fun writeTextToUri(context: Context, uri: Uri, content: String) {
    try {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        }
    } catch (_: Throwable) {
    }
}

private fun readTextFromUri(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        }
    } catch (_: Throwable) {
        null
    }
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.DiaryUiState
import com.example.ui.DiaryViewModel
import com.example.ui.addDaysToKey
import com.example.ui.components.DiaryBookSheet
import com.example.ui.components.DiaryTimePickerDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.RuledJournalEditor
import com.example.ui.strings.DiaryUiStrings
import com.example.ui.theme.LocalDiaryColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayDiaryScreen(
    uiState: DiaryUiState,
    strings: DiaryUiStrings,
    viewModel: DiaryViewModel,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiaryColors.current
    val scrollState = rememberScrollState()
    val isMalayalam = uiState.prefs.language == "ml"

    val stripDates = remember(uiState.selectedDate) {
        (-4..3).map { addDaysToKey(uiState.selectedDate, it) }
    }

    var selectedCategory by remember { mutableStateOf("event") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var reminderTime by remember { mutableStateOf("") }
    var momentText by remember { mutableStateOf("") }
    var momentAmount by remember { mutableStateOf("") }
    var alarmEnabled by remember { mutableStateOf(true) }
    var showTimePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addPhotoUris(uris)
        }
    }

    val currentEntryDetails = uiState.entriesMap[uiState.selectedDate]
    val tasks = currentEntryDetails?.moments?.filter { it.category == "task" }.orEmpty()
    val photos = currentEntryDetails?.photos.orEmpty()

    if (showTimePicker) {
        val now = Calendar.getInstance()
        DiaryTimePickerDialog(
            initialHour = now.get(Calendar.HOUR_OF_DAY),
            initialMinute = now.get(Calendar.MINUTE),
            onConfirm = { hm ->
                reminderTime = hm
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp)
    ) {
        // Horizontal Day Strip
        LiquidGlassCard(
            cornerRadius = 20,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(stripDates, key = { it }) { dk ->
                    val isActive = dk == uiState.selectedDate
                    val entry = uiState.entriesMap[dk]
                    val hasData = entry != null && (
                        entry.entry.content.isNotBlank() ||
                            entry.entry.title.isNotBlank() ||
                            entry.moments.isNotEmpty() ||
                            entry.photos.isNotEmpty()
                        )
                    val (wd, dayNum) = remember(dk, isMalayalam) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val parsed = runCatching { sdf.parse(dk) }.getOrNull()
                        val locale = if (isMalayalam) Locale("ml", "IN") else Locale.US
                        val weekday = if (parsed != null) SimpleDateFormat("EEE", locale).format(parsed) else ""
                        val dNum = dk.takeLast(2).trimStart('0').ifEmpty { dk.takeLast(2) }
                        weekday to dNum
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (isActive) colors.accentTeal
                                else colors.diaryPaperStrong.copy(alpha = 0.55f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isActive) Color.White.copy(alpha = 0.65f) else Color.Transparent,
                                shape = RoundedCornerShape(15.dp)
                            )
                            .clickable { viewModel.flipToDate(dk) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("day_pill_$dk")
                    ) {
                        Text(
                            text = wd,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) Color.White.copy(alpha = 0.9f) else colors.inkMuted
                        )
                        Text(
                            text = dayNum,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) Color.White else colors.inkPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !hasData -> Color.Transparent
                                        isActive -> Color.White
                                        else -> colors.accentTeal
                                    }
                                )
                        )
                    }
                }
            }
        }

        // Main 3D Flip Diary Sheet
        DiaryBookSheet(
            flipTriggerKey = uiState.flipTriggerKey,
            flipDirection = uiState.flipDirection,
            onSwipeNext = { viewModel.nextPage() },
            onSwipePrev = { viewModel.prevPage() },
            showCornerPeel = true
        ) {
            // Meta row: date + word count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 26.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📅 ${uiState.selectedDate}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkMuted
                )
                val updSuffix = if (uiState.draft.updatedTimeLabel.isNotBlank()) " · ${uiState.draft.updatedTimeLabel}" else ""
                Text(
                    text = "${strings.savedLabel} · ${uiState.draft.wordCount} ${strings.wordsLabel}$updSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.diaryPaperStrong,
                unfocusedContainerColor = colors.diaryPaperStrong,
                focusedBorderColor = colors.accentTeal,
                unfocusedBorderColor = colors.glassBorder,
                focusedTextColor = colors.inkPrimary,
                unfocusedTextColor = colors.inkPrimary
            )

            // Today's Headline
            OutlinedTextField(
                value = uiState.draft.title,
                onValueChange = { viewModel.updateDraftFields(title = it) },
                placeholder = { Text(strings.headlinePlaceholder, color = colors.inkMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("entry_title_input")
            )

            // Ruled Journal Multi-line Editor
            RuledJournalEditor(
                value = uiState.draft.content,
                onValueChange = { viewModel.updateDraftFields(content = it) },
                placeholder = strings.diaryPlaceholder,
                modifier = Modifier.testTag("entry_content_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Location Section
            DiarySectionCard(label = strings.locationLabel) {
                OutlinedTextField(
                    value = uiState.draft.location,
                    onValueChange = { viewModel.updateDraftFields(location = it) },
                    placeholder = { Text(strings.locationPlaceholder, color = colors.inkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("entry_location_input")
                )
            }

            // Highlight Section
            DiarySectionCard(label = strings.highlightLabel) {
                OutlinedTextField(
                    value = uiState.draft.highlight,
                    onValueChange = { viewModel.updateDraftFields(highlight = it) },
                    placeholder = { Text(strings.highlightPlaceholder, color = colors.inkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("entry_highlight_input")
                )
            }

            // Moments / Tasks / Expenses Section
            DiarySectionCard(label = strings.momentsLabel) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val catDisplay = when (selectedCategory) {
                            "task" -> strings.catTask
                            "expense" -> strings.catExpense
                            "thought" -> strings.catThought
                            else -> strings.catEvent
                        }
                        OutlinedButton(
                            onClick = { categoryExpanded = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("moment_category_button")
                        ) {
                            Text(
                                text = catDisplay,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = colors.inkPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            listOf(
                                "event" to strings.catEvent,
                                "task" to strings.catTask,
                                "expense" to strings.catExpense,
                                "thought" to strings.catThought
                            ).forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedCategory = key
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(52.dp)
                            .testTag("moment_time_button")
                    ) {
                        Text(
                            text = if (reminderTime.isNotBlank()) "⏰ $reminderTime" else "⏰ ${strings.pickTime}",
                            color = colors.inkPrimary,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = momentText,
                        onValueChange = { momentText = it },
                        placeholder = { Text(strings.taskPlaceholder, color = colors.inkMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("moment_text_input")
                    )
                    OutlinedTextField(
                        value = momentAmount,
                        onValueChange = { momentAmount = it },
                        placeholder = { Text(strings.amountPlaceholder, color = colors.inkMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("moment_amount_input")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            alarmEnabled = !alarmEnabled
                            if (alarmEnabled) onRequestNotificationPermission()
                        }
                    ) {
                        Checkbox(
                            checked = alarmEnabled,
                            onCheckedChange = {
                                alarmEnabled = it
                                if (it) onRequestNotificationPermission()
                            },
                            colors = CheckboxDefaults.colors(checkedColor = colors.accentTeal)
                        )
                        Text(
                            text = strings.popupAlarmOn,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkPrimary
                        )
                    }

                    Button(
                        onClick = {
                            if (selectedCategory == "task" && alarmEnabled) {
                                onRequestNotificationPermission()
                            }
                            viewModel.addMoment(
                                category = selectedCategory,
                                text = momentText,
                                reminderTime = reminderTime,
                                amountStr = momentAmount,
                                alarmEnabled = alarmEnabled
                            )
                            momentText = ""
                            momentAmount = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentTeal),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.testTag("add_moment_button")
                    ) {
                        Text(strings.addButton, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Task list right inside diary page (only tasks)
                tasks.forEach { task ->
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.diaryPaperStrong)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = colors.inkPrimary.copy(alpha = if (task.done) 0.6f else 1f)
                            )
                            val timeText = if (task.reminderTime.isNotBlank()) "⏰ ${task.reminderTime}" else "⏰ No time"
                            val alarmText = if (task.alarmEnabled) "Alarm ON" else "Alarm OFF"
                            Text(
                                text = "$timeText · $alarmText",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentTeal
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.toggleTaskAlarm(task) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (task.alarmEnabled) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsOff,
                                    contentDescription = stringResource(R.string.cd_toggle_alarm),
                                    tint = if (task.alarmEnabled) colors.accentTeal else colors.inkMuted
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteMoment(task.id) },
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

            // Photos Section (Zero-permission Photo Picker)
            DiarySectionCard(label = null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.photosLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted
                    )
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.testTag("pick_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colors.inkPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addPhotoButton, color = colors.inkPrimary)
                    }
                }

                if (photos.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        photos.forEach { photo ->
                            AsyncImage(
                                model = File(photo.filePath),
                                contentDescription = stringResource(R.string.cd_diary_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.openLightbox(photo) }
                            )
                        }
                    }
                }
            }
        }

        // Prev / Next Page Footer Navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = { viewModel.prevPage() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("prev_page_button")
            ) {
                Text(strings.prevPage, color = colors.inkPrimary)
            }
            OutlinedButton(
                onClick = { viewModel.nextPage() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("next_page_button")
            ) {
                Text(strings.nextPage, color = colors.inkPrimary)
            }
        }
    }
}

@Composable
fun DiarySectionCard(
    label: String?,
    content: @Composable () -> Unit
) {
    val colors = LocalDiaryColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (colors.isDark) Color.White.copy(alpha = 0.05f)
                else Color.White.copy(alpha = 0.40f)
            )
            .border(1.dp, colors.glassBorder, RoundedCornerShape(16.dp))
            .padding(11.dp)
    ) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = colors.inkMuted,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        content()
    }
}

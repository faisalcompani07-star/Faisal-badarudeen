package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DiaryPhotoEntity
import com.example.ui.PopupAlertState
import com.example.ui.strings.DiaryUiStrings
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.RoseExpense
import java.io.File

@Composable
fun PopupNotificationDialog(
    popup: PopupAlertState,
    strings: DiaryUiStrings,
    onSnooze: () -> Unit,
    onDone: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDiaryColors.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.diaryPaperStrong)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = popup.title,
                    style = MaterialTheme.typography.titleMedium,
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
                        text = popup.clock,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = popup.message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkPrimary
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (popup.isAlarm) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("popup_snooze_button")
                    ) {
                        Text(strings.snoozeBtn, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onDone,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("popup_done_button")
                    ) {
                        Text(strings.doneBtn, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentTeal),
                    modifier = Modifier.testTag("popup_close_button")
                ) {
                    Text(strings.closeBtn, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun PhotoLightboxDialog(
    photo: DiaryPhotoEntity,
    strings: DiaryUiStrings,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDiaryColors.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.diaryPaperStrong)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(22.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = File(photo.filePath),
                contentDescription = stringResource(R.string.cd_diary_photo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseExpense),
                    modifier = Modifier.testTag("lightbox_delete_button")
                ) {
                    Text("Delete")
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentTeal),
                    modifier = Modifier.testTag("lightbox_close_button")
                ) {
                    Text(strings.closeBtn, color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val formatted = "%02d:%02d".format(state.hour, state.minute)
                onConfirm(formatted)
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        text = {
            TimePicker(state = state)
        }
    )
}

package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.TaskAlarmReceiver
import com.example.data.local.DiaryDatabase
import com.example.data.local.DiaryEntryWithDetails
import com.example.data.local.DiaryPhotoEntity
import com.example.data.local.MomentEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPrefs
import com.example.data.repository.DiaryRepository
import com.example.export.DiaryExporter
import com.example.ui.components.FlipDirection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DiaryTab {
    TODAY, CALENDAR, HISTORY, EXPENSES, MEMORY
}

data class PopupAlertState(
    val title: String,
    val message: String,
    val clock: String,
    val isAlarm: Boolean = false,
    val taskItem: MomentEntity? = null
)

data class DraftFields(
    val date: String = "",
    val title: String = "",
    val content: String = "",
    val location: String = "",
    val highlight: String = "",
    val wordCount: Int = 0,
    val updatedTimeLabel: String = ""
)

data class DiaryUiState(
    val selectedDate: String = todayDateKey(),
    val activeTab: DiaryTab = DiaryTab.TODAY,
    val calYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val calMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val searchQuery: String = "",
    val entriesMap: Map<String, DiaryEntryWithDetails> = emptyMap(),
    val expenses: List<MomentEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val draft: DraftFields = DraftFields(),
    val flipTriggerKey: Int = 0,
    val flipDirection: FlipDirection = FlipDirection.NONE,
    val popup: PopupAlertState? = null,
    val lightboxPhoto: DiaryPhotoEntity? = null
)

fun todayDateKey(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

fun addDaysToKey(dateStr: String, offsetDays: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = runCatching { sdf.parse(dateStr) }.getOrNull() ?: Date()
    val cal = Calendar.getInstance().apply {
        time = parsed
        add(Calendar.DAY_OF_MONTH, offsetDays)
    }
    return sdf.format(cal.time)
}

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DiaryDatabase.getInstance(application)
    private val repository = DiaryRepository(application, db.diaryDao())
    private val prefsRepo = UserPreferencesRepository(application)

    private val _selectedDate = MutableStateFlow(todayDateKey())
    private val _activeTab = MutableStateFlow(DiaryTab.TODAY)
    private val _calYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    private val _calMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH))
    private val _searchQuery = MutableStateFlow("")
    private val _draft = MutableStateFlow(DraftFields(date = todayDateKey()))
    private val _flipState = MutableStateFlow(0 to FlipDirection.NONE)
    private val _popup = MutableStateFlow<PopupAlertState?>(null)
    private val _lightboxPhoto = MutableStateFlow<DiaryPhotoEntity?>(null)

    private var saveJob: Job? = null
    private val firedAlarms = mutableSetOf<String>()

    private val entriesMapFlow = repository.allEntries
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val uiState: StateFlow<DiaryUiState> = combine(
        _selectedDate,
        _activeTab,
        _calYear,
        _calMonth,
        _searchQuery,
        entriesMapFlow,
        repository.allExpenses,
        prefsRepo.userPrefs,
        _draft,
        _flipState,
        _popup,
        _lightboxPhoto
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val selDate = values[0] as String
        val tab = values[1] as DiaryTab
        val cy = values[2] as Int
        val cm = values[3] as Int
        val query = values[4] as String
        @Suppress("UNCHECKED_CAST")
        val allList = values[5] as List<DiaryEntryWithDetails>
        @Suppress("UNCHECKED_CAST")
        val expensesList = values[6] as List<MomentEntity>
        val prefs = values[7] as UserPrefs
        val draft = values[8] as DraftFields
        @Suppress("UNCHECKED_CAST")
        val flip = values[9] as Pair<Int, FlipDirection>
        val popup = values[10] as PopupAlertState?
        val photo = values[11] as DiaryPhotoEntity?

        DiaryUiState(
            selectedDate = selDate,
            activeTab = tab,
            calYear = cy,
            calMonth = cm,
            searchQuery = query,
            entriesMap = allList.associateBy { it.entry.date },
            expenses = expensesList,
            prefs = prefs,
            draft = draft,
            flipTriggerKey = flip.first,
            flipDirection = flip.second,
            popup = popup,
            lightboxPhoto = photo
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiaryUiState())

    init {
        viewModelScope.launch {
            combine(_selectedDate, entriesMapFlow) { date, list ->
                date to list.find { it.entry.date == date }
            }.collect { (date, entry) ->
                val currentDraft = _draft.value
                if (currentDraft.date != date) {
                    val e = entry?.entry
                    val contentText = e?.content.orEmpty()
                    _draft.value = DraftFields(
                        date = date,
                        title = e?.title.orEmpty(),
                        content = contentText,
                        location = e?.location.orEmpty(),
                        highlight = e?.highlight.orEmpty(),
                        wordCount = countWords(contentText),
                        updatedTimeLabel = formatUpdatedClock(e?.updatedAt.orEmpty())
                    )
                }
            }
        }

        // Foreground alarm ticker every 15 seconds
        viewModelScope.launch {
            while (isActive) {
                checkDueTaskAlarms()
                delay(15_000L)
            }
        }
    }

    private fun countWords(text: String): Int {
        val trimmed = text.trim()
        return if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
    }

    private fun formatUpdatedClock(iso: String): String {
        if (iso.length >= 16 && iso.contains("T")) {
            return iso.substring(11, 16)
        }
        return ""
    }

    private fun checkDueTaskAlarms() {
        val nowHm = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val today = todayDateKey()
        val todayEntry = uiState.value.entriesMap[today] ?: return
        todayEntry.moments.forEach { moment ->
            if (moment.category == "task" && moment.alarmEnabled && !moment.done && moment.reminderTime == nowHm) {
                val fireKey = "${today}_${moment.id}_$nowHm"
                if (firedAlarms.add(fireKey)) {
                    triggerPopup(
                        title = "⏰ Task Reminder Alarm",
                        message = moment.text.ifBlank { "Scheduled task due now" },
                        clock = nowHm,
                        isAlarm = true,
                        taskItem = moment
                    )
                }
            }
        }
    }

    fun selectTab(tab: DiaryTab) {
        _activeTab.value = tab
    }

    fun flipToDate(nextDate: String, explicitDirection: FlipDirection? = null) {
        val prevDate = _selectedDate.value
        if (nextDate == prevDate) {
            _activeTab.value = DiaryTab.TODAY
            return
        }
        flushDraftImmediate()
        val dir = explicitDirection ?: if (nextDate > prevDate) FlipDirection.NEXT else FlipDirection.PREV
        _selectedDate.value = nextDate
        _flipState.update { (it.first + 1) to dir }
        _activeTab.value = DiaryTab.TODAY
    }

    fun prevPage() {
        val target = addDaysToKey(_selectedDate.value, -1)
        flipToDate(target, FlipDirection.PREV)
    }

    fun nextPage() {
        val target = addDaysToKey(_selectedDate.value, 1)
        flipToDate(target, FlipDirection.NEXT)
    }

    fun updateDraftFields(
        title: String = _draft.value.title,
        content: String = _draft.value.content,
        location: String = _draft.value.location,
        highlight: String = _draft.value.highlight
    ) {
        val currentDate = _selectedDate.value
        _draft.value = _draft.value.copy(
            date = currentDate,
            title = title,
            content = content,
            location = location,
            highlight = highlight,
            wordCount = countWords(content)
        )
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(200L)
            repository.saveEntryFields(currentDate, title, content, location, highlight)
            _draft.update {
                it.copy(updatedTimeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date()))
            }
        }
    }

    private fun flushDraftImmediate() {
        saveJob?.cancel()
        val d = _draft.value
        if (d.date.isNotBlank() && (d.title.isNotBlank() || d.content.isNotBlank() || d.location.isNotBlank() || d.highlight.isNotBlank())) {
            viewModelScope.launch {
                repository.saveEntryFields(d.date, d.title, d.content, d.location, d.highlight)
            }
        }
    }

    fun addMoment(
        category: String,
        text: String,
        reminderTime: String,
        amountStr: String,
        alarmEnabled: Boolean
    ) {
        val amount = amountStr.toDoubleOrNull() ?: 0.0
        if (text.isBlank() && amount <= 0.0) return
        val date = _selectedDate.value
        viewModelScope.launch {
            repository.addMoment(date, category, text.trim(), reminderTime, amount, alarmEnabled)
        }
    }

    fun toggleTaskAlarm(moment: MomentEntity) {
        viewModelScope.launch { repository.toggleTaskAlarm(moment) }
    }

    fun deleteMoment(momentId: String) {
        viewModelScope.launch { repository.deleteMoment(momentId) }
    }

    fun addPhotoUris(uris: List<Uri>) {
        val date = _selectedDate.value
        viewModelScope.launch {
            uris.forEach { uri -> repository.addPhotoFromUri(date, uri) }
        }
    }

    fun openLightbox(photo: DiaryPhotoEntity) {
        _lightboxPhoto.value = photo
    }

    fun closeLightbox() {
        _lightboxPhoto.value = null
    }

    fun deletePhoto(photo: DiaryPhotoEntity) {
        _lightboxPhoto.value = null
        viewModelScope.launch { repository.deletePhoto(photo) }
    }

    fun prevCalendarMonth() {
        var m = _calMonth.value - 1
        var y = _calYear.value
        if (m < 0) {
            m = 11
            y--
        }
        _calMonth.value = m
        _calYear.value = y
    }

    fun nextCalendarMonth() {
        var m = _calMonth.value + 1
        var y = _calYear.value
        if (m > 11) {
            m = 0
            y++
        }
        _calMonth.value = m
        _calYear.value = y
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun toggleTheme() {
        val next = !uiState.value.prefs.isDarkTheme
        viewModelScope.launch { prefsRepo.setDarkTheme(next) }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.prefs.language == "ml") "en" else "ml"
        viewModelScope.launch { prefsRepo.setLanguage(next) }
    }

    fun saveGmailId(email: String) {
        val trimmed = email.trim()
        viewModelScope.launch {
            prefsRepo.setGmailId(trimmed)
            triggerPopup(
                title = "📧 Gmail Backup Connected",
                message = if (trimmed.isNotBlank()) {
                    "Gmail backup ID saved: $trimmed"
                } else {
                    "Gmail ID cleared."
                }
            )
        }
    }

    fun triggerPopup(
        title: String,
        message: String,
        clock: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
        isAlarm: Boolean = false,
        taskItem: MomentEntity? = null
    ) {
        playToneChime()
        TaskAlarmReceiver.showNotification(getApplication(), title.hashCode(), title, message)
        _popup.value = PopupAlertState(
            title = title,
            message = message,
            clock = clock,
            isAlarm = isAlarm,
            taskItem = taskItem
        )
    }

    fun dismissPopup() {
        _popup.value = null
    }

    fun markPopupTaskDone() {
        val item = _popup.value?.taskItem
        _popup.value = null
        if (item != null) {
            viewModelScope.launch { repository.markTaskDone(item) }
        }
    }

    fun snoozePopupTask() {
        val item = _popup.value?.taskItem
        _popup.value = null
        if (item != null) {
            viewModelScope.launch { repository.snoozeTask(item, 5) }
        }
    }

    private fun playToneChime() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
        } catch (_: Throwable) {
        }
    }

    suspend fun generateJsonBackup(): String {
        flushDraftImmediate()
        delay(80)
        return repository.exportToJson()
    }

    fun restoreFromJson(jsonStr: String) {
        viewModelScope.launch {
            val count = runCatching { repository.importFromJson(jsonStr) }.getOrDefault(0)
            triggerPopup(
                title = if (count > 0) "✅ Restored" else "⚠️ Restore Failed",
                message = if (count > 0) {
                    "$count diary day(s) restored to phone memory."
                } else {
                    "Could not parse JSON backup file."
                }
            )
        }
    }

    suspend fun generateWordDocument(allDays: Boolean): Pair<String, String> {
        flushDraftImmediate()
        delay(80)
        val all = repository.getAllEntriesOnce()
        val selected = if (allDays) {
            all.filter {
                val e = it.entry
                e.title.isNotBlank() || e.content.isNotBlank() || e.location.isNotBlank() || e.highlight.isNotBlank()
            }.ifEmpty { all.takeLast(1) }
        } else {
            all.filter { it.entry.date == _selectedDate.value }
        }
        val fname = if (allDays) {
            "Dinacharyam_Diary_${todayDateKey()}.doc"
        } else {
            "Dinacharyam_${_selectedDate.value}.doc"
        }
        val html = DiaryExporter.buildWordDocumentHtml(selected, uiState.value.prefs.gmailId)
        return fname to html
    }

    suspend fun generateMarkdownDocument(): Pair<String, String> {
        flushDraftImmediate()
        delay(80)
        val all = repository.getAllEntriesOnce()
        val fname = "dinacharyam-diary-${todayDateKey()}.md"
        return fname to DiaryExporter.buildMarkdown(all)
    }

    fun sendJsonToGmail(context: Context) {
        viewModelScope.launch {
            val json = generateJsonBackup()
            val fname = "dinacharyam-backup-${todayDateKey()}.json"
            val uri = DiaryExporter.writeCacheExportAndGetUri(context, fname, json)
            val gmail = uiState.value.prefs.gmailId
            val ok = DiaryExporter.launchEmailWithAttachment(
                context = context,
                gmailId = gmail,
                subject = "ദിനചര്യം Daily Diary - Memory Backup (${todayDateKey()})",
                bodyText = "Attached is your Dinacharyam Daily Diary JSON backup (${todayDateKey()}).",
                attachmentUri = uri,
                mimeType = "application/json"
            )
            if (!ok) {
                triggerPopup("📧 Email App Not Found", "No email app available to send $fname.")
            }
        }
    }

    fun sendWordToGmail(context: Context) {
        viewModelScope.launch {
            val (fname, html) = generateWordDocument(allDays = true)
            val uri = DiaryExporter.writeCacheExportAndGetUri(context, fname, html)
            val gmail = uiState.value.prefs.gmailId
            val ok = DiaryExporter.launchEmailWithAttachment(
                context = context,
                gmailId = gmail,
                subject = "ദിനചര്യം Daily Diary - Word Export (${todayDateKey()})",
                bodyText = "Attached is your Dinacharyam Daily Diary Word document ($fname).",
                attachmentUri = uri,
                mimeType = "application/msword"
            )
            if (!ok) {
                triggerPopup("📧 Email App Not Found", "No email app available to send $fname.")
            }
        }
    }
}

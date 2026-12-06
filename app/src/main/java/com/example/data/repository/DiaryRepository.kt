package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.alarm.AlarmScheduler
import com.example.data.local.DiaryDao
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryEntryWithDetails
import com.example.data.local.DiaryPhotoEntity
import com.example.data.local.MomentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiaryRepository(
    private val context: Context,
    private val dao: DiaryDao
) {
    val allEntries: Flow<List<DiaryEntryWithDetails>> = dao.observeAllEntries()
    val allExpenses: Flow<List<MomentEntity>> = dao.observeAllExpenses()

    private fun nowIso(): String {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    }

    private suspend fun ensureEntryExists(date: String) {
        if (dao.getEntryByDate(date) == null) {
            dao.upsertEntry(DiaryEntryEntity(date = date, updatedAt = nowIso()))
        }
    }

    suspend fun saveEntryFields(
        date: String,
        title: String,
        content: String,
        location: String,
        highlight: String
    ) {
        dao.upsertEntry(
            DiaryEntryEntity(
                date = date,
                title = title,
                content = content,
                location = location,
                highlight = highlight,
                updatedAt = nowIso()
            )
        )
    }

    suspend fun addMoment(
        date: String,
        category: String,
        text: String,
        reminderTime: String,
        amount: Double,
        alarmEnabled: Boolean
    ) {
        ensureEntryExists(date)
        val id = "m-${System.currentTimeMillis()}"
        val activeAlarm = category == "task" && alarmEnabled
        val moment = MomentEntity(
            id = id,
            date = date,
            category = category,
            text = text.ifBlank { category },
            reminderTime = reminderTime,
            amount = amount,
            alarmEnabled = activeAlarm,
            done = false
        )
        dao.upsertMoment(moment)
        if (activeAlarm && reminderTime.isNotBlank()) {
            AlarmScheduler.scheduleTaskAlarm(context, id, date, reminderTime, moment.text)
        }
    }

    suspend fun toggleTaskAlarm(moment: MomentEntity) {
        val next = !moment.alarmEnabled
        dao.updateMomentAlarm(moment.id, next)
        if (next && !moment.done && moment.reminderTime.isNotBlank()) {
            AlarmScheduler.scheduleTaskAlarm(context, moment.id, moment.date, moment.reminderTime, moment.text)
        } else {
            AlarmScheduler.cancelTaskAlarm(context, moment.id)
        }
    }

    suspend fun markTaskDone(moment: MomentEntity) {
        dao.updateMomentDone(moment.id, done = true, alarmEnabled = false)
        AlarmScheduler.cancelTaskAlarm(context, moment.id)
    }

    suspend fun snoozeTask(moment: MomentEntity, minutes: Int = 5) {
        val nextMs = System.currentTimeMillis() + minutes * 60_000L
        val nextHm = SimpleDateFormat("HH:mm", Locale.US).format(Date(nextMs))
        dao.updateMomentTime(moment.id, nextHm)
        AlarmScheduler.scheduleTaskAlarm(context, moment.id, moment.date, nextHm, moment.text)
    }

    suspend fun deleteMoment(momentId: String) {
        dao.deleteMomentById(momentId)
        AlarmScheduler.cancelTaskAlarm(context, momentId)
    }

    suspend fun addPhotoFromUri(date: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            ensureEntryExists(date)
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext false
            val original = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext false

            val maxDim = 1280
            val w = original.width
            val h = original.height
            val scaled = if (w > maxDim || h > maxDim) {
                val (nw, nh) = if (w > h) {
                    maxDim to ((h.toFloat() * maxDim) / w).toInt().coerceAtLeast(1)
                } else {
                    ((w.toFloat() * maxDim) / h).toInt().coerceAtLeast(1) to maxDim
                }
                Bitmap.createScaledBitmap(original, nw, nh, true)
            } else {
                original
            }

            val dir = File(context.filesDir, "diary_photos").apply { mkdirs() }
            val outFile = File(dir, "${date}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()

            dao.insertPhoto(DiaryPhotoEntity(date = date, filePath = outFile.absolutePath))
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun deletePhoto(photo: DiaryPhotoEntity) = withContext(Dispatchers.IO) {
        dao.deletePhotoById(photo.id)
        try {
            File(photo.filePath).delete()
        } catch (_: Throwable) {
        }
    }

    suspend fun getAllEntriesOnce(): List<DiaryEntryWithDetails> = dao.getAllEntriesOnce()

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val entries = dao.getAllEntriesOnce()
        val root = JSONObject()
        entries.forEach { item ->
            val e = item.entry
            val obj = JSONObject().apply {
                put("date", e.date)
                put("title", e.title)
                put("content", e.content)
                put("location", e.location)
                put("highlight", e.highlight)
                put("updatedAt", e.updatedAt)

                val momentsArr = JSONArray()
                item.moments.forEach { m ->
                    momentsArr.put(
                        JSONObject().apply {
                            put("id", m.id)
                            put("text", m.text)
                            put("category", m.category)
                            put("reminderTime", m.reminderTime)
                            put("amount", m.amount.toString())
                            put("alarmEnabled", m.alarmEnabled)
                            put("done", m.done)
                        }
                    )
                }
                put("moments", momentsArr)

                val photosArr = JSONArray()
                item.photos.forEach { p ->
                    val f = File(p.filePath)
                    if (f.exists()) {
                        val bytes = f.readBytes()
                        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        photosArr.put("data:image/jpeg;base64,$b64")
                    }
                }
                put("photos", photosArr)
            }
            root.put(e.date, obj)
        }
        root.toString(2)
    }

    suspend fun importFromJson(jsonStr: String): Int = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonStr)
        val keys = root.keys()
        var importedCount = 0
        val photoDir = File(context.filesDir, "diary_photos").apply { mkdirs() }

        while (keys.hasNext()) {
            val key = keys.next()
            val obj = root.optJSONObject(key) ?: continue
            val date = obj.optString("date", key).ifBlank { key }
            val existing = dao.getEntryByDate(date)

            dao.upsertEntry(
                DiaryEntryEntity(
                    date = date,
                    title = obj.optString("title", existing?.entry?.title ?: ""),
                    content = obj.optString("content", existing?.entry?.content ?: ""),
                    location = obj.optString("location", existing?.entry?.location ?: ""),
                    highlight = obj.optString("highlight", existing?.entry?.highlight ?: ""),
                    updatedAt = obj.optString("updatedAt", nowIso())
                )
            )

            val momentsArr = obj.optJSONArray("moments")
            if (momentsArr != null) {
                for (i in 0 until momentsArr.length()) {
                    val mObj = momentsArr.optJSONObject(i) ?: continue
                    val id = mObj.optString("id", "m-imp-$date-$i-${System.currentTimeMillis()}")
                    val cat = mObj.optString("category", "event")
                    val amt = mObj.optString("amount", "0").toDoubleOrNull()
                        ?: mObj.optDouble("amount", 0.0).let { if (it.isNaN()) 0.0 else it }
                    val remTime = mObj.optString("reminderTime", "")
                    val alarmOn = mObj.optBoolean("alarmEnabled", false)
                    val done = mObj.optBoolean("done", false)
                    val text = mObj.optString("text", cat)

                    dao.upsertMoment(
                        MomentEntity(
                            id = id,
                            date = date,
                            category = cat,
                            text = text,
                            reminderTime = remTime,
                            amount = amt,
                            alarmEnabled = alarmOn,
                            done = done
                        )
                    )
                }
            }

            val photosArr = obj.optJSONArray("photos")
            if (photosArr != null && (existing?.photos?.isEmpty() != false)) {
                for (i in 0 until photosArr.length()) {
                    val dataUri = photosArr.optString(i, "")
                    val base64Part = dataUri.substringAfter("base64,", "")
                    if (base64Part.isNotBlank()) {
                        try {
                            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                            val outFile = File(photoDir, "${date}_imp_${i}_${System.currentTimeMillis()}.jpg")
                            outFile.writeBytes(bytes)
                            dao.insertPhoto(DiaryPhotoEntity(date = date, filePath = outFile.absolutePath))
                        } catch (_: Throwable) {
                        }
                    }
                }
            }

            importedCount++
        }
        importedCount
    }
}

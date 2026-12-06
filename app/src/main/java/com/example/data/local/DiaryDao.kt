package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {

    @Transaction
    @Query("SELECT * FROM diary_entries ORDER BY date DESC")
    fun observeAllEntries(): Flow<List<DiaryEntryWithDetails>>

    @Transaction
    @Query("SELECT * FROM diary_entries ORDER BY date ASC")
    suspend fun getAllEntriesOnce(): List<DiaryEntryWithDetails>

    @Transaction
    @Query("SELECT * FROM diary_entries WHERE date = :date LIMIT 1")
    suspend fun getEntryByDate(date: String): DiaryEntryWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: DiaryEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMoment(moment: MomentEntity)

    @Query("DELETE FROM moments WHERE id = :momentId")
    suspend fun deleteMomentById(momentId: String)

    @Query("UPDATE moments SET alarmEnabled = :enabled WHERE id = :momentId")
    suspend fun updateMomentAlarm(momentId: String, enabled: Boolean)

    @Query("UPDATE moments SET done = :done, alarmEnabled = :alarmEnabled WHERE id = :momentId")
    suspend fun updateMomentDone(momentId: String, done: Boolean, alarmEnabled: Boolean)

    @Query("UPDATE moments SET reminderTime = :newTime WHERE id = :momentId")
    suspend fun updateMomentTime(momentId: String, newTime: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: DiaryPhotoEntity): Long

    @Query("DELETE FROM diary_photos WHERE id = :photoId")
    suspend fun deletePhotoById(photoId: Long)

    @Query("SELECT * FROM moments WHERE category = 'expense' ORDER BY date DESC, createdAt DESC")
    fun observeAllExpenses(): Flow<List<MomentEntity>>
}

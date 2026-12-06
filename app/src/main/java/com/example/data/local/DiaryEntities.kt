package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey val date: String, // yyyy-MM-dd
    val title: String = "",
    val content: String = "",
    val location: String = "",
    val highlight: String = "",
    val updatedAt: String = ""
)

@Entity(
    tableName = "moments",
    foreignKeys = [
        ForeignKey(
            entity = DiaryEntryEntity::class,
            parentColumns = ["date"],
            childColumns = ["date"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("date")]
)
data class MomentEntity(
    @PrimaryKey val id: String,
    val date: String,
    val category: String, // event, task, expense, thought
    val text: String,
    val reminderTime: String = "",
    val amount: Double = 0.0,
    val alarmEnabled: Boolean = false,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "diary_photos",
    foreignKeys = [
        ForeignKey(
            entity = DiaryEntryEntity::class,
            parentColumns = ["date"],
            childColumns = ["date"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("date")]
)
data class DiaryPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class DiaryEntryWithDetails(
    @Embedded val entry: DiaryEntryEntity,
    @Relation(
        parentColumn = "date",
        entityColumn = "date"
    )
    val moments: List<MomentEntity>,
    @Relation(
        parentColumn = "date",
        entityColumn = "date"
    )
    val photos: List<DiaryPhotoEntity>
)

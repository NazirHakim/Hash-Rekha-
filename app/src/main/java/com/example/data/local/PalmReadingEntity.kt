package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "palm_readings")
data class PalmReadingEntity(
    @PrimaryKey val id: String,
    val createdAtMillis: Long,
    val profileName: String,
    val primaryHand: String,
    val isSample: Boolean,
    val leftPhotoPath: String,
    val rightPhotoPath: String,
    val reportJson: String
)

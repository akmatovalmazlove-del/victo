package com.stepflow.pedometer.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val dateIso: String,
    val steps: Int,
    val goal: Int,
    val updatedAtMillis: Long
)

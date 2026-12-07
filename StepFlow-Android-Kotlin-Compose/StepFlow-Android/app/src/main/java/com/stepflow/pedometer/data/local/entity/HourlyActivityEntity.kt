package com.stepflow.pedometer.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "hourly_activity",
    primaryKeys = ["dateEpochDay", "hour"]
)
data class HourlyActivityEntity(
    val dateEpochDay: Long,
    val hour: Int,
    val steps: Int
)

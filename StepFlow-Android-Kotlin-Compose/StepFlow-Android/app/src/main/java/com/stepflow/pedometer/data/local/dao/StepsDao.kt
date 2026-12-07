package com.stepflow.pedometer.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.stepflow.pedometer.data.local.entity.DailyRecordEntity
import com.stepflow.pedometer.data.local.entity.HourlyActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StepsDao {

    @Query("SELECT * FROM daily_records ORDER BY dateEpochDay DESC")
    fun observeAllDailyRecords(): Flow<List<DailyRecordEntity>>

    @Query("SELECT * FROM hourly_activity WHERE dateEpochDay = :dateEpochDay ORDER BY hour ASC")
    fun observeHourlyForDate(dateEpochDay: Long): Flow<List<HourlyActivityEntity>>

    @Query("SELECT * FROM hourly_activity ORDER BY dateEpochDay DESC, hour ASC")
    fun observeAllHourlyActivities(): Flow<List<HourlyActivityEntity>>

    @Query("SELECT COUNT(*) FROM daily_records")
    suspend fun getDailyRecordCount(): Int

    @Query("SELECT * FROM daily_records WHERE dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getDailyRecord(dateEpochDay: Long): DailyRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyRecord(record: DailyRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyRecords(records: List<DailyRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHourlyActivities(items: List<HourlyActivityEntity>)

    @Query("DELETE FROM hourly_activity WHERE dateEpochDay = :dateEpochDay")
    suspend fun deleteHourlyForDate(dateEpochDay: Long)

    @Transaction
    suspend fun replaceDayWithHourly(
        record: DailyRecordEntity,
        hourly: List<HourlyActivityEntity>
    ) {
        upsertDailyRecord(record)
        deleteHourlyForDate(record.dateEpochDay)
        upsertHourlyActivities(hourly)
    }

    @Transaction
    suspend fun replaceHistoryBatch(
        records: List<DailyRecordEntity>,
        hourly: List<HourlyActivityEntity>
    ) {
        upsertDailyRecords(records)
        records.forEach { deleteHourlyForDate(it.dateEpochDay) }
        upsertHourlyActivities(hourly)
    }

    @Query("DELETE FROM daily_records")
    suspend fun clearAllDailyRecords()

    @Query("DELETE FROM hourly_activity")
    suspend fun clearAllHourlyActivities()

    @Transaction
    suspend fun clearAll() {
        clearAllDailyRecords()
        clearAllHourlyActivities()
    }
}

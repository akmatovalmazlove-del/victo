package com.stepflow.pedometer.data.repository

import com.stepflow.pedometer.data.local.dao.StepsDao
import com.stepflow.pedometer.data.local.entity.DailyRecordEntity
import com.stepflow.pedometer.data.local.entity.HourlyActivityEntity
import com.stepflow.pedometer.domain.BishkekTimeProvider
import com.stepflow.pedometer.domain.HistoryGenerator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class StepsRepository(private val stepsDao: StepsDao) {

    fun observeAllDailyRecords(): Flow<List<DailyRecordEntity>> =
        stepsDao.observeAllDailyRecords()

    fun observeHourlyForDate(dateEpochDay: Long): Flow<List<HourlyActivityEntity>> =
        stepsDao.observeHourlyForDate(dateEpochDay)

    fun observeAllHourlyActivities(): Flow<List<HourlyActivityEntity>> =
        stepsDao.observeAllHourlyActivities()

    suspend fun clearAllSteps() {
        stepsDao.clearAll()
    }

    suspend fun updateDaySteps(
        date: LocalDate,
        steps: Int,
        goal: Int
    ) {
        val safeSteps = steps.coerceIn(0, 100000)
        val epochDay = date.toEpochDay()
        val record = DailyRecordEntity(
            dateEpochDay = epochDay,
            dateIso = date.toString(),
            steps = safeSteps,
            goal = goal,
            updatedAtMillis = System.currentTimeMillis()
        )
        val hourlyCounts = HistoryGenerator.distributeStepsAcrossHours(
            totalSteps = safeSteps
        )
        val hourlyEntities = hourlyCounts.mapIndexed { hour, count ->
            HourlyActivityEntity(
                dateEpochDay = epochDay,
                hour = hour,
                steps = count
            )
        }
        stepsDao.replaceDayWithHourly(record, hourlyEntities)
    }

    suspend fun regenerate14Days(dailyGoal: Int) {
        val today = BishkekTimeProvider.todayBishkek()
        val (records, hourly) = HistoryGenerator.generate14DaysHistory(
            today = today,
            dailyGoal = dailyGoal,
            seed = System.currentTimeMillis()
        )
        stepsDao.replaceHistoryBatch(records, hourly)
    }

    suspend fun ensureDayRolloverPreserved(previousEpochDay: Long?, dailyGoal: Int) {
        if (previousEpochDay == null) return
        val existing = stepsDao.getDailyRecord(previousEpochDay) ?: return
        if (existing.goal != dailyGoal && existing.steps == 0) {
            stepsDao.upsertDailyRecord(existing.copy(goal = dailyGoal))
        }
    }
}

package com.stepflow.pedometer.domain

import com.stepflow.pedometer.data.local.entity.DailyRecordEntity
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

data class StepMetrics(
    val steps: Int,
    val calories: Int,
    val distanceMeters: Int,
    val activeMinutes: Int
)

object StepCalculator {

    private val ruLocale = Locale("ru", "RU")

    fun strideFromHeightCm(heightCm: Int): Float {
        val raw = (heightCm * 0.415f) / 100f
        val rounded = (raw * 100f).roundToInt() / 100f
        return rounded.coerceIn(0.60f, 0.90f)
    }

    fun calculateMetrics(
        steps: Int,
        weightKg: Float,
        strideMeters: Float
    ): StepMetrics {
        val safeSteps = steps.coerceAtLeast(0)
        val distanceMeters = (safeSteps * strideMeters).roundToInt()
        val distanceKm = distanceMeters / 1000f
        val calories = (distanceKm * weightKg * 0.72f).roundToInt()
        val activeMinutes = (safeSteps / 104f).roundToInt()

        return StepMetrics(
            steps = safeSteps,
            calories = calories,
            distanceMeters = distanceMeters,
            activeMinutes = activeMinutes
        )
    }

    fun formatSteps(steps: Int): String {
        return NumberFormat.getIntegerInstance(ruLocale).format(steps)
    }

    fun formatDistance(distanceMeters: Int): String {
        return if (distanceMeters < 1000) {
            "$distanceMeters м"
        } else {
            val km = distanceMeters / 1000.0
            String.format(ruLocale, "%.2f км", km)
        }
    }

    fun calculateStreak(
        records: List<DailyRecordEntity>,
        todayEpochDay: Long,
        dailyGoal: Int
    ): Int {
        if (records.isEmpty()) return 0
        val byDay = records.associateBy { it.dateEpochDay }
        val todaySteps = byDay[todayEpochDay]?.steps ?: 0

        var cursor = if (todaySteps >= dailyGoal) {
            todayEpochDay
        } else {
            todayEpochDay - 1L
        }

        var streak = 0
        while (true) {
            val record = byDay[cursor] ?: break
            if (record.steps >= dailyGoal) {
                streak++
                cursor--
            } else {
                break
            }
        }
        return streak
    }

    fun calculateLongestStreak(
        records: List<DailyRecordEntity>,
        dailyGoal: Int
    ): Int {
        if (records.isEmpty()) return 0
        val sorted = records.sortedBy { it.dateEpochDay }
        var best = 0
        var current = 0
        var prevDay: Long? = null

        for (record in sorted) {
            val met = record.steps >= dailyGoal
            if (!met) {
                current = 0
                prevDay = record.dateEpochDay
                continue
            }
            current = if (prevDay != null && record.dateEpochDay == prevDay + 1L) {
                current + 1
            } else {
                1
            }
            if (current > best) best = current
            prevDay = record.dateEpochDay
        }
        return best
    }

    fun averageLastDays(
        records: List<DailyRecordEntity>,
        todayEpochDay: Long,
        days: Int
    ): Int {
        val minEpoch = todayEpochDay - (days - 1L)
        val filtered = records.filter { it.dateEpochDay in minEpoch..todayEpochDay }
        if (filtered.isEmpty()) return 0
        return (filtered.sumOf { it.steps }.toDouble() / filtered.size).roundToInt()
    }
}

package com.stepflow.pedometer.domain

import com.stepflow.pedometer.data.local.entity.DailyRecordEntity
import com.stepflow.pedometer.data.local.entity.HourlyActivityEntity
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object HistoryGenerator {

    private const val SLOT_MINUTES = 5
    const val SLOTS_PER_DAY = 24 * 60 / SLOT_MINUTES // 288 slots (5-minute precision)

    /**
     * Evaluates the deterministic intraday activity curve (0f..1f) at [minute] (0..1440):
     * - 00:00..07:00 -> 0.0
     * - 07:00..08:20 -> rise up to ~0.72, then sharp drop at 08:20
     * - 08:20..13:00 -> gentle moderate level slightly below/around middle (~0.38..0.44)
     * - 13:10..13:20 -> first walking burst (~0.78)
     * - 13:40..13:50 -> second walking burst (~0.80)
     * - 14:00..15:20 -> strictly 0.0
     * - 15:20..16:30 -> climb to main peak (1.0)
     * - 16:30..17:15 -> drop to minimum near zero (~0.03)
     * - 17:15..17:25 -> medium level (~0.48)
     * - after 17:25  -> smooth settle to 0.0
     */
    fun evaluateDayProfileAtMinute(minute: Int): Float {
        val m = minute.toFloat()
        return when {
            m < 420f -> 0f // before 07:00
            m < 490f -> {
                // 07:00 (420) .. 08:10 (490): smooth rise up to 0.74
                val t = (m - 420f) / 70f
                0.74f * smoothStep(t)
            }
            m < 500f -> {
                // 08:10 (490) .. 08:20 (500): drop down at 08:20
                val t = (m - 490f) / 10f
                lerp(0.74f, 0.38f, smoothStep(t))
            }
            m < 780f -> {
                // 08:20 (500) .. 13:00 (780): gentle moderate level slightly below/near middle
                val t = (m - 500f) / 280f
                0.38f + 0.05f * sin(t * PI.toFloat() * 2f)
            }
            m < 790f -> {
                // 13:00 (780) .. 13:10 (790): transition into first walk burst
                val t = (m - 780f) / 10f
                lerp(0.38f, 0.78f, smoothStep(t))
            }
            m <= 800f -> {
                // 13:10 (790) .. 13:20 (800): first walking burst
                val t = (m - 790f) / 10f
                0.78f + 0.04f * sin(t * PI.toFloat())
            }
            m < 810f -> {
                // 13:20 .. 13:30: dip between bursts
                val t = (m - 800f) / 10f
                lerp(0.78f, 0.28f, smoothStep(t))
            }
            m < 820f -> {
                // 13:30 .. 13:40: rise into second burst
                val t = (m - 810f) / 10f
                lerp(0.28f, 0.80f, smoothStep(t))
            }
            m <= 830f -> {
                // 13:40 (820) .. 13:50 (830): second walking burst
                val t = (m - 820f) / 10f
                0.80f + 0.04f * sin(t * PI.toFloat())
            }
            m < 840f -> {
                // 13:50 .. 14:00: drop to 0
                val t = (m - 830f) / 10f
                lerp(0.80f, 0f, smoothStep(t))
            }
            m <= 920f -> 0f // 14:00 (840) .. 15:20 (920): strictly 0
            m <= 990f -> {
                // 15:20 (920) .. 16:30 (990): climb to peak (1.0)
                val t = (m - 920f) / 70f
                lerp(0f, 1.0f, smoothStep(t))
            }
            m <= 1035f -> {
                // 16:30 (990) .. 17:15 (1035): drop to minimum near zero
                val t = (m - 990f) / 45f
                lerp(1.0f, 0.03f, smoothStep(t))
            }
            m < 1040f -> {
                // 17:15 (1035) .. 17:20 (1040): rise to medium level
                val t = (m - 1035f) / 5f
                lerp(0.03f, 0.48f, smoothStep(t))
            }
            m <= 1045f -> 0.48f // 17:20 .. 17:25 (1045): hold medium level
            m <= 1060f -> {
                // 17:25 (1045) .. 17:40 (1060): smooth settle back to 0
                val t = (m - 1045f) / 15f
                lerp(0.48f, 0f, smoothStep(t))
            }
            else -> 0f
        }
    }

    fun exactNormalizedIntradayCurve(): List<Float> {
        return List(SLOTS_PER_DAY) { slot ->
            evaluateDayProfileAtMinute(slot * SLOT_MINUTES)
        }
    }

    fun exactIntradayCurveForSteps(totalSteps: Int): List<Float> {
        return exactNormalizedIntradayCurve()
    }

    /**
     * Aggregates the exact deterministic intraday profile into 24 hourly buckets
     * whose sum equals [totalSteps] without random noise.
     */
    fun distributeStepsAcrossHours(totalSteps: Int): List<Int> {
        val safeTotal = totalSteps.coerceAtLeast(0)
        if (safeTotal == 0) return List(24) { 0 }

        val hourlyWeights = DoubleArray(24) { hour ->
            var sum = 0.0
            for (slotOffset in 0 until (60 / SLOT_MINUTES)) {
                val minute = hour * 60 + slotOffset * SLOT_MINUTES
                sum += evaluateDayProfileAtMinute(minute).toDouble()
            }
            sum
        }

        val weightSum = hourlyWeights.sum().coerceAtLeast(1e-6)
        val hourly = IntArray(24) { hour ->
            ((hourlyWeights[hour] / weightSum) * safeTotal).toInt()
        }

        var remainder = safeTotal - hourly.sum()
        val orderedHours = (0..23).sortedByDescending { hourlyWeights[it] }
        var idx = 0
        while (remainder > 0) {
            hourly[orderedHours[idx % orderedHours.size]]++
            remainder--
            idx++
        }

        return hourly.toList()
    }

    fun generate14DaysHistory(
        today: LocalDate,
        dailyGoal: Int,
        seed: Long = System.currentTimeMillis()
    ): Pair<List<DailyRecordEntity>, List<HourlyActivityEntity>> {
        val random = Random(seed)
        val nowMillis = System.currentTimeMillis()
        val records = mutableListOf<DailyRecordEntity>()
        val hourlyAll = mutableListOf<HourlyActivityEntity>()

        for (offset in 13 downTo 0) {
            val date = today.minusDays(offset.toLong())
            val epochDay = date.toEpochDay()
            val wave = sin(offset * 0.72 + random.nextDouble(-0.2, 0.2)) * 780.0
            val weekendBoost = when (date.dayOfWeek) {
                DayOfWeek.SATURDAY -> 620
                DayOfWeek.SUNDAY -> 280
                else -> 0
            }
            val raw = 9280 + wave.roundToInt() + weekendBoost + random.nextInt(-650, 820)
            val steps = raw.coerceIn(8150, 11400)

            records.add(
                DailyRecordEntity(
                    dateEpochDay = epochDay,
                    dateIso = date.toString(),
                    steps = steps,
                    goal = dailyGoal,
                    updatedAtMillis = nowMillis
                )
            )

            val hourly = distributeStepsAcrossHours(totalSteps = steps)
            hourly.forEachIndexed { hour, hourSteps ->
                hourlyAll.add(
                    HourlyActivityEntity(
                        dateEpochDay = epochDay,
                        hour = hour,
                        steps = hourSteps
                    )
                )
            }
        }

        return records to hourlyAll
    }

    private fun smoothStep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return (1f - cos(c * PI.toFloat())) * 0.5f
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}

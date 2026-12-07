package com.stepflow.pedometer.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object BishkekTimeProvider {

    val zoneId: ZoneId = ZoneId.of("Asia/Bishkek")
    private val ruLocale = Locale("ru", "RU")
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM, EE", ruLocale)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)

    fun nowBishkek(): ZonedDateTime = ZonedDateTime.now(zoneId)

    fun todayBishkek(): LocalDate = LocalDate.now(zoneId)

    fun formatDate(zdt: ZonedDateTime): String {
        return zdt.format(dateFormatter)
    }

    fun formatDate(date: LocalDate): String {
        return date.atStartOfDay(zoneId).format(dateFormatter)
    }

    fun formatTime(zdt: ZonedDateTime): String {
        return zdt.format(timeFormatter)
    }

    fun millisUntilNextMidnight(now: ZonedDateTime = nowBishkek()): Long {
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zoneId)
        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(100L)
    }

    /**
     * Emits the current Asia/Bishkek calendar date immediately, switches right after
     * 00:00 Asia/Bishkek while the app is open, and re-evaluates immediately when
     * [resumeSignals] emits (e.g., returning from background).
     */
    fun bishkekDayFlow(resumeSignals: Flow<Unit>): Flow<LocalDate> = channelFlow {
        send(todayBishkek())

        launch {
            resumeSignals.collectLatest {
                send(todayBishkek())
            }
        }

        launch {
            while (true) {
                val untilMidnight = millisUntilNextMidnight()
                val sleepMs = minOf(untilMidnight + 50L, 30_000L)
                delay(sleepMs)
                send(todayBishkek())
            }
        }
    }.distinctUntilChanged()

    fun liveClockFlow(): Flow<ZonedDateTime> = flow {
        while (true) {
            emit(nowBishkek())
            delay(1_000L)
        }
    }
}

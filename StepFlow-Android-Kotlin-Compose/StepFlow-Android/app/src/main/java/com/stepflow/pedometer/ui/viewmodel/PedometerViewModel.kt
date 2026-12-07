package com.stepflow.pedometer.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stepflow.pedometer.data.local.PedometerDatabase
import com.stepflow.pedometer.data.local.entity.DailyRecordEntity
import com.stepflow.pedometer.data.preferences.AccentPreset
import com.stepflow.pedometer.data.preferences.ThemeMode
import com.stepflow.pedometer.data.preferences.UserPreferences
import com.stepflow.pedometer.data.preferences.UserPreferencesRepository
import com.stepflow.pedometer.data.repository.StepsRepository
import com.stepflow.pedometer.domain.BishkekTimeProvider
import com.stepflow.pedometer.domain.HistoryGenerator
import com.stepflow.pedometer.domain.StepCalculator
import com.stepflow.pedometer.domain.StepMetrics
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class HomePeriod(val label: String) {
    DAY("Д"),
    WEEK("Н"),
    MONTH("М")
}

enum class MyDayTab(val label: String) {
    TODAY("СЕГОДНЯ"),
    USUALLY("ОБЫЧНО")
}

enum class DynamicsRange(val label: String) {
    WEEK("Неделя"),
    MONTH("Месяц"),
    YEAR("Год")
}

data class DailyChartBar(
    val date: LocalDate,
    val shortLabel: String,
    val fullDateLabel: String,
    val steps: Int,
    val calories: Int,
    val distanceMeters: Int,
    val goalMet: Boolean
)

data class PedometerUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val homePeriod: HomePeriod = HomePeriod.DAY,
    val myDayTab: MyDayTab = MyDayTab.TODAY,
    val dynamicsRange: DynamicsRange = DynamicsRange.WEEK,
    val todayDate: LocalDate = BishkekTimeProvider.todayBishkek(),
    val todaySteps: Int = 0,
    val todayMetrics: StepMetrics = StepMetrics(0, 0, 0, 0),
    val periodSteps: Int = 0,
    val periodGoal: Int = 8000,
    val periodMetrics: StepMetrics = StepMetrics(0, 0, 0, 0),
    val currentStreak: Int = 0,
    val avg7Days: Int = 0,
    val avg14Days: Int = 0,
    val totalSteps: Long = 0L,
    val totalCalories: Long = 0L,
    val totalDistanceMeters: Long = 0L,
    val totalActiveMinutes: Long = 0L,
    val startDateFormatted: String = "Нет данных",
    val weeklyBars: List<DailyChartBar> = emptyList(),
    val last14DaysRecords: List<DailyChartBar> = emptyList(),
    val todayIntradayCurve: List<Float> = List(HistoryGenerator.SLOTS_PER_DAY) { 0f },
    val usualIntradayCurve: List<Float> = HistoryGenerator.exactNormalizedIntradayCurve(),
    val dynamicsBars: List<DailyChartBar> = emptyList(),
    val dynamicsAverageSteps: Int = 0
)

class PedometerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PedometerDatabase.getInstance(application)
    private val stepsRepository = StepsRepository(database.stepsDao())
    private val preferencesRepository = UserPreferencesRepository(application)

    private val homePeriodFlow = MutableStateFlow(HomePeriod.DAY)
    private val myDayTabFlow = MutableStateFlow(MyDayTab.TODAY)
    private val dynamicsRangeFlow = MutableStateFlow(DynamicsRange.WEEK)

    private val ruLocale = Locale("ru", "RU")
    private val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EE", ruLocale)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM", ruLocale)
    private val startDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", ruLocale)

    private val resumeRefreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val bishkekTodayFlow: StateFlow<LocalDate> =
        BishkekTimeProvider.bishkekDayFlow(resumeRefreshTrigger)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = BishkekTimeProvider.todayBishkek()
            )

    init {
        viewModelScope.launch {
            val cleanDone = preferencesRepository.isCleanStartDoneFlow.first()
            if (!cleanDone) {
                stepsRepository.clearAllSteps()
                preferencesRepository.markCleanStartDone()
            }

            bishkekTodayFlow.collectLatest { currentDate ->
                val currentEpoch = currentDate.toEpochDay()
                val lastKnownEpoch = preferencesRepository.lastActiveEpochDayFlow.first()
                if (lastKnownEpoch != currentEpoch) {
                    val goal = preferencesRepository.userPreferencesFlow.first().dailyGoal
                    stepsRepository.ensureDayRolloverPreserved(lastKnownEpoch, goal)
                    preferencesRepository.setLastActiveEpochDay(currentEpoch)
                }
            }
        }
    }

    fun onAppForegrounded() {
        resumeRefreshTrigger.tryEmit(Unit)
    }

    val uiState: StateFlow<PedometerUiState> = combine(
        preferencesRepository.userPreferencesFlow,
        stepsRepository.observeAllDailyRecords(),
        homePeriodFlow,
        myDayTabFlow,
        dynamicsRangeFlow,
        bishkekTodayFlow
    ) { values ->
        val prefs = values[0] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val dailyRecords = values[1] as List<DailyRecordEntity>
        val homePeriod = values[2] as HomePeriod
        val myDayTab = values[3] as MyDayTab
        val dynamicsRange = values[4] as DynamicsRange
        val today = values[5] as LocalDate

        buildUiState(
            prefs = prefs,
            records = dailyRecords,
            homePeriod = homePeriod,
            myDayTab = myDayTab,
            dynamicsRange = dynamicsRange,
            today = today
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PedometerUiState()
    )

    private fun buildUiState(
        prefs: UserPreferences,
        records: List<DailyRecordEntity>,
        homePeriod: HomePeriod,
        myDayTab: MyDayTab,
        dynamicsRange: DynamicsRange,
        today: LocalDate
    ): PedometerUiState {
        val todayEpoch = today.toEpochDay()
        val byEpoch = records.associateBy { it.dateEpochDay }

        val todaySteps = byEpoch[todayEpoch]?.steps ?: 0
        val todayMetrics = StepCalculator.calculateMetrics(
            steps = todaySteps,
            weightKg = prefs.weightKg,
            strideMeters = prefs.strideMeters
        )

        val avg7 = StepCalculator.averageLastDays(records, todayEpoch, 7)
        val avg14 = StepCalculator.averageLastDays(records, todayEpoch, 14)

        val periodDaysCount = when (homePeriod) {
            HomePeriod.DAY -> 1
            HomePeriod.WEEK -> 7
            HomePeriod.MONTH -> 30
        }
        val periodRecords = (0 until periodDaysCount).mapNotNull { offset ->
            byEpoch[todayEpoch - offset]
        }
        val periodSteps = if (homePeriod == HomePeriod.DAY) {
            todaySteps
        } else {
            periodRecords.sumOf { it.steps }
        }
        val periodGoal = prefs.dailyGoal * periodDaysCount
        val periodMetrics = StepCalculator.calculateMetrics(
            steps = periodSteps,
            weightKg = prefs.weightKg,
            strideMeters = prefs.strideMeters
        )

        val currentStreak = StepCalculator.calculateStreak(records, todayEpoch, prefs.dailyGoal)

        val weeklyBars = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val steps = byEpoch[d.toEpochDay()]?.steps ?: 0
            val m = StepCalculator.calculateMetrics(steps, prefs.weightKg, prefs.strideMeters)
            DailyChartBar(
                date = d,
                shortLabel = d.format(dayOfWeekFormatter).replaceFirstChar { it.uppercase(ruLocale) }.take(2),
                fullDateLabel = d.format(fullDateFormatter),
                steps = steps,
                calories = m.calories,
                distanceMeters = m.distanceMeters,
                goalMet = steps >= prefs.dailyGoal
            )
        }

        val last14DaysRecords = (0..13).map { offset ->
            val d = today.minusDays(offset.toLong())
            val steps = byEpoch[d.toEpochDay()]?.steps ?: 0
            val m = StepCalculator.calculateMetrics(steps, prefs.weightKg, prefs.strideMeters)
            DailyChartBar(
                date = d,
                shortLabel = d.format(dayOfWeekFormatter).replaceFirstChar { it.uppercase(ruLocale) }.take(2),
                fullDateLabel = if (offset == 0) "Сегодня" else d.format(fullDateFormatter),
                steps = steps,
                calories = m.calories,
                distanceMeters = m.distanceMeters,
                goalMet = steps >= prefs.dailyGoal
            )
        }

        // Exact deterministic intraday curve preserved across midnight rollover
        val todayCurve = HistoryGenerator.exactIntradayCurveForSteps(todaySteps)
        val usualCurve = HistoryGenerator.exactNormalizedIntradayCurve()

        val dynamicsBars = when (dynamicsRange) {
            DynamicsRange.WEEK -> weeklyBars
            DynamicsRange.MONTH -> (29 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong())
                val steps = byEpoch[d.toEpochDay()]?.steps ?: 0
                val m = StepCalculator.calculateMetrics(steps, prefs.weightKg, prefs.strideMeters)
                DailyChartBar(
                    date = d,
                    shortLabel = if (offset % 5 == 0 || offset == 0) d.dayOfMonth.toString() else "",
                    fullDateLabel = d.format(fullDateFormatter),
                    steps = steps,
                    calories = m.calories,
                    distanceMeters = m.distanceMeters,
                    goalMet = steps >= prefs.dailyGoal
                )
            }
            DynamicsRange.YEAR -> {
                val monthFormatter = DateTimeFormatter.ofPattern("LLL", ruLocale)
                (11 downTo 0).map { mOffset ->
                    val monthStart = today.minusMonths(mOffset.toLong()).withDayOfMonth(1)
                    val monthEnd = monthStart.plusMonths(1).minusDays(1)
                    val matching = records.filter {
                        it.dateEpochDay in monthStart.toEpochDay()..monthEnd.toEpochDay()
                    }
                    val avgSteps = if (matching.isEmpty()) 0 else matching.sumOf { it.steps } / matching.size
                    val m = StepCalculator.calculateMetrics(avgSteps, prefs.weightKg, prefs.strideMeters)
                    DailyChartBar(
                        date = monthStart,
                        shortLabel = monthStart.format(monthFormatter).replace(".", "").take(3),
                        fullDateLabel = monthStart.format(DateTimeFormatter.ofPattern("LLLL yyyy", ruLocale)),
                        steps = avgSteps,
                        calories = m.calories,
                        distanceMeters = m.distanceMeters,
                        goalMet = avgSteps >= prefs.dailyGoal
                    )
                }
            }
        }

        val nonZeroDynamics = dynamicsBars.filter { it.steps > 0 }
        val dynamicsAvg = if (nonZeroDynamics.isEmpty()) 0 else {
            nonZeroDynamics.sumOf { it.steps } / nonZeroDynamics.size
        }

        val totalSteps = records.sumOf { it.steps.toLong() }
        val totalMetrics = StepCalculator.calculateMetrics(
            steps = totalSteps.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            weightKg = prefs.weightKg,
            strideMeters = prefs.strideMeters
        )

        val earliestRecord = records.minByOrNull { it.dateEpochDay }
        val startDateFormatted = if (earliestRecord == null) {
            "Нет данных"
        } else {
            LocalDate.ofEpochDay(earliestRecord.dateEpochDay).format(startDateFormatter)
        }

        return PedometerUiState(
            isLoading = false,
            preferences = prefs,
            homePeriod = homePeriod,
            myDayTab = myDayTab,
            dynamicsRange = dynamicsRange,
            todayDate = today,
            todaySteps = todaySteps,
            todayMetrics = todayMetrics,
            periodSteps = periodSteps,
            periodGoal = periodGoal,
            periodMetrics = periodMetrics,
            currentStreak = currentStreak,
            avg7Days = avg7,
            avg14Days = avg14,
            totalSteps = totalSteps,
            totalCalories = totalMetrics.calories.toLong(),
            totalDistanceMeters = totalMetrics.distanceMeters.toLong(),
            totalActiveMinutes = totalMetrics.activeMinutes.toLong(),
            startDateFormatted = startDateFormatted,
            weeklyBars = weeklyBars,
            last14DaysRecords = last14DaysRecords,
            todayIntradayCurve = todayCurve,
            usualIntradayCurve = usualCurve,
            dynamicsBars = dynamicsBars,
            dynamicsAverageSteps = dynamicsAvg
        )
    }

    fun selectHomePeriod(period: HomePeriod) {
        homePeriodFlow.value = period
    }

    fun selectMyDayTab(tab: MyDayTab) {
        myDayTabFlow.value = tab
    }

    fun selectDynamicsRange(range: DynamicsRange) {
        dynamicsRangeFlow.value = range
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch {
            preferencesRepository.setAccentPreset(preset)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
        }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setUserName(name)
        }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyGoal(goal)
        }
    }

    fun updateTodaySteps(steps: Int) {
        viewModelScope.launch {
            val goal = uiState.value.preferences.dailyGoal
            stepsRepository.updateDaySteps(BishkekTimeProvider.todayBishkek(), steps, goal)
        }
    }

    fun updateDaySteps(date: LocalDate, steps: Int) {
        viewModelScope.launch {
            val goal = uiState.value.preferences.dailyGoal
            stepsRepository.updateDaySteps(date, steps, goal)
        }
    }

    fun regenerate14Days() {
        viewModelScope.launch {
            val goal = uiState.value.preferences.dailyGoal
            stepsRepository.regenerate14Days(goal)
        }
    }

    fun resetAllSteps() {
        viewModelScope.launch {
            stepsRepository.clearAllSteps()
        }
    }

    fun updateBodyMetrics(
        weightKg: Float,
        heightCm: Int,
        strideMeters: Float
    ) {
        viewModelScope.launch {
            preferencesRepository.updateBodyMetrics(weightKg, heightCm, strideMeters)
        }
    }

    fun buildShareSummary(): String {
        val state = uiState.value
        val goal = state.preferences.dailyGoal.coerceAtLeast(1)
        val percent = ((state.todaySteps.toFloat() / goal) * 100f).toInt()
        val distanceText = StepCalculator.formatDistance(state.todayMetrics.distanceMeters)
        val dateText = BishkekTimeProvider.formatDate(BishkekTimeProvider.nowBishkek())
        return buildString {
            appendLine("StepFlow — мой прогресс за $dateText")
            appendLine("Шаги сегодня: ${StepCalculator.formatSteps(state.todaySteps)} из ${StepCalculator.formatSteps(goal)} ($percent%)")
            appendLine("Дистанция: $distanceText · Калории: ${state.todayMetrics.calories} ккал · Активность: ${state.todayMetrics.activeMinutes} мин")
            append("Серия дней: ${state.currentStreak}")
        }
    }
}

package com.stepflow.pedometer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stepflow.pedometer.domain.StepCalculator
import com.stepflow.pedometer.ui.components.ActivityBarChart
import com.stepflow.pedometer.ui.components.IntradayActivityCanvasChart
import com.stepflow.pedometer.ui.components.SegmentedSelector
import com.stepflow.pedometer.ui.components.StepFlowCard
import com.stepflow.pedometer.ui.components.StepFlowTopBar
import com.stepflow.pedometer.ui.theme.LocalStepFlowColors
import com.stepflow.pedometer.ui.viewmodel.DynamicsRange
import com.stepflow.pedometer.ui.viewmodel.MyDayTab
import com.stepflow.pedometer.ui.viewmodel.PedometerUiState

@Composable
fun StatsScreen(
    uiState: PedometerUiState,
    onSelectMyDayTab: (MyDayTab) -> Unit,
    onSelectDynamicsRange: (DynamicsRange) -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    var selectedDynamicsIndex by remember(uiState.dynamicsRange, uiState.todayDate) {
        mutableStateOf<Int?>(null)
    }

    val curvePoints = if (uiState.myDayTab == MyDayTab.TODAY) {
        uiState.todayIntradayCurve
    } else {
        uiState.usualIntradayCurve
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        StepFlowTopBar(
            title = "Статистика",
            onProfileClick = onOpenProfile
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Мой день (СЕГОДНЯ / ОБЫЧНО)
            item {
                StepFlowCard {
                    Text(
                        text = "Мой день",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SegmentedSelector(
                        options = MyDayTab.entries,
                        selected = uiState.myDayTab,
                        labelProvider = { it.label },
                        onSelect = onSelectMyDayTab
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    IntradayActivityCanvasChart(curvePoints = curvePoints)
                }
            }

            // 2. Динамика (Неделя / Месяц / Год)
            item {
                val inspectedBar = selectedDynamicsIndex?.let { uiState.dynamicsBars.getOrNull(it) }
                val avgMetrics = StepCalculator.calculateMetrics(
                    steps = uiState.dynamicsAverageSteps,
                    weightKg = uiState.preferences.weightKg,
                    strideMeters = uiState.preferences.strideMeters
                )

                StepFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Динамика",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (inspectedBar != null) {
                                "${inspectedBar.fullDateLabel}: ${StepCalculator.formatSteps(inspectedBar.steps)}"
                            } else {
                                "Ср.: ${StepCalculator.formatSteps(uiState.dynamicsAverageSteps)}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.accentPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    SegmentedSelector(
                        options = DynamicsRange.entries,
                        selected = uiState.dynamicsRange,
                        labelProvider = { it.label },
                        onSelect = {
                            selectedDynamicsIndex = null
                            onSelectDynamicsRange(it)
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    ActivityBarChart(
                        bars = uiState.dynamicsBars,
                        dailyGoal = uiState.preferences.dailyGoal,
                        selectedIndex = selectedDynamicsIndex,
                        onBarSelected = { selectedDynamicsIndex = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "В среднем: ${StepCalculator.formatSteps(avgMetrics.steps)} шагов",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary
                        )
                        Text(
                            text = "${avgMetrics.calories} ккал · ${StepCalculator.formatDistance(avgMetrics.distanceMeters)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // 3. Итоги
            item {
                StepFlowCard {
                    Text(
                        text = "Итоги",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SummaryRow(
                        label = "Всего шагов",
                        value = StepCalculator.formatSteps(uiState.totalSteps.toInt())
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SummaryRow(
                        label = "Общая дистанция",
                        value = StepCalculator.formatDistance(uiState.totalDistanceMeters.toInt())
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SummaryRow(
                        label = "Сожжено калорий",
                        value = "${StepCalculator.formatSteps(uiState.totalCalories.toInt())} ккал"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SummaryRow(
                        label = "Активное время",
                        value = "${uiState.totalActiveMinutes} мин"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
                    SummaryRow(
                        label = "Дата начала отсчёта",
                        value = uiState.startDateFormatted
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val colors = LocalStepFlowColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.textPrimary
        )
    }
}

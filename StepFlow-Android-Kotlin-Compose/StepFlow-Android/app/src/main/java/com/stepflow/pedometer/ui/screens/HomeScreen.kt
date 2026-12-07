package com.stepflow.pedometer.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stepflow.pedometer.domain.BishkekTimeProvider
import com.stepflow.pedometer.domain.StepCalculator
import com.stepflow.pedometer.ui.components.ActivityBarChart
import com.stepflow.pedometer.ui.components.CircularStepRing
import com.stepflow.pedometer.ui.components.HomeTopBar
import com.stepflow.pedometer.ui.components.SegmentedSelector
import com.stepflow.pedometer.ui.components.StepFlowCard
import com.stepflow.pedometer.ui.theme.LocalStepFlowColors
import com.stepflow.pedometer.ui.viewmodel.HomePeriod
import com.stepflow.pedometer.ui.viewmodel.PedometerUiState

@Composable
fun HomeScreen(
    uiState: PedometerUiState,
    shareSummaryProvider: () -> String,
    onSelectPeriod: (HomePeriod) -> Unit,
    onOpenProfile: () -> Unit,
    onTriggerHiddenConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    val context = LocalContext.current
    var selectedBarIndex by remember { mutableStateOf<Int?>(6) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }

    val heroTitle = when (uiState.homePeriod) {
        HomePeriod.DAY -> "Сегодня"
        HomePeriod.WEEK -> "За неделю"
        HomePeriod.MONTH -> "За месяц"
    }

    fun shareProgress() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "StepFlow — прогресс активности")
            putExtra(Intent.EXTRA_TEXT, shareSummaryProvider())
        }
        val chooser = Intent.createChooser(sendIntent, "Поделиться прогрессом")
        context.startActivity(chooser)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        HomeTopBar(
            onProfileClick = onOpenProfile,
            onShareClick = ::shareProgress
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SegmentedSelector(
                    options = HomePeriod.entries,
                    selected = uiState.homePeriod,
                    labelProvider = { it.label },
                    onSelect = onSelectPeriod
                )
            }

            // Hero progress card ("Сегодня" 5-tap secret trigger, no "Цель:" text beside title)
            item {
                StepFlowCard {
                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val now = System.currentTimeMillis()
                            tapCount = if (now - lastTapTimeMs <= 1600L) tapCount + 1 else 1
                            lastTapTimeMs = now
                            if (tapCount >= 5) {
                                tapCount = 0
                                onTriggerHiddenConfig()
                            }
                        }
                    )
                    Text(
                        text = BishkekTimeProvider.formatDate(uiState.todayDate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularStepRing(
                            steps = uiState.periodSteps,
                            goal = uiState.periodGoal,
                            subtitle = "из ${StepCalculator.formatSteps(uiState.periodGoal)} шагов"
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactMetricTile(
                            icon = Icons.Rounded.Whatshot,
                            iconTint = colors.streak,
                            value = "${uiState.currentStreak} дн.",
                            label = "Streak",
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetricTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            iconTint = colors.accentPrimary,
                            value = "${uiState.periodMetrics.calories}",
                            label = "ккал",
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetricTile(
                            icon = Icons.Rounded.Route,
                            iconTint = colors.accentPrimary,
                            value = StepCalculator.formatDistance(uiState.periodMetrics.distanceMeters),
                            label = "дистанция",
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetricTile(
                            icon = Icons.Rounded.AccessTime,
                            iconTint = colors.accentSecondary,
                            value = "${uiState.periodMetrics.activeMinutes}",
                            label = "минут",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Weekly Activity Bar Chart (last block on HomeScreen)
            item {
                val activeBar = selectedBarIndex?.let { uiState.weeklyBars.getOrNull(it) }
                StepFlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Активность за неделю",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        if (activeBar != null) {
                            Text(
                                text = "${activeBar.fullDateLabel}: ${StepCalculator.formatSteps(activeBar.steps)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.accentPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    ActivityBarChart(
                        bars = uiState.weeklyBars,
                        dailyGoal = uiState.preferences.dailyGoal,
                        selectedIndex = selectedBarIndex,
                        onBarSelected = { selectedBarIndex = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMetricTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.background)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

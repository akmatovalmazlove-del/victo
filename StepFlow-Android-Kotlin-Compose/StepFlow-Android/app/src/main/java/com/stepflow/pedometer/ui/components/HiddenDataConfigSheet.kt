package com.stepflow.pedometer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.stepflow.pedometer.ui.theme.LocalStepFlowColors
import com.stepflow.pedometer.ui.viewmodel.DailyChartBar
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenDataConfigSheet(
    todaySteps: Int,
    last14Days: List<DailyChartBar>,
    onApplyTodaySteps: (Int) -> Unit,
    onUpdateDaySteps: (LocalDate, Int) -> Unit,
    onRegenerate14Days: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalStepFlowColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var todayInput by remember(todaySteps) { mutableStateOf(todaySteps.toString()) }

    val dayEdits = remember(last14Days) {
        mutableStateMapOf<LocalDate, String>().apply {
            last14Days.forEach { put(it.date, it.steps.toString()) }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accentPrimary,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.accentPrimary,
        unfocusedLabelColor = colors.textSecondary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Калибровка данных",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )

            // 1. Ручной ввод шагов за Сегодня
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.background,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1. Шаги за «Сегодня»",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = todayInput,
                            onValueChange = { value ->
                                todayInput = value.filter { it.isDigit() }.take(6)
                            },
                            label = { Text("Шаги сегодня") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = todayInput.toIntOrNull() ?: return@Button
                                onApplyTodaySteps(parsed)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentPrimary,
                                contentColor = colors.background
                            )
                        ) {
                            Text("Применить")
                        }
                    }
                }
            }

            // 2. История за 14 дней
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.background,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. История за 14 дней",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )

                    OutlinedButton(
                        onClick = onRegenerate14Days,
                        border = BorderStroke(1.dp, colors.accentPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Сгенерировать 14 дней (>= 8 000)",
                            color = colors.accentPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    HorizontalDivider(color = colors.border)

                    last14Days.forEach { day ->
                        val currentValue = dayEdits[day.date] ?: day.steps.toString()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = day.fullDateLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.width(84.dp)
                            )
                            OutlinedTextField(
                                value = currentValue,
                                onValueChange = { value ->
                                    dayEdits[day.date] = value.filter { it.isDigit() }.take(6)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val parsed = dayEdits[day.date]?.toIntOrNull() ?: return@TextButton
                                    onUpdateDaySteps(day.date, parsed)
                                }
                            ) {
                                Text("Ок", color = colors.accentPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.stepflow.pedometer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.stepflow.pedometer.data.preferences.AccentPreset
import com.stepflow.pedometer.data.preferences.ThemeMode
import com.stepflow.pedometer.data.preferences.UserPreferences
import com.stepflow.pedometer.domain.StepCalculator
import com.stepflow.pedometer.ui.components.StepFlowCard
import com.stepflow.pedometer.ui.theme.LocalStepFlowColors
import java.util.Locale

private enum class ActiveSettingsDialog {
    STEP_COUNTER,
    GENERAL,
    BODY_PARAMS,
    NOTIFICATIONS,
    RESET_CONFIRM
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onClose: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdateBodyMetrics: (weightKg: Float, heightCm: Int, strideMeters: Float) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onResetAllSteps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    var activeDialog by remember { mutableStateOf<ActiveSettingsDialog?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Bar with Close "×" and "Настройки"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Закрыть настройки",
                    tint = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile summary header ("Руслан")
            item {
                StepFlowCard(onClick = { activeDialog = ActiveSettingsDialog.GENERAL }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.accentPrimary.copy(alpha = 0.14f))
                                .border(1.dp, colors.accentPrimary.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preferences.userName,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Цель ${StepCalculator.formatSteps(preferences.dailyGoal)} шагов · ${preferences.weightKg.toInt()} кг",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                }
            }

            // Section: Внешний вид
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Внешний вид",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    StepFlowCard {
                        // 3 Theme Cards: Система / Темная / Светлая
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemeCardOption(
                                title = "Система",
                                selected = preferences.themeMode == ThemeMode.SYSTEM,
                                previewBackground = if (colors.isDark) Color(0xFF141E24) else Color(0xFFE9EFF4),
                                previewSplit = true,
                                onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeCardOption(
                                title = "Темная",
                                selected = preferences.themeMode == ThemeMode.DARK,
                                previewBackground = Color(0xFF080D10),
                                previewSplit = false,
                                onClick = { onSelectTheme(ThemeMode.DARK) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeCardOption(
                                title = "Светлая",
                                selected = preferences.themeMode == ThemeMode.LIGHT,
                                previewBackground = Color(0xFFF4F7F9),
                                previewSplit = false,
                                onClick = { onSelectTheme(ThemeMode.LIGHT) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Row of colored accent dots
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val dotColor = Color(if (colors.isDark) preset.darkHex else preset.lightHex)
                                val isSelected = preferences.accentPreset == preset
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.dp,
                                            color = if (isSelected) colors.textPrimary else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .clickable { onSelectAccent(preset) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section: Общее
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Общее",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    StepFlowCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.DirectionsWalk,
                            title = "Настройка счетчика шагов",
                            subtitle = "Цель ${StepCalculator.formatSteps(preferences.dailyGoal)} · сброс данных",
                            onClick = { activeDialog = ActiveSettingsDialog.STEP_COUNTER }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                        SettingsActionRow(
                            icon = Icons.Rounded.Settings,
                            title = "Общее",
                            subtitle = "Профиль ${preferences.userName}",
                            onClick = { activeDialog = ActiveSettingsDialog.GENERAL }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                        SettingsActionRow(
                            icon = Icons.Rounded.AccessibilityNew,
                            title = "Параметры тела",
                            subtitle = "${preferences.heightCm} см · ${preferences.weightKg.toInt()} кг · шаг ${String.format(Locale.US, "%.2f", preferences.strideMeters)} м",
                            onClick = { activeDialog = ActiveSettingsDialog.BODY_PARAMS }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.border)
                        SettingsActionRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Уведомления",
                            subtitle = if (preferences.notificationsEnabled) "Включены" else "Выключены",
                            onClick = { activeDialog = ActiveSettingsDialog.NOTIFICATIONS }
                        )
                    }
                }
            }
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

    when (activeDialog) {
        ActiveSettingsDialog.STEP_COUNTER -> {
            var goalInput by remember { mutableStateOf(preferences.dailyGoal.toString()) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = colors.card,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary,
                title = { Text("Настройка счетчика шагов") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = goalInput,
                            onValueChange = { goalInput = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text("Дневная цель шагов") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { activeDialog = ActiveSettingsDialog.RESET_CONFIRM },
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Сбросить шаги")
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val parsed = (goalInput.toIntOrNull() ?: preferences.dailyGoal).coerceIn(1000, 50000)
                            onUpdateDailyGoal(parsed)
                            activeDialog = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.background
                        )
                    ) {
                        Text("Сохранить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Закрыть", color = colors.textSecondary)
                    }
                }
            )
        }

        ActiveSettingsDialog.GENERAL -> {
            var nameInput by remember { mutableStateOf(preferences.userName) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = colors.card,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary,
                title = { Text("Общее") },
                text = {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(30) },
                        label = { Text("Имя профиля") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onUpdateUserName(nameInput)
                            activeDialog = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.background
                        )
                    ) {
                        Text("Сохранить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Отмена", color = colors.textSecondary)
                    }
                }
            )
        }

        ActiveSettingsDialog.BODY_PARAMS -> {
            var weightInput by remember { mutableStateOf(preferences.weightKg.toInt().toString()) }
            var heightInput by remember { mutableStateOf(preferences.heightCm.toString()) }
            var strideInput by remember { mutableStateOf(String.format(Locale.US, "%.2f", preferences.strideMeters)) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = colors.card,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary,
                title = { Text("Параметры тела") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Вес (кг)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { c -> c.isDigit() }.take(3)
                                heightInput = filtered
                                filtered.toIntOrNull()?.takeIf { it in 120..225 }?.let { h ->
                                    strideInput = String.format(Locale.US, "%.2f", StepCalculator.strideFromHeightCm(h))
                                }
                            },
                            label = { Text("Рост (см)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = strideInput,
                            onValueChange = { raw ->
                                strideInput = raw.replace(',', '.').filter { it.isDigit() || it == '.' }.take(4)
                            },
                            label = { Text("Длина шага (м)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val w = (weightInput.toFloatOrNull() ?: preferences.weightKg).coerceIn(35f, 200f)
                            val h = (heightInput.toIntOrNull() ?: preferences.heightCm).coerceIn(120, 225)
                            val s = (strideInput.toFloatOrNull() ?: preferences.strideMeters).coerceIn(0.50f, 1.10f)
                            onUpdateBodyMetrics(w, h, s)
                            activeDialog = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.background
                        )
                    ) {
                        Text("Сохранить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Отмена", color = colors.textSecondary)
                    }
                }
            )
        }

        ActiveSettingsDialog.NOTIFICATIONS -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = colors.card,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary,
                title = { Text("Уведомления") },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Напоминания о дневной цели",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = onSetNotificationsEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.background,
                                checkedTrackColor = colors.accentPrimary
                            )
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Готово", color = colors.accentPrimary)
                    }
                }
            )
        }

        ActiveSettingsDialog.RESET_CONFIRM -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = colors.card,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary,
                title = { Text("Сбросить шаги?") },
                text = {
                    Text("Все пройденные шаги, история по дням, почасовая разбивка и серия будут полностью очищены.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            activeDialog = null
                            onResetAllSteps()
                        }
                    ) {
                        Text("Сбросить", color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Отмена", color = colors.textSecondary)
                    }
                }
            )
        }

        null -> Unit
    }
}

@Composable
private fun ThemeCardOption(
    title: String,
    selected: Boolean,
    previewBackground: Color,
    previewSplit: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.background,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.accentPrimary else colors.border
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(previewBackground)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.TopEnd
            ) {
                if (previewSplit) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(Color(0xFF080D10))
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(Color(0xFFF4F7F9))
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.accentPrimary else Color.Transparent)
                        .border(
                            width = 1.5.dp,
                            color = if (selected) colors.accentPrimary else colors.textSecondary,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) colors.accentPrimary else colors.textPrimary
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalStepFlowColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accentPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary
        )
    }
}

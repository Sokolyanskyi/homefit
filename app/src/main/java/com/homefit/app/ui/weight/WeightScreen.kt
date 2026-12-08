package com.homefit.app.ui.weight

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingFlat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homefit.app.data.db.entities.WeightEntryEntity
import com.homefit.app.domain.weight.WeightTips
import com.homefit.app.ui.motion.components.CountUpText
import com.homefit.app.ui.motion.staggerIn
import com.homefit.app.ui.theme.Fit
import com.homefit.app.util.Formatters
import java.time.LocalDate

/** Диапазон графика в месяцах; null — вся история. */
private val ranges = listOf(1, 3, 6, null)

private fun rangeLabel(m: Int?): String = when (m) {
    1 -> "1 мес"
    3 -> "3 мес"
    6 -> "6 мес"
    else -> "Всё"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightScreen() {
    val vm: WeightViewModel = viewModel()
    val state by vm.state.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<WeightEntryEntity?>(null) }
    var rangeMonths by remember { mutableStateOf<Int?>(3) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        if (state.loading) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Fit.Space.xl, end = Fit.Space.xl, top = Fit.Space.m,
                bottom = Fit.navBarClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(Modifier.staggerIn(0)) {
                    Text(
                        "Вес",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Недельный контроль веса тела",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Текущий вес и динамика — тёмная hero-карточка
            item {
                CurrentWeightCard(state = state, modifier = Modifier.staggerIn(1))
            }

            // CTA записи веса
            item {
                AddWeightCta(
                    hasTodayEntry = state.hasTodayEntry,
                    onAdd = { showAddDialog = true },
                    modifier = Modifier.staggerIn(2),
                )
            }

            // График: от двух точек; меньше — подсказка
            item {
                val chartPoints = chartPointsFor(state.entries, rangeMonths)
                if (chartPoints.size >= 2) {
                    ChartCard(
                        points = chartPoints,
                        selectedRange = rangeMonths,
                        onRangeSelect = { rangeMonths = it },
                        modifier = Modifier.staggerIn(3),
                    )
                } else {
                    EmptyChartHint(modifier = Modifier.staggerIn(3))
                }
            }

            // Напоминание по понедельникам
            item {
                ReminderCard(
                    enabled = state.remindersEnabled,
                    onToggle = { vm.setRemindersEnabled(it) },
                    modifier = Modifier.staggerIn(4),
                )
            }

            // Советы: что добавить, что убрать, что попробовать
            item {
                TipsCard(tips = vm.tips(), modifier = Modifier.staggerIn(5))
            }

            // История
            if (state.entries.isNotEmpty()) {
                item {
                    Text(
                        "История",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.staggerIn(6),
                    )
                }
                items(state.entries.reversed(), key = { it.id }) { entry ->
                    HistoryRow(
                        entry = entry,
                        // Список по возрастанию времени: предыдущая — та, что раньше по времени.
                        previous = state.entries.takeWhile { it.id != entry.id }.lastOrNull(),
                        onDelete = { deleteTarget = entry },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddWeightDialog(
            hasTodayEntry = state.hasTodayEntry,
            suggested = state.currentWeightKg,
            onSave = {
                vm.addWeight(it)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить запись?") },
            text = {
                Text(
                    "Запись от ${Formatters.dateShort(Formatters.toLocalDate(target.recordedAt))}, " +
                        Formatters.weightKg(target.weightKg)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteEntry(target)
                    deleteTarget = null
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
            },
        )
    }
}

/** Точки графика для выбранного диапазона; в узком диапазоне мало точек — расширяем до всей истории. */
private fun chartPointsFor(
    entries: List<WeightEntryEntity>,
    rangeMonths: Int?,
): List<Pair<LocalDate, Float>> {
    if (rangeMonths == null) return entries.map { Formatters.toLocalDate(it.recordedAt) to it.weightKg }
    val since = LocalDate.now().minusMonths(rangeMonths.toLong())
    val filtered = entries.filter { Formatters.toLocalDate(it.recordedAt) >= since }
    val chosen = if (filtered.size >= 2) filtered else entries
    return chosen.map { Formatters.toLocalDate(it.recordedAt) to it.weightKg }
}

/** Hero-карточка «текущий вес»: крупное значение и две дельты справа. */
@Composable
private fun CurrentWeightCard(state: WeightUiState, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(Fit.card)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Текущий вес",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f),
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    if (state.currentWeightKg != null) {
                        // Целая часть — count-up с overshoot, «кг» — рядом.
                        CountUpText(
                            value = (state.currentWeightKg * 10).toInt(),
                            format = { v ->
                                val whole = v / 10
                                val tenth = (v % 10).toInt()
                                "$whole,${tenth}"
                            },
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    } else {
                        Text(
                            "—",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                    Text(
                        " кг",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Text(
                    when {
                        state.lastEntryAt != null ->
                            "последняя запись ${Formatters.dateShort(Formatters.toLocalDate(state.lastEntryAt))}" +
                                " · ${Formatters.pluralize(state.entries.size, "запись", "записи", "записей")}"
                        else -> "записей пока нет — начни сегодня"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DeltaPill(state.weekDeltaKg, "за нед.")
                DeltaPill(state.totalDeltaKg, "всего")
            }
        }
    }
}

/** Пилюля дельты: зелёная при снижении, коралловая при росте, серая в нуле. */
@Composable
private fun DeltaPill(delta: Float?, suffix: String) {
    val container = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.10f)
    val content = MaterialTheme.colorScheme.onTertiaryContainer
    val onCard = MaterialTheme.colorScheme.tertiaryContainer
    Surface(shape = Fit.pill, color = container) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            when {
                delta == null -> {}
                delta < -0.05f -> Icon(
                    Icons.AutoMirrored.Outlined.TrendingDown,
                    contentDescription = "Снижение",
                    tint = Fit.readableOn(onCard, MaterialTheme.colorScheme.tertiary, content),
                    modifier = Modifier.size(15.dp),
                )
                delta > 0.05f -> Icon(
                    Icons.AutoMirrored.Outlined.TrendingUp,
                    contentDescription = "Рост",
                    tint = Fit.readableOn(onCard, MaterialTheme.colorScheme.error, content),
                    modifier = Modifier.size(15.dp),
                )
                else -> Icon(
                    Icons.AutoMirrored.Outlined.TrendingFlat,
                    contentDescription = "Без изменений",
                    tint = content,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = if (delta != null) Formatters.deltaKg(delta) + " кг $suffix" else "— $suffix",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = content,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

/** Лаймовый CTA записи веса с круглой тёмной кнопкой-плюсом справа. */
@Composable
private fun AddWeightCta(
    hasTodayEntry: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(Fit.pill)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onAdd),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (hasTodayEntry) "Изменить вес за сегодня" else "Записать вес",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
                .size(40.dp)
                .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = "Добавить вес",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun ChartCard(
    points: List<Pair<LocalDate, Float>>,
    selectedRange: Int?,
    onRangeSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = Fit.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Динамика веса",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ranges.forEach { r ->
                    FilterChip(
                        selected = selectedRange == r,
                        onClick = { onRangeSelect(r) },
                        label = { Text(rangeLabel(r)) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            WeightChart(points = points, modifier = Modifier.fillMaxWidth().height(210.dp))
        }
    }
}

@Composable
private fun EmptyChartHint(modifier: Modifier = Modifier) {
    Card(
        shape = Fit.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Outlined.MonitorWeight,
                contentDescription = null,
                tint = Fit.accentText(),
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Здесь появится график",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Записывай вес раз в неделю — по двум точкам уже видно динамику.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Напоминание о взвешивании: переключатель недельного уведомления. */
@Composable
private fun ReminderCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = Fit.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(
                Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    "Напоминание о весе",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    "Каждый понедельник в 9:00, если вес ещё не записан",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = "Напоминание о весе" },
            )
        }
    }
}

/** Советы: что добавить (зелёный), что убрать (коралл), что попробовать (акцент). */
@Composable
private fun TipsCard(tips: List<WeightTips.Tip>, modifier: Modifier = Modifier) {
    Card(
        shape = Fit.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.TipsAndUpdates,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    "Советы под твой тренд",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            tips.forEachIndexed { index, tip ->
                if (index > 0) Spacer(Modifier.height(12.dp))
                val cardBg = MaterialTheme.colorScheme.secondaryContainer
                val accent = when (tip.kind) {
                    WeightTips.Kind.ADD -> Fit.readableOn(
                        cardBg, MaterialTheme.colorScheme.tertiary,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    WeightTips.Kind.AVOID -> Fit.readableOn(
                        cardBg, MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    WeightTips.Kind.TRY -> Fit.accentTextOn(cardBg)
                }
                val icon = when (tip.kind) {
                    WeightTips.Kind.ADD -> Icons.Outlined.AddCircle
                    WeightTips.Kind.AVOID -> Icons.Outlined.RemoveCircleOutline
                    WeightTips.Kind.TRY -> Icons.Outlined.SelfImprovement
                }
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(accent.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 10.dp),
                    ) {
                        Text(
                            tip.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            tip.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Строка истории: дата, вес, дельта к предыдущей записи и удаление. */
@Composable
private fun HistoryRow(
    entry: WeightEntryEntity,
    previous: WeightEntryEntity?,
    onDelete: () -> Unit,
) {
    Card(
        shape = Fit.cardSmall,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                val date = Formatters.toLocalDate(entry.recordedAt)
                Text(
                    "${Formatters.dateShort(date)} · ${Formatters.weekdayShort(date)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                // Дельта к предыдущей записи — смысл есть только там, где она есть.
                previous?.let { prev ->
                    val delta = entry.weightKg - prev.weightKg
                    if (kotlin.math.abs(delta) > 0.001f) {
                        val down = delta < 0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (down) Icons.AutoMirrored.Outlined.TrendingDown else Icons.AutoMirrored.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = if (down) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                Formatters.deltaKg(delta) + " кг",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (down) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 3.dp),
                            )
                        }
                    }
                }
            }
            Text(
                Formatters.weightKg(entry.weightKg),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Удалить запись",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Диалог записи веса: числовое поле с прошлым значением в подсказке. */
@Composable
private fun AddWeightDialog(
    hasTodayEntry: Boolean,
    suggested: Float?,
    onSave: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(suggested?.let { Formatters.weightNum(it) } ?: "") }
    val parsed = text.replace(',', '.').toFloatOrNull()
    val valid = parsed != null && parsed in 30f..300f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (hasTodayEntry) "Изменить вес за сегодня" else "Записать вес") },
        text = {
            Column {
                Text(
                    "Сегодня, ${Formatters.dateShort(LocalDate.now())}. Лучше взвешиваться утром, натощак.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        // Только цифры, точка и запятая — остальное молча не вводится.
                        text = input.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                    },
                    label = { Text("Вес, кг") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = text.isNotEmpty() && !valid,
                    supportingText = {
                        if (text.isNotEmpty() && !valid) {
                            Text("Введи вес от 30 до 300 кг")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onSave) },
                enabled = valid,
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

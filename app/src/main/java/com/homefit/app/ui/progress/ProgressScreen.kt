package com.homefit.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homefit.app.ui.components.ExercisePickerDialog
import com.homefit.app.ui.components.LoadingState
import com.homefit.app.ui.theme.Fit
import com.homefit.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen() {
    val vm: ProgressViewModel = viewModel()
    val state by vm.state.collectAsState()
    var showExercisePicker by remember { mutableStateOf(false) }

    val selectedExercise = state.exercises.firstOrNull { it.id == state.selectedExerciseId }

    Scaffold(
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text("Прогресс") }, windowInsets = WindowInsets(0, 0, 0, 0)) },
    ) { padding ->
        LazyColumn(
            // Контент заходит под плавающий навбар (прозрачный вырез под FAB).
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 16.dp,
                bottom = com.homefit.app.ui.theme.Fit.navBarClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.loading) {
                item(key = "loading") { LoadingState(Modifier.fillMaxWidth()) }
            }
            // Тренировки по неделям
            item {
                Card(shape = com.homefit.app.ui.theme.Fit.card, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Тренировки по неделям", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Последние 8 недель",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        BarChart(
                            values = state.weeks.map { it.count },
                            highlightLast = true,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            state.weeks.forEach { week ->
                                Text(
                                    week.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // График по упражнению
            item {
                Card(shape = com.homefit.app.ui.theme.Fit.card, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showExercisePicker = true },
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Прогресс по упражнению", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    selectedExercise?.name ?: "Выбери упражнение",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Fit.accentText(),
                                )
                            }
                            Icon(
                                Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Выбрать упражнение",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (state.chartPoints.isEmpty()) {
                            Text(
                                "Пока нет данных — выполни упражнение хотя бы раз.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else {
                            Text(
                                state.chartCaption,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            LineChart(
                                values = state.chartPoints.map { it.value },
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(
                                "Тренировок: ${state.chartPoints.size} · " +
                                    "${Formatters.dateShort(state.chartPoints.first().date)} — " +
                                    Formatters.dateShort(state.chartPoints.last().date),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            // Личные рекорды
            item {
                Card(shape = com.homefit.app.ui.theme.Fit.card, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Личные рекорды", style = MaterialTheme.typography.titleMedium)
                        if (state.prs.isEmpty()) {
                            Text(
                                "Рекорды появятся после первых тренировок.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        state.prs.forEach { pr ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Outlined.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        pr.exerciseName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        Formatters.dateShort(pr.date),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(shape = Fit.pill, color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text(
                                        pr.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            exercises = state.performed,
            emptyText = "Пока нет выполненных упражнений — они появятся после первой тренировки.",
            onPick = { exercise ->
                showExercisePicker = false
                vm.selectExercise(exercise.id)
            },
            onDismiss = { showExercisePicker = false },
        )
    }
}

package com.homefit.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavController
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.ui.components.EmptyState
import com.homefit.app.ui.components.LoadingState
import com.homefit.app.ui.theme.Fit
import com.homefit.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(navController: NavController, workoutId: Long) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application
    val vm: WorkoutDetailViewModel = viewModel(
        key = "workout-$workoutId",
        factory = viewModelFactory {
            initializer { WorkoutDetailViewModel(app, workoutId) }
        },
    )
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    // JSON собран — открываем системное сохранение файла сразу, без второго тапа.
    val saver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportTo(uri) else Unit
    }
    LaunchedEffect(state.exportJson) {
        if (state.exportJson != null) saver.launch(vm.suggestedFileName())
    }
    LaunchedEffect(state.exported) {
        if (state.exported) snackbar.showSnackbar("Тренировка сохранена в JSON")
    }
    LaunchedEffect(state.exportError) {
        state.exportError?.let { snackbar.showSnackbar(it) }
    }

    Scaffold(
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(state.workout?.name ?: "Тренировка") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { vm.prepareExport() },
                        enabled = !state.loading && !state.exporting,
                    ) {
                        Icon(
                            Icons.Outlined.IosShare,
                            contentDescription = "Сохранить тренировку в JSON",
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.loading) {
                item(key = "loading") { LoadingState(Modifier.fillMaxWidth()) }
            }
            if (!state.loading && state.workout == null) {
                item(key = "not-found") {
                    EmptyState(
                        title = "Тренировка не найдена",
                        subtitle = "Возможно, она удалена из истории.",
                    )
                }
            }
            state.workout?.let { workout ->
                item {
                    Card(Modifier.fillMaxWidth(), shape = Fit.card) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                Formatters.workoutDate(workout.startedAt),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                "Длительность: ${Formatters.duration(state.durationSeconds)} · " +
                                    "объём: ${Formatters.volumeWithUnit(state.totalVolume)}" +
                                    (if (state.totalSeconds > 0) " · под нагрузкой: ${Formatters.duration(state.totalSeconds.toLong())}" else ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(state.groups, key = { it.exercise?.id ?: it.sets.firstOrNull()?.id ?: -1L }) { group ->
                Card(Modifier.fillMaxWidth(), shape = Fit.card) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            group.exercise?.name ?: "Упражнение",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        group.sets.forEachIndexed { index, set ->
                            val text = when (group.exercise?.kind ?: ExerciseKind.REPS) {
                                ExerciseKind.TIME -> "${set.seconds ?: 0} с"
                                ExerciseKind.REPS -> "${set.reps ?: 0} повт."
                                ExerciseKind.WEIGHT_REPS -> {
                                    val weightPart = set.weight?.takeIf { it > 0f }
                                        ?.let { " · ${Formatters.weight(it)} кг" } ?: ""
                                    "${set.reps ?: 0} повт.$weightPart"
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${index + 1}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                Text(text, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

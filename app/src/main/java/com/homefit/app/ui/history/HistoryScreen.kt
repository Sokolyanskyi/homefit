package com.homefit.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.navigation.NavController
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.ui.Routes
import com.homefit.app.ui.components.EmptyState
import com.homefit.app.ui.components.LoadingState
import com.homefit.app.ui.motion.components.HoldIconButton
import com.homefit.app.ui.motion.pressScale
import com.homefit.app.ui.motion.rememberPressSource
import com.homefit.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(navController: NavController) {
    val vm: HistoryViewModel = viewModel()
    val state by vm.state.collectAsState()

    Scaffold(
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text("История") }, windowInsets = WindowInsets(0, 0, 0, 0)) },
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
            if (state.items.isEmpty() && !state.loading) {
                item {
                    EmptyState(
                        title = "История пуста",
                        subtitle = "Заверши первую тренировку — она появится здесь.",
                        icon = Icons.Outlined.History,
                    )
                }
            }
            items(state.items, key = { it.workout.id }) { item ->
                val pressSrc = rememberPressSource()
                Card(
                    onClick = { navController.navigate(Routes.workoutDetail(item.workout.id)) },
                    shape = com.homefit.app.ui.theme.Fit.card,
                    interactionSource = pressSrc,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(pressSrc),
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                        ) {
                            Text(
                                item.workout.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                Formatters.workoutDate(item.workout.startedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "${Formatters.duration(item.durationSeconds)} · ${Formatters.setsCount(item.setsCount)} · " +
                                    "объём ${Formatters.volumeWithUnit(item.volume)}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        // Необратимое действие — удержание вместо диалога.
                        HoldIconButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = "Удалить тренировку",
                            onConfirm = { vm.deleteWorkout(item.workout.id) },
                        )
                    }
                }
            }
        }
    }
}

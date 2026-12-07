package com.homefit.app.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.domain.model.MuscleGroups
import com.homefit.app.ui.components.ExerciseDetailSheet
import com.homefit.app.ui.components.label
import com.homefit.app.ui.theme.Fit

private const val VISIBLE_LIMIT = 24

/**
 * Компактный справочник упражнений внутри каталога. Полная библиотека
 * остаётся отдельным экраном — отсюда только короткий список и переход «Все».
 */
@Composable
fun ExerciseCatalogPanel(
    query: String,
    onOpenAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: LibraryViewModel = viewModel()
    val state by vm.state.collectAsState()
    var groupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<ExerciseEntity?>(null) }

    LaunchedEffect(query) { vm.setQuery(query) }

    val presentGroups = remember(state.exercises) {
        state.exercises.map { it.muscleGroup }
            .filter { it in MuscleGroups.all }
            .distinct()
    }
    val items = remember(state.exercises, query, groupFilter) {
        val needle = query.trim().lowercase()
        state.exercises.filter { exercise ->
            (groupFilter == null || exercise.muscleGroup == groupFilter) &&
                (needle.isEmpty() ||
                    exercise.name.contains(needle, ignoreCase = true) ||
                    MuscleGroups.label(exercise.muscleGroup).contains(needle, ignoreCase = true))
        }
    }
    val shown = remember(items) { items.take(VISIBLE_LIMIT) }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Упражнения",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (query.isBlank()) "${state.exercises.size} в библиотеке" else "Найдено: ${items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onOpenAll) {
                Text("Все")
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            item(key = "all") {
                FilterChip(
                    selected = groupFilter == null,
                    onClick = { groupFilter = null },
                    label = { Text("Все") },
                )
            }
            items(presentGroups, key = { it }) { group ->
                FilterChip(
                    selected = groupFilter == group,
                    onClick = { groupFilter = if (groupFilter == group) null else group },
                    label = { Text(MuscleGroups.label(group)) },
                )
            }
        }

        Column(
            Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            shown.forEach { exercise ->
                Card(
                    onClick = { detail = exercise },
                    shape = Fit.cardSmall,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                exercise.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${MuscleGroups.label(exercise.muscleGroup)} · ${exercise.kind.label()}" +
                                    if (exercise.isCustom) " · своё" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (items.isEmpty()) {
                Text(
                    "Ничего не нашлось. Попробуй другой запрос или группу.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
            if (items.size > shown.size) {
                TextButton(onClick = onOpenAll, modifier = Modifier.fillMaxWidth()) {
                    Text("Показать все ${items.size}")
                }
            }
        }
    }

    ExerciseDetailSheet(exercise = detail, onDismiss = { detail = null })
}

package com.homefit.app.ui.exercises

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.model.MuscleGroups
import com.homefit.app.ui.components.KindSelectorChips
import com.homefit.app.ui.components.LoadingState
import com.homefit.app.ui.components.label
import com.homefit.app.ui.motion.components.HoldIconButton
import com.homefit.app.ui.motion.pressScale
import com.homefit.app.ui.motion.rememberPressSource
import com.homefit.app.ui.theme.Fit

private data class LibraryGroupUi(
    val groupKey: String,
    val title: String,
    val items: List<ExerciseEntity>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    initialGroup: String? = null,
    initialQuery: String? = null,
    onBack: (() -> Unit)? = null,
) {
    val vm: LibraryViewModel = viewModel()
    val state by vm.state.collectAsState()
    // Две панели на планшетах и складных: список слева, детали справа.
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    var detailTarget by remember { mutableStateOf<ExerciseEntity?>(null) }

    LaunchedEffect(initialQuery) {
        if (!initialQuery.isNullOrBlank()) vm.setQuery(initialQuery)
    }

    // Предфильтр по группе мышц (с «Главной» через чипы категорий).
    var groupFilter by rememberSaveable { mutableStateOf(initialGroup) }
    val presentGroups = remember(state.exercises) {
        state.exercises.map { it.muscleGroup }
            .filter { it in MuscleGroups.all }
            .distinct()
    }

    // ВАЖНО: считаем список в теле композиции (remember по состоянию) и передаём
    // в LazyColumn как данные — иначе content-lambda ленивого списка не
    // пересоздаётся и колонка «застревает» с содержимым первой композиции.
    val groups = remember(state.exercises, state.query, groupFilter) {
        val query = state.query.trim()
        val pool = if (groupFilter != null) {
            state.exercises.filter { it.muscleGroup == groupFilter }
        } else {
            state.exercises
        }
        if (query.isEmpty()) {
            val canonical = MuscleGroups.all.mapNotNull { group ->
                val items = pool.filter { it.muscleGroup == group }
                if (items.isEmpty()) null
                else LibraryGroupUi(group, MuscleGroups.label(group), items)
            }
            // Группы, пришедшие из импортированных программ (не из стандартного списка)
            val extra = pool.map { it.muscleGroup }
                .filter { it !in MuscleGroups.all }
                .distinct()
                .mapNotNull { g ->
                    val items = pool.filter { it.muscleGroup == g }
                    if (items.isEmpty()) null else LibraryGroupUi(g, g, items)
                }
            canonical + extra
        } else {
            listOf(
                LibraryGroupUi(
                    MuscleGroups.CORE,
                    "Результаты",
                    pool.filter { it.name.contains(query, ignoreCase = true) },
                )
            )
        }
    }

    Scaffold(
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Библиотека упражнений") },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { vm.startEdit(null) },
                modifier = Modifier.navigationBarsPadding(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Своё упражнение")
            }
        },
    ) { padding ->
        Row(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp),
            ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { vm.setQuery(it) },
                label = { Text("Поиск") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            // Быстрые фильтры по группам мышц
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 10.dp),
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
                        leadingIcon = if (groupFilter == group) {
                            {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else null,
                    )
                }
            }
            LazyColumn(
                // Нижний запас: FAB не должен перекрывать последнюю строку.
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.loading) {
                    item(key = "loading") { LoadingState(Modifier.fillMaxWidth()) }
                }
                groups.forEach { group ->
                    item(key = "header-${group.title}") {
                        Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(Fit.muscle(group.groupKey), CircleShape),
                            )
                            Text(
                                group.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                            Text(
                                "${group.items.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    items(group.items, key = { it.id }) { exercise ->
                        ExerciseRow(
                            exercise = exercise,
                            onEdit = { vm.startEdit(exercise) },
                            onDelete = { vm.deleteExerciseById(exercise.id) },
                            onClick = { detailTarget = exercise },
                        )
                    }
                }
            }
            }
            if (wide && detailTarget != null) {
                com.homefit.app.ui.components.ExerciseDetailPane(
                    exercise = detailTarget,
                    onDismiss = { detailTarget = null },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(16.dp),
                )
            }
        }
    }

    // Диалог создания/редактирования своего упражнения
    state.editing?.let { editing ->
        ExerciseEditorDialog(
            exercise = editing,
            isNew = editing.id == 0L,
            onSave = { id, name, group, kind -> vm.saveExercise(id, name, group, kind) },
            onDismiss = { vm.startEdit(null) },
        )
    }

    if (!wide) {
        com.homefit.app.ui.components.ExerciseDetailSheet(
            exercise = detailTarget,
            onDismiss = { detailTarget = null },
        )
    }
}

@Composable
private fun ExerciseRow(
    exercise: ExerciseEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val pressSrc = rememberPressSource()
    Card(
        onClick = onClick,
        shape = com.homefit.app.ui.theme.Fit.cardSmall,
        interactionSource = pressSrc,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(pressSrc),
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${MuscleGroups.label(exercise.muscleGroup)} · ${exercise.kind.label()}" +
                        if (exercise.isCustom) " · своё" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (exercise.isCustom) {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Редактировать",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Необратимое действие — удержание.
                HoldIconButton(
                    icon = Icons.Outlined.Delete,
                    contentDescription = "Удалить",
                    onConfirm = onDelete,
                )
            }
        }
    }
}

@Composable
private fun ExerciseEditorDialog(
    exercise: ExerciseEntity,
    isNew: Boolean,
    onSave: (id: Long, name: String, muscleGroup: String, kind: ExerciseKind) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(exercise.id) { mutableStateOf(exercise.name) }
    var group by rememberSaveable(exercise.id) { mutableStateOf(exercise.muscleGroup) }
    var kind by rememberSaveable(exercise.id) { mutableStateOf(exercise.kind.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Своё упражнение" else "Изменить упражнение") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Группа мышц", style = MaterialTheme.typography.bodySmall)
                KindSelectorChips(
                    selected = group,
                    options = MuscleGroups.all,
                    optionLabel = { MuscleGroups.label(it) },
                    onSelect = { group = it },
                )
                Text("Тип логирования", style = MaterialTheme.typography.bodySmall)
                KindSelectorChips(
                    selected = kind,
                    options = ExerciseKind.entries.map { it.name },
                    optionLabel = { ExerciseKind.valueOf(it).label() },
                    onSelect = { kind = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(exercise.id, name, group, ExerciseKind.valueOf(kind)) },
                enabled = name.isNotBlank(),
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

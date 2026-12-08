package com.homefit.app.ui.programs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavController
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import com.homefit.app.domain.catalog.WorkoutCategory
import com.homefit.app.domain.catalog.WorkoutLevel
import com.homefit.app.ui.Routes
import com.homefit.app.ui.components.ExercisePickerDialog
import com.homefit.app.ui.motion.FitMotion
import com.homefit.app.ui.motion.components.HoldIconButton
import com.homefit.app.ui.motion.components.SpringAccordion
import com.homefit.app.ui.motion.motionSpring
import com.homefit.app.ui.theme.Fit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramEditorScreen(navController: NavController, programId: Long) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application
    val vm: ProgramEditorViewModel = viewModel(
        key = "program-$programId",
        factory = viewModelFactory {
            initializer { ProgramEditorViewModel(app, programId) }
        },
    )
    val state by vm.state.collectAsState()

    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var renameText by rememberSaveable { mutableStateOf("") }
    var showAddDayDialog by rememberSaveable { mutableStateOf(false) }
    var newDayName by rememberSaveable { mutableStateOf("") }
    var pickerDayId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingRow by remember { mutableStateOf<ProgramExerciseEntity?>(null) }
    var renamingDayId by rememberSaveable { mutableStateOf<Long?>(null) }
    var dayNameText by rememberSaveable { mutableStateOf("") }
    // Аккордеон дней: открыт один день (как в ките), первый раскрыт сразу.
    // rememberSaveable: после поворота не схлопываем день, который читали.
    var expandedDayId by rememberSaveable { mutableStateOf<Long?>(null) }
    var autoExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.days) {
        if (!autoExpanded && state.days.isNotEmpty()) {
            expandedDayId = state.days.first().day.id
            autoExpanded = true
        }
    }

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportTo(uri)
    }

    Scaffold(
        // Верхний inset уже применён в HomeFitRoot вокруг NavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(state.program?.name ?: "Программа") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        exportLauncher.launch("${state.program?.name ?: "programma"}.json")
                    }) {
                        Icon(Icons.Outlined.IosShare, contentDescription = "Экспорт JSON")
                    }
                    IconButton(onClick = {
                        renameText = state.program?.name ?: ""
                        showRenameDialog = true
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Переименовать")
                    }
                    // Необратимое действие — удержание вместо диалога.
                    HoldIconButton(
                        icon = Icons.Outlined.Delete,
                        contentDescription = "Удалить программу",
                        onConfirm = {
                            vm.deleteProgram()
                            navController.popBackStack()
                        },
                    )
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
            item(key = "catalog-meta") {
                CatalogMeta(
                    category = state.program?.category.orEmpty(),
                    level = state.program?.level.orEmpty(),
                    onCategory = { vm.setCategory(it) },
                    onLevel = { vm.setLevel(it) },
                )
            }
            items(state.days, key = { it.day.id }) { dayUi ->
                DayCard(
                    dayUi = dayUi,
                    expanded = expandedDayId == dayUi.day.id,
                    onToggle = {
                        expandedDayId = if (expandedDayId == dayUi.day.id) null else dayUi.day.id
                    },
                    onStart = { vm.startDay(dayUi.day.id) { id -> navController.navigate(Routes.session(id)) } },
                    onAddExercise = { pickerDayId = dayUi.day.id },
                    onRenameDay = {
                        renamingDayId = dayUi.day.id
                        dayNameText = dayUi.day.name
                    },
                    onDeleteDay = { vm.removeDay(dayUi.day.id) },
                    onEditRow = { editingRow = it },
                    onRemoveRow = { vm.removeRow(it) },
                    onReorder = { orderedIds -> vm.reorderRows(dayUi.day.id, orderedIds) },
                )
            }
            item {
                Button(
                    onClick = { showAddDayDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = com.homefit.app.ui.theme.Fit.button,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text("Добавить день", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
    }

    // Переименовать программу
    if (showRenameDialog) {
        NameDialog(
            title = "Название программы",
            initial = renameText,
            onConfirm = {
                vm.renameProgram(it)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false },
        )
    }

    // Новый день
    if (showAddDayDialog) {
        NameDialog(
            title = "Новый день",
            initial = "",
            label = "Например: «День A — верх»",
            onConfirm = {
                vm.addDay(it)
                showAddDayDialog = false
            },
            onDismiss = { showAddDayDialog = false },
        )
    }

    // Переименовать день
    renamingDayId?.let { dayId ->
        NameDialog(
            title = "Название дня",
            initial = dayNameText,
            onConfirm = {
                vm.renameDay(dayId, it)
                renamingDayId = null
            },
            onDismiss = { renamingDayId = null },
        )
    }

    // Пикер упражнения для дня
    pickerDayId?.let { dayId ->
        ExercisePickerDialog(
            exercises = state.allExercises,
            onPick = { exercise ->
                vm.addExerciseToDay(dayId, exercise)
                pickerDayId = null
            },
            onDismiss = { pickerDayId = null },
        )
    }

    // Редактирование целей упражнения
    editingRow?.let { row ->
        TargetEditorDialog(
            row = row,
            kind = state.allExercises.firstOrNull { it.id == row.exerciseId }?.kind ?: ExerciseKind.REPS,
            onSave = { sets, repsMin, repsMax, seconds, rest ->
                vm.updateRow(row, sets, repsMin, repsMax, seconds, rest)
                editingRow = null
            },
            onDismiss = { editingRow = null },
        )
    }

    state.exportMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { vm.clearExportMessage() },
            title = { Text("Экспорт") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { vm.clearExportMessage() }) { Text("Ок") }
            },
        )
    }
}

@Composable
private fun CatalogMeta(
    category: String,
    level: String,
    onCategory: (String) -> Unit,
    onLevel: (String) -> Unit,
) {
    Card(Modifier.fillMaxWidth(), shape = Fit.card) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                "Категория",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorkoutCategory.values().toList(), key = { it.id }) { option ->
                    FilterChip(
                        selected = category == option.id,
                        onClick = { onCategory(option.id) },
                        label = { Text(option.label) },
                    )
                }
            }
            Text(
                "Уровень",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorkoutLevel.values().toList(), key = { it.id }) { option ->
                    FilterChip(
                        selected = level == option.id,
                        onClick = { onLevel(option.id) },
                        label = { Text(option.label) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCard(
    dayUi: ProgramDayUi,
    expanded: Boolean,
    onToggle: () -> Unit,
    onStart: () -> Unit,
    onAddExercise: () -> Unit,
    onRenameDay: () -> Unit,
    onDeleteDay: () -> Unit,
    onEditRow: (ProgramExerciseEntity) -> Unit,
    onRemoveRow: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
) {
    Card(Modifier.fillMaxWidth(), shape = Fit.card) {
        SpringAccordion(
            expanded = expanded,
            header = {
                // Шапка дня: клик сворачивает/разворачивает, действия рядом.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).clickable(onClick = onToggle)) {
                        Text(
                            dayUi.day.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            shape = com.homefit.app.ui.theme.Fit.pill,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Text(
                                "${dayUi.rows.size} упражн.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                    IconButton(onClick = onRenameDay) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Переименовать день")
                    }
                    // Необратимое действие — удержание.
                    HoldIconButton(
                        icon = Icons.Outlined.Delete,
                        contentDescription = "Удалить день",
                        onConfirm = onDeleteDay,
                    )
                }
            },
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // ─── Перетаскивание: локальный порядок на время жеста ───
                // Пока палец на экране — только визуальные перестановки,
                // в базу порядок пишется одним пакетом после отпускания.
                val rowsById = remember(dayUi.rows) { dayUi.rows.associateBy { it.row.id } }
                val originalIds = remember(dayUi.rows) { dayUi.rows.map { it.row.id } }
                var displayOrder by remember(dayUi.rows) { mutableStateOf(originalIds) }
                var dragRowId by remember { mutableStateOf<Long?>(null) }
                var dragOffset by remember { mutableFloatStateOf(0f) }
                var rowGeometry by remember {
                    mutableStateOf(mapOf<Long, Pair<IntOffset, IntSize>>())
                }
                val haptics = LocalHapticFeedback.current

                // Держим палец на строке: после перестановки её нереендеренная
                // позиция меняется, поэтому оффсет корректируется на разницу.
                fun updateDrag(id: Long, delta: Float) {
                    dragOffset += delta
                    val idx = displayOrder.indexOf(id)
                    if (idx < 0) return
                    val my = rowGeometry[id] ?: return
                    val myCenter = my.first.y + dragOffset + my.second.height / 2f
                    if (idx > 0) {
                        val prev = rowGeometry[displayOrder[idx - 1]] ?: return
                        if (myCenter < prev.first.y + prev.second.height / 2f) {
                            displayOrder = displayOrder.toMutableList().apply {
                                removeAt(idx)
                                add(idx - 1, id)
                            }
                            dragOffset += my.first.y - prev.first.y
                            return
                        }
                    }
                    if (idx < displayOrder.size - 1) {
                        val next = rowGeometry[displayOrder[idx + 1]] ?: return
                        if (myCenter > next.first.y + next.second.height / 2f) {
                            displayOrder = displayOrder.toMutableList().apply {
                                removeAt(idx)
                                add(idx + 1, id)
                            }
                            dragOffset += my.first.y - next.first.y
                        }
                    }
                }

                fun finishDrag() {
                    if (dragRowId != null && displayOrder != originalIds) {
                        onReorder(displayOrder)
                    }
                    dragRowId = null
                    dragOffset = 0f
                }

                displayOrder.mapNotNull { rowsById[it] }.forEach { rowUi ->
                    val isDragging = dragRowId == rowUi.row.id
                    // Подсветка перетаскиваемой строки: акцентная подложка с
                    // рамкой, подъём с тенью и лёгкий scale — всё на мягкой
                    // пружине приложения, чтобы «подхват» ощущался тактильно.
                    val lift by animateFloatAsState(
                        targetValue = if (isDragging) 1f else 0f,
                        animationSpec = motionSpring(FitMotion.SOFT_DAMPING, FitMotion.SOFT_STIFFNESS),
                        label = "dragLift",
                    )
                    val highlight by animateColorAsState(
                        targetValue = if (isDragging) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                        animationSpec = motionSpring(FitMotion.SOFT_DAMPING, FitMotion.SOFT_STIFFNESS),
                        label = "dragHighlight",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffset else 0f
                                shadowElevation = lift * 24f
                                scaleX = 1f + lift * 0.04f
                                scaleY = 1f + lift * 0.04f
                            }
                            .background(highlight, RoundedCornerShape(14.dp))
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = lift),
                                shape = RoundedCornerShape(14.dp),
                            )
                            // Постоянный внутренний отступ: подсветка не меняет
                            // геометрию строки в момент подхвата.
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .onGloballyPositioned { coords ->
                                // positionInParent возвращает Offset — округляем
                                // до пикселей для целочисленной геометрии строк.
                                val pos: IntOffset = coords.positionInParent().round()
                                val size: IntSize = coords.size
                                val geometry = rowGeometry.toMutableMap()
                                geometry[rowUi.row.id] = pos to size
                                rowGeometry = geometry
                            },
                    ) {
                        // Ручка перетаскивания: жест стартует только с неё,
                        // после длинного нажатия — скролл не ломается.
                        Box(
                            Modifier
                                // 48dp зона жеста; сам значок остаётся 24dp.
                                .size(48.dp)
                                .pointerInput(rowUi.row.id, dayUi.rows) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragRowId = rowUi.row.id
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            if (dragRowId == rowUi.row.id) updateDrag(rowUi.row.id, amount.y)
                                        },
                                        onDragEnd = { finishDrag() },
                                        onDragCancel = { finishDrag() },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.DragHandle,
                                contentDescription = "Перетащить упражнение",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            val exerciseName = rowUi.exercise?.name ?: "—"
                            val kind = rowUi.exercise?.kind ?: ExerciseKind.REPS
                            Text(exerciseName, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                rowTargetText(kind, rowUi.row),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onEditRow(rowUi.row) }) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Изменить цель",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onRemoveRow(rowUi.row.id) }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Убрать упражнение",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (dayUi.rows.size > 1) {
                    Text(
                        "Удерживай значок у упражнения и тащи вверх/вниз — порядок сохранится",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TextButton(onClick = onAddExercise) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text("Упражнение", modifier = Modifier.padding(start = 4.dp))
                }

                if (dayUi.rows.isNotEmpty()) {
                    Button(
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth(),
                        shape = com.homefit.app.ui.theme.Fit.button,
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        Text("Начать день", modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
}

private fun rowTargetText(kind: ExerciseKind, row: ProgramExerciseEntity): String = when (kind) {
    ExerciseKind.TIME -> "${row.targetSets} × ${row.targetSeconds}с · отдых ${row.restSeconds}с"
    ExerciseKind.REPS -> "${row.targetSets} × ${row.targetRepsMin}–${row.targetRepsMax} · отдых ${row.restSeconds}с"
    ExerciseKind.WEIGHT_REPS -> "${row.targetSets} × ${row.targetRepsMin}–${row.targetRepsMax} · отдых ${row.restSeconds}с"
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    label: String = "Название",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun TargetEditorDialog(
    row: ProgramExerciseEntity,
    kind: ExerciseKind,
    onSave: (sets: Int, repsMin: Int, repsMax: Int, seconds: Int, rest: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var setsText by remember { mutableStateOf(row.targetSets.toString()) }
    var repsMinText by remember { mutableStateOf(row.targetRepsMin.toString()) }
    var repsMaxText by remember { mutableStateOf(row.targetRepsMax.toString()) }
    var secondsText by remember { mutableStateOf(row.targetSeconds.toString()) }
    var restText by remember { mutableStateOf(row.restSeconds.toString()) }
    val keyboard = KeyboardOptions(keyboardType = KeyboardType.Number)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Цели упражнения") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = setsText, onValueChange = { setsText = it },
                    label = { Text("Подходов") }, keyboardOptions = keyboard,
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                if (kind != ExerciseKind.TIME) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = repsMinText, onValueChange = { repsMinText = it },
                            label = { Text("Повт. от") }, keyboardOptions = keyboard,
                            singleLine = true, modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = repsMaxText, onValueChange = { repsMaxText = it },
                            label = { Text("Повт. до") }, keyboardOptions = keyboard,
                            singleLine = true, modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = secondsText, onValueChange = { secondsText = it },
                        label = { Text("Секунд на подход") }, keyboardOptions = keyboard,
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = restText, onValueChange = { restText = it },
                    label = { Text("Отдых, с") }, keyboardOptions = keyboard,
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    setsText.toIntOrNull() ?: row.targetSets,
                    repsMinText.toIntOrNull() ?: row.targetRepsMin,
                    repsMaxText.toIntOrNull() ?: row.targetRepsMax,
                    secondsText.toIntOrNull() ?: row.targetSeconds,
                    restText.toIntOrNull() ?: row.restSeconds,
                )
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

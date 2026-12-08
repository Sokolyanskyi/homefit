package com.homefit.app.ui.programs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.homefit.app.domain.catalog.CatalogFilter
import com.homefit.app.domain.catalog.CatalogRules
import com.homefit.app.domain.catalog.CatalogSort
import com.homefit.app.domain.catalog.CatalogWorkout
import com.homefit.app.domain.catalog.WorkoutCategory
import com.homefit.app.ui.Routes
import com.homefit.app.ui.components.EmptyState
import com.homefit.app.ui.exercises.ExerciseCatalogPanel
import com.homefit.app.ui.motion.pressScale
import com.homefit.app.ui.motion.rememberPressSource
import com.homefit.app.ui.motion.staggerIn
import com.homefit.app.ui.theme.Fit

/** Цветовой код категории — как группы мышц: одинаковый во всех темах. */
private fun categoryColor(category: WorkoutCategory): Color = when (category) {
    WorkoutCategory.STRENGTH -> Color(0xFFE2574C)
    WorkoutCategory.CARDIO -> Color(0xFFF0763A)
    WorkoutCategory.YOGA -> Color(0xFF7E6BD6)
    WorkoutCategory.STRETCH -> Color(0xFF3FA97C)
}

private fun categoryIcon(category: WorkoutCategory): ImageVector = when (category) {
    WorkoutCategory.STRENGTH -> Icons.Outlined.FitnessCenter
    WorkoutCategory.CARDIO -> Icons.Outlined.Favorite
    WorkoutCategory.YOGA -> Icons.Outlined.SelfImprovement
    WorkoutCategory.STRETCH -> Icons.Outlined.AccessibilityNew
}

/** «1 тренировка / 2 тренировки / 5 тренировок». */
internal fun workoutCountLabel(count: Int): String {
    val tail = count % 100
    val word = when {
        tail in 11..14 -> "тренировок"
        count % 10 == 1 -> "тренировка"
        count % 10 in 2..4 -> "тренировки"
        else -> "тренировок"
    }
    return "$count $word"
}

private enum class CatalogTab(val label: String) {
    WORKOUTS("Тренировки"),
    EXERCISES("Упражнения"),
}

/** «1 день / 3 дня / 21 день». */
internal fun dayCountLabel(count: Int): String {
    val tail = count % 100
    val word = when {
        tail in 11..14 -> "дней"
        count % 10 == 1 -> "день"
        count % 10 in 2..4 -> "дня"
        else -> "дней"
    }
    return "$count $word"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramsScreen(navController: NavController) {
    val vm: ProgramsViewModel = viewModel()
    val state by vm.state.collectAsState()

    // Фильтры живут в экране, а не в VM: их не нужно переживать между сессиями,
    // но поворот телефона не должен их сбрасывать.
    var query by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var filterCsv by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var sortName by rememberSaveable { mutableStateOf(CatalogSort.POPULAR.name) }
    var showProgramsOnly by rememberSaveable { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var newProgramName by rememberSaveable { mutableStateOf("") }
    var catalogTab by rememberSaveable { mutableStateOf(CatalogTab.WORKOUTS) }

    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }

    val filters = remember(filterCsv) {
        filterCsv.split(',').mapNotNull { CatalogFilter.fromName(it) }.toSet()
    }
    val category = WorkoutCategory.fromId(categoryId ?: "")
    val sort = CatalogSort.fromName(sortName)

    val visible = remember(state.workouts, query, categoryId, filterCsv, favoritesOnly, sortName) {
        CatalogRules.filter(
            all = state.workouts,
            query = query,
            category = category,
            filters = filters,
            favoritesOnly = favoritesOnly,
            favoriteIds = state.pinnedProgramIds,
            lastProgramId = state.lastProgramId,
            sort = sort,
        )
    }

    // Поиск и фильтры показывают плоский результат; без них — карусель программ
    // и сетка одиночных тренировок, как в макете.
    val narrowed = query.isNotBlank() || category != null || filters.isNotEmpty() || favoritesOnly
    val carousel = remember(state.workouts, state.pinnedProgramIds, state.lastProgramId) {
        CatalogRules.filter(
            all = state.workouts.filter { it.isProgram },
            favoriteIds = state.pinnedProgramIds,
            lastProgramId = state.lastProgramId,
            sort = CatalogSort.POPULAR,
        )
    }

    // Небольшая выборка движений: поиск должен находить упражнения, даже когда
    // открыта вкладка тренировок.
    val exerciseHits = remember(state.allExercises, query) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) emptyList()
        else state.allExercises.filter { it.name.contains(needle, ignoreCase = true) }.take(3)
    }
    val activeFilterCount = filters.size +
        (if (favoritesOnly) 1 else 0) +
        (if (sort != CatalogSort.POPULAR) 1 else 0)
    val gridItems = when {
        narrowed -> visible
        showProgramsOnly -> visible.filter { it.isProgram }
        else -> visible.filter { !it.isProgram }
    }
    // На планшетах/складных карточки не растягиваются в две огромные колонки.
    val columns = if (LocalConfiguration.current.screenWidthDp >= 840) 3 else 2
    val gridRows = remember(gridItems, columns) { gridItems.chunked(columns) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFromUri(uri)
    }

    // Возврат на экран (в т.ч. после файлового пикера) — обновляем снимок,
    // чтобы только что импортированная программа была видна сразу.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun open(workout: CatalogWorkout) {
        vm.markOpened(workout.id)
        navController.navigate(Routes.programEditor(workout.id))
    }

    fun toggleFilter(filter: CatalogFilter) {
        val next = if (filter in filters) filters - filter else filters + filter
        filterCsv = next.joinToString(",") { it.name }
    }

    fun resetFilters() {
        query = ""
        categoryId = null
        filterCsv = ""
        favoritesOnly = false
        showProgramsOnly = false
    }

    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = Fit.Space.m, bottom = Fit.navBarClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .staggerIn(0),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        workoutCountLabel(state.workouts.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Каталог",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                }
                SavedButton(
                    count = state.pinnedProgramIds.size,
                    active = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                )
            }
        }

        item(key = "search") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .staggerIn(1),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                )
                FilterButton(
                    count = activeFilterCount,
                    onClick = { showFilters = true },
                )
            }
        }

        item(key = "tabs") {
            CatalogTabs(selected = catalogTab, onSelect = { catalogTab = it })
        }

        if (catalogTab == CatalogTab.WORKOUTS) {
        item(key = "categories") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all") {
                    CategoryChip(
                        label = "Все",
                        icon = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        selected = category == null,
                        onClick = { categoryId = null },
                    )
                }
                items(WorkoutCategory.values().toList(), key = { it.id }) { item ->
                    CategoryChip(
                        label = item.label,
                        icon = categoryIcon(item),
                        tint = categoryColor(item),
                        selected = category == item,
                        onClick = { categoryId = if (category == item) null else item.id },
                    )
                }
            }
        }

        item(key = "quick-filters") {
            // Две строки: четвёртый чип («Тихие») не должен уезжать за экран.
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CatalogFilter.values().toList().chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { filter ->
                            QuickFilterChip(
                                label = filter.label,
                                selected = filter in filters,
                                onClick = { toggleFilter(filter) },
                            )
                        }
                    }
                }
            }
        }

        if (!narrowed && !showProgramsOnly && carousel.isNotEmpty()) {
            item(key = "programs") {
                Column {
                    SectionHeader(
                        title = "Программы",
                        action = if (showProgramsOnly) "Свернуть" else "Все",
                        onAction = { showProgramsOnly = !showProgramsOnly },
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(carousel, key = { "p-${it.id}" }) { workout ->
                            ProgramCard(
                                workout = workout,
                                pinned = workout.id in state.pinnedProgramIds,
                                onOpen = { open(workout) },
                                onTogglePin = { vm.togglePin(workout.id) },
                            )
                        }
                    }
                }
            }
        }

        item(key = "grid-header") {
            SectionHeader(
                title = when {
                    narrowed -> "Найдено: ${gridItems.size}"
                    showProgramsOnly -> "Программы"
                    else -> "Все тренировки"
                },
                action = if (showProgramsOnly) "Тренировки" else null,
                onAction = { showProgramsOnly = false },
                trailing = if (narrowed) null else {
                    { SortPicker(selected = sort, onSelect = { sortName = it.name }) }
                },
            )
        }

        if (exerciseHits.isNotEmpty()) {
            item(key = "exercise-hits") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(Fit.card)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(14.dp),
                ) {
                    Text(
                        "Упражнения",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    exerciseHits.forEach { hit ->
                        Text(
                            hit.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(Fit.pill)
                                .clickable {
                                    navController.navigate(Routes.exercises(query = hit.name))
                                }
                                .padding(vertical = 7.dp),
                        )
                    }
                    TextButton(
                        onClick = { navController.navigate(Routes.exercises(query = query)) },
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text("Все упражнения по запросу")
                    }
                }
            }
        }

        if (gridItems.isEmpty() && !state.loading) {
            item(key = "empty") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(
                        title = "Ничего не нашлось",
                        subtitle = "Попробуй другую категорию или сбрось фильтры.",
                        icon = Icons.Outlined.Search,
                    )
                    TextButton(onClick = { resetFilters() }) { Text("Сбросить фильтры") }
                }
            }
        }

        items(gridRows, key = { row -> "row-" + row.joinToString("-") { it.id.toString() } }) { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { workout ->
                    WorkoutTile(
                        workout = workout,
                        pinned = workout.id in state.pinnedProgramIds,
                        onOpen = { open(workout) },
                        onTogglePin = { vm.togglePin(workout.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item(key = "create") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                CreateTile(onClick = { vm.showNewDialog(true) })
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.importing) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            "Импорт…",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    } else {
                        TextButton(onClick = {
                            filePicker.launch(
                                arrayOf("application/json", "text/plain", "application/octet-stream")
                            )
                        }) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Импорт программы из JSON", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TextButton(onClick = { vm.prepareBackup() }) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Бэкап всех данных", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
        } else {
            item(key = "exercise-panel") {
                ExerciseCatalogPanel(
                    query = query,
                    onOpenAll = { navController.navigate(Routes.exercises(query = query)) },
                )
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filters = filters,
            favoritesOnly = favoritesOnly,
            sort = sort,
            onToggleFilter = { toggleFilter(it) },
            onFavoritesChange = { favoritesOnly = it },
            onSortChange = { sortName = it.name },
            onReset = { resetFilters() },
            onDismiss = { showFilters = false },
        )
    }

    if (state.showNewDialog) {
        AlertDialog(
            onDismissRequest = { vm.showNewDialog(false) },
            title = { Text("Новая программа") },
            text = {
                OutlinedTextField(
                    value = newProgramName,
                    onValueChange = { newProgramName = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createProgram(newProgramName) { id ->
                        navController.navigate(Routes.programEditor(id))
                    }
                    newProgramName = ""
                }) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { vm.showNewDialog(false) }) { Text("Отмена") }
            },
        )
    }

    state.importSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { vm.dismissImport() },
            title = { Text("Программа импортирована ✅") },
            text = { Text(summary) },
            confirmButton = {
                TextButton(onClick = { vm.dismissImport() }) { Text("Отлично") }
            },
        )
    }

    state.importError?.let { error ->
        AlertDialog(
            onDismissRequest = { vm.dismissImport() },
            title = { Text("Ошибка импорта") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { vm.dismissImport() }) { Text("Понятно") }
            },
        )
    }

    state.backupSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { vm.dismissBackup() },
            title = { Text("Бэкап всех данных") },
            text = { Text("В файл попадёт: $summary.\n\nСохрани его в надёжном месте — это полная копия программ, упражнений и истории тренировок.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.dismissBackup()
                    backupPicker.launch("homefit-backup.json")
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissBackup() }) { Text("Отмена") }
            },
        )
    }

    state.backupError?.let { error ->
        AlertDialog(
            onDismissRequest = { vm.dismissBackup() },
            title = { Text("Бэкап не записан") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { vm.dismissBackup() }) { Text("Понятно") }
            },
        )
    }
}

/* ───────────────────────── шапка и фильтры ───────────────────────── */

@Composable
private fun SavedButton(count: Int, active: Boolean, onClick: () -> Unit) {
    val src = rememberPressSource()
    Box {
        Surface(
            shape = CircleShape,
            color = if (active) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .size(48.dp)
                .pressScale(src)
                .clickable(interactionSource = src, indication = null, onClick = onClick),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    if (active) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (active) "Показать все" else "Только избранное",
                    tint = if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (count > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(20.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = Fit.pill,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.height(52.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                "Найти тренировку или упражнение",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
            if (value.isNotEmpty()) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clickable { onValueChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Очистить",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterButton(count: Int, onClick: () -> Unit) {
    val src = rememberPressSource()
    Box {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier
                .size(52.dp)
                .pressScale(src)
                .clickable(interactionSource = src, indication = null, onClick = onClick),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Tune,
                    contentDescription = "Фильтры",
                    tint = if (count > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (count > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(20.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    icon: ImageVector?,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val src = rememberPressSource()
    val background = if (selected) MaterialTheme.colorScheme.tertiaryContainer
    else MaterialTheme.colorScheme.surfaceContainerLowest
    val content = if (selected) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onSurface

    Row(
        Modifier
            .height(48.dp)
            .clip(Fit.pill)
            .background(background)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .pressScale(src)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else tint,
                modifier = Modifier.size(17.dp),
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = content,
        )
    }
}

@Composable
private fun QuickFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val src = rememberPressSource()
    val border = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val background = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val content = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurfaceVariant
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }

    Row(
        Modifier
            .height(48.dp)
            .clip(Fit.pill)
            .drawBehind {
                if (selected) {
                    drawRoundRect(
                        color = background,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                } else {
                    drawRoundRect(
                        color = border,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 1.2.dp.toPx(), pathEffect = dash),
                    )
                }
            }
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .pressScale(src)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = content,
        )
        if (selected) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun CatalogTabs(selected: CatalogTab, onSelect: (CatalogTab) -> Unit) {
    Surface(
        shape = Fit.pill,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(Modifier.padding(4.dp)) {
            CatalogTab.values().forEach { tab ->
                val active = tab == selected
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(Fit.pill)
                        .background(
                            if (active) MaterialTheme.colorScheme.tertiaryContainer
                            else Color.Transparent
                        )
                        .clickable { onSelect(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(Fit.pill)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun SortPicker(selected: CatalogSort, onSelect: (CatalogSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .clip(Fit.pill)
                .clickable { expanded = true }
                .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                selected.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                Icons.Outlined.ArrowDropDown,
                contentDescription = "Сортировка",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CatalogSort.values().forEach { sort ->
                DropdownMenuItem(
                    text = { Text(sort.label) },
                    onClick = {
                        onSelect(sort)
                        expanded = false
                    },
                )
            }
        }
    }
}

/* ───────────────────────── карточки ───────────────────────── */

@Composable
private fun CoverArt(workout: CatalogWorkout, modifier: Modifier = Modifier) {
    val base = categoryColor(workout.category)
    val deep = base.copy(red = base.red * 0.42f, green = base.green * 0.42f, blue = base.blue * 0.42f)
    Box(
        modifier.background(
            Brush.linearGradient(
                colors = listOf(base.copy(alpha = 0.95f), deep),
                start = Offset.Zero,
                end = Offset.Infinite,
            )
        )
    ) {
        // Водяной знак категории — вместо фотографии: каталог остаётся цветным
        // и в светлой, и в тёмной теме, без растровых ассетов в APK.
        Icon(
            categoryIcon(workout.category),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.20f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(132.dp)
                .offset(x = 26.dp, y = (-6).dp),
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(96.dp)
                .offset(x = 20.dp, y = 40.dp)
                .drawBehind {
                    drawCircle(Color.White.copy(alpha = 0.10f))
                }
        )
    }
}

@Composable
private fun DurationPill(minutes: Int, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(Fit.pill)
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            Icons.Outlined.Schedule,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(13.dp),
        )
        Text(
            if (minutes <= 0) "без плана" else "$minutes мин",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
    }
}

@Composable
private fun PinDot(pinned: Boolean, onToggle: () -> Unit, size: Int = 34) {
    val src = rememberPressSource()
    // Внешняя зона 48dp: кружок остаётся компактным, а палец попадает.
    Box(
        Modifier
            .size(48.dp)
            .clickable(interactionSource = src, indication = null, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f))
                .pressScale(src),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (pinned) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (pinned) "Убрать из избранного" else "В избранное",
                tint = if (pinned) Color(0xFF17170F) else Color(0xFF3A3A34),
                modifier = Modifier.size((size * 0.44f).dp),
            )
        }
    }
}

@Composable
private fun ProgramCard(
    workout: CatalogWorkout,
    pinned: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
) {
    val src = rememberPressSource()
    Box(
        Modifier
            .width(292.dp)
            .height(196.dp)
            .clip(Fit.card)
            .pressScale(src)
            .clickable(interactionSource = src, indication = null, onClick = onOpen),
    ) {
        CoverArt(workout, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.30f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f),
                        )
                    )
                )
        )
        Surface(
            shape = Fit.pill,
            color = Color.White.copy(alpha = 0.94f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        ) {
            Text(
                if (workout.dayCount == 0) "Новая" else dayCountLabel(workout.dayCount),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF17170F),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            PinDot(pinned = pinned, onToggle = onTogglePin)
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            val titleStyle = if (workout.name.length > 22) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.titleLarge
            }
            Text(
                workout.name,
                style = titleStyle,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (workout.dayCount == 0) "Добавь первый день"
                else "${workout.level.label} · ${workout.minutes} мин в день",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WorkoutTile(
    workout: CatalogWorkout,
    pinned: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = rememberPressSource()
    Card(
        onClick = onOpen,
        shape = Fit.card,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        interactionSource = src,
        modifier = modifier.pressScale(src),
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.45f)
            ) {
                CoverArt(workout, Modifier.fillMaxSize())
                DurationPill(
                    minutes = workout.minutes,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    PinDot(pinned = pinned, onToggle = onTogglePin, size = 30)
                }
            }
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)) {
                Text(
                    workout.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (workout.minutes <= 0) "Пустая программа" else workout.metaLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CreateTile(onClick: () -> Unit) {
    val border = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(Fit.card)
            .drawBehind {
                drawRoundRect(
                    color = border,
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx(), pathEffect = dash),
                )
            }
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Outlined.Add,
            contentDescription = null,
            tint = Fit.accentText(),
            modifier = Modifier.size(20.dp),
        )
        Text(
            "Своя программа",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/* ───────────────────────── шторка фильтров ───────────────────────── */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(
    filters: Set<CatalogFilter>,
    favoritesOnly: Boolean,
    sort: CatalogSort,
    onToggleFilter: (CatalogFilter) -> Unit,
    onFavoritesChange: (Boolean) -> Unit,
    onSortChange: (CatalogSort) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Text(
                "Фильтры",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Сортировка",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CatalogSort.values().forEach { option ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(Fit.pill)
                        .clickable { onSortChange(option) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        option.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (sort == option) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                    if (sort == option) {
                        Text(
                            "✓",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Fit.accentText(),
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            CatalogFilter.values().forEach { filter ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        filter.label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = filter in filters,
                        onCheckedChange = { onToggleFilter(filter) },
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Только избранное",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = favoritesOnly, onCheckedChange = onFavoritesChange)
            }
            TextButton(onClick = onReset, modifier = Modifier.padding(top = 8.dp)) {
                Text("Сбросить всё")
            }
        }
    }
}

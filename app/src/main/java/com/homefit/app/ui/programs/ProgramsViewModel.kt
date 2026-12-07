package com.homefit.app.ui.programs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.catalog.CatalogRules
import com.homefit.app.domain.catalog.CatalogWorkout
import com.homefit.app.domain.catalog.ExerciseBlock
import com.homefit.app.domain.catalog.WorkoutCategory
import com.homefit.app.domain.catalog.WorkoutLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProgramsUiState(
    val loading: Boolean = true,
    /** Готовые карточки каталога: длительность, калории, категория уже посчитаны. */
    val workouts: List<CatalogWorkout> = emptyList(),
    val showNewDialog: Boolean = false,
    val importing: Boolean = false,
    val importSummary: String? = null,
    val importError: String? = null,
    /** Закреплённые («избранные») программы — вверху каталога, можно несколько. */
    val pinnedProgramIds: Set<Long> = emptySet(),
    /** Последняя открытая — вверху, если закреплённых нет. */
    val lastProgramId: Long? = null,
    /** Библиотека упражнений для поиска прямо в каталоге. */
    val allExercises: List<ExerciseEntity> = emptyList(),
    val preparingBackup: Boolean = false,
    val backupSummary: String? = null,
    val backupError: String? = null,
)

class ProgramsViewModel(application: Application) : AndroidViewModel(application) {

    private val programRepo = (getApplication<HomeFitApp>()).programRepository
    private val exerciseRepo = (getApplication<HomeFitApp>()).exerciseRepository
    private val settingsRepo = (getApplication<HomeFitApp>()).settingsRepository
    private val database = (getApplication<HomeFitApp>()).database

    private val _state = MutableStateFlow(ProgramsUiState())
    val state: StateFlow<ProgramsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            programRepo.observeAll().collect {
                val items = snapshot()
                _state.update { state -> state.copy(loading = false, workouts = items) }
            }
        }
        viewModelScope.launch {
            settingsRepo.pinnedProgramIds.collect { ids ->
                _state.update { it.copy(pinnedProgramIds = ids) }
            }
        }
        viewModelScope.launch {
            settingsRepo.lastProgramId.collect { id ->
                _state.update { it.copy(lastProgramId = id) }
            }
        }
        viewModelScope.launch {
            exerciseRepo.observeAll().collect { list ->
                _state.update { it.copy(allExercises = list) }
            }
        }
    }

    /**
     * Снимок каталога: программы + дни + строки + упражнения одним проходом.
     * Категория и уровень берутся из базы, если заданы; иначе выводятся из
     * состава — так каталог работает и на старых программах без метаданных.
     */
    private suspend fun snapshot(): List<CatalogWorkout> {
        val programs = programRepo.getAllPrograms()
        val days = programRepo.getAllDays()
        val rows = programRepo.getAllDayExercises()
        val exercises = exerciseRepo.search("").associateBy { it.id }

        val daysByProgram = days.groupBy { it.programId }
        val rowsByDay = rows.groupBy { it.dayId }

        return programs.map { program ->
            val programDays = daysByProgram[program.id].orEmpty().sortedBy { it.position }
            val dayRows = programDays.map { day -> rowsByDay[day.id].orEmpty() }

            val blocks = dayRows.map { list ->
                list.map { row ->
                    val exercise = exercises[row.exerciseId]
                    ExerciseBlock(
                        sets = row.targetSets,
                        repsMax = row.targetRepsMax,
                        seconds = row.targetSeconds,
                        restSeconds = row.restSeconds,
                        timed = exercise?.kind == ExerciseKind.TIME,
                    )
                }
            }
            val programExercises = dayRows.flatten().mapNotNull { exercises[it.exerciseId] }
            val names = programExercises.map { it.name }
            val groups = programExercises.groupingBy { it.muscleGroup }.eachCount()
            val totalSets = dayRows.sumOf { list -> list.sumOf { it.targetSets } }

            val category = WorkoutCategory.fromId(program.category)
                ?: CatalogRules.inferCategory(program.name, groups)
            val level = WorkoutLevel.fromId(program.level)
                ?: CatalogRules.inferLevel(programDays.size, totalSets)
            val minutes = CatalogRules.estimateMinutes(program.name, blocks)

            CatalogWorkout(
                id = program.id,
                name = program.name,
                note = program.note,
                dayCount = programDays.size,
                category = category,
                level = level,
                minutes = minutes,
                kcal = CatalogRules.estimateKcal(minutes, category),
                equipmentFree = CatalogRules.isEquipmentFree(programExercises.map { it.kind }),
                quiet = CatalogRules.isQuiet(names),
                searchText = buildString {
                    append(program.name).append(' ').append(program.note)
                    if (names.isNotEmpty()) append(' ').append(names.joinToString(" "))
                    append(' ').append(category.label).append(' ').append(level.label)
                }.lowercase(),
            )
        }
    }

    /** Закрепить/открепить программу вверху списка (можно несколько). */
    fun togglePin(programId: Long) {
        viewModelScope.launch { settingsRepo.togglePinnedProgram(programId) }
    }

    /** Запомнить программу как последнюю открытую — вызывается при открытии. */
    fun markOpened(programId: Long) {
        viewModelScope.launch { settingsRepo.setLastProgram(programId) }
    }

    fun createProgram(name: String, onCreated: (Long) -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = programRepo.createProgram(name)
            _state.update { it.copy(showNewDialog = false) }
            onCreated(id)
        }
    }

    fun deleteProgram(id: Long) {
        viewModelScope.launch {
            programRepo.deleteProgram(id)
            // Не оставляем «висячих» ссылок на удалённую программу.
            settingsRepo.removePinnedProgram(id)
            if (_state.value.lastProgramId == id) settingsRepo.setLastProgram(null)
        }
    }

    fun showNewDialog(show: Boolean) = _state.update { it.copy(showNewDialog = show) }

    /** Импорт программы из JSON-файла, выбранного через системный пикер. */
    fun importFromUri(uri: android.net.Uri) {
        if (_state.value.importing) return
        viewModelScope.launch {
            _state.update { it.copy(importing = true, importSummary = null, importError = null) }
            try {
                val text = getApplication<HomeFitApp>().contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                if (text.isNullOrBlank()) {
                    throw IllegalArgumentException("Файл пустой или не читается")
                }
                // Импорт атомарен: программа-тёзка удаляется и пересоздаётся
                // внутри одной транзакции — битый JSON её больше не уносит.
                val result = database.withTransaction {
                    com.homefit.app.data.json.ProgramJsonImporter.import(text, exerciseRepo, programRepo)
                }
                val action = if (result.updated) "обновлена" else "создана"
                _state.update {
                    it.copy(
                        importing = false,
                        importSummary = "«${result.programName}» $action: ${result.daysCount} дней, " +
                            "${result.exercisesCount} упражнений. Новых упражнений в библиотеке: ${result.newExercisesCount}.",
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        importing = false,
                        importError = e.message ?: "Не удалось импортировать файл",
                    )
                }
            }
        }
    }

    fun dismissImport() = _state.update { it.copy(importSummary = null, importError = null) }

    /** Показываем, что именно попадёт в бэкап, до выбора файла. */
    fun prepareBackup() {
        viewModelScope.launch {
            _state.update { it.copy(preparingBackup = true, backupError = null) }
            try {
                val summary = com.homefit.app.data.json.DataBackupExporter
                    .summary(getApplication<HomeFitApp>())
                _state.update { it.copy(preparingBackup = false, backupSummary = summary) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(preparingBackup = false, backupError = e.message ?: "Не удалось собрать сводку")
                }
            }
        }
    }

    /** Записывает полный JSON-бэкап в выбранный через SAF файл. */
    fun exportBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            _state.update { it.copy(backupSummary = null, backupError = null) }
            try {
                val json = com.homefit.app.data.json.DataBackupExporter.build(getApplication<HomeFitApp>())
                getApplication<HomeFitApp>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("Файл не доступен для записи")
            } catch (e: Exception) {
                _state.update { it.copy(backupError = e.message ?: "Не удалось записать бэкап") }
            }
        }
    }

    fun dismissBackup() = _state.update { it.copy(backupSummary = null, backupError = null) }

    /** Принудительное обновление каталога — вызывается при возврате на экран. */
    fun refresh() {
        viewModelScope.launch {
            val items = snapshot()
            _state.update { it.copy(loading = false, workouts = items) }
        }
    }
}

package com.homefit.app.ui.programs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.dao.ProgramWithDays
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.db.entities.ProgramDayEntity
import com.homefit.app.data.db.entities.ProgramEntity
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProgramRowUi(
    val row: ProgramExerciseEntity,
    val exercise: ExerciseEntity?,
)

data class ProgramDayUi(
    val day: ProgramDayEntity,
    val rows: List<ProgramRowUi>,
)

data class ProgramEditorUiState(
    val loading: Boolean = true,
    val program: ProgramEntity? = null,
    val days: List<ProgramDayUi> = emptyList(),
    val allExercises: List<ExerciseEntity> = emptyList(),
    val exportMessage: String? = null,
)

class ProgramEditorViewModel(application: Application, private val programId: Long) : AndroidViewModel(application) {

    private val programRepo = (getApplication<HomeFitApp>()).programRepository
    private val exerciseRepo = (getApplication<HomeFitApp>()).exerciseRepository
    private val workoutRepo = (getApplication<HomeFitApp>()).workoutRepository

    private val _state = MutableStateFlow(ProgramEditorUiState())
    val state: StateFlow<ProgramEditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            launch {
                exerciseRepo.observeAll().collect { list ->
                    _state.update { it.copy(allExercises = list) }
                }
            }
        }
        viewModelScope.launch {
            programRepo.observeWithDays(programId).collect { withDays ->
                applyProgram(withDays)
            }
        }
    }

    private suspend fun applyProgram(withDays: ProgramWithDays?) {
        if (withDays == null) {
            _state.update { it.copy(loading = false) }
            return
        }
        val allIds = withDays.days.flatMap { d -> d.exercises.map { it.exerciseId } }
        val exerciseById = exerciseRepo.getByIds(allIds).associateBy { it.id }
        val days = withDays.days
            .sortedBy { it.day.position }
            .map { dayWithRows ->
                ProgramDayUi(
                    day = dayWithRows.day,
                    rows = dayWithRows.exercises
                        .sortedBy { it.position }
                        .map { ProgramRowUi(it, exerciseById[it.exerciseId]) },
                )
            }
        _state.update { it.copy(loading = false, program = withDays.program, days = days) }
    }

    fun renameProgram(name: String) {
        val program = _state.value.program ?: return
        if (name.isBlank()) return
        viewModelScope.launch { programRepo.updateProgram(program.copy(name = name.trim())) }
    }

    /** Категория каталога — чипы в шапке редактора. */
    fun setCategory(category: String) {
        val program = _state.value.program ?: return
        viewModelScope.launch { programRepo.updateMeta(program, category, program.level) }
    }

    /** Уровень подготовки — рядом с категорией. */
    fun setLevel(level: String) {
        val program = _state.value.program ?: return
        viewModelScope.launch { programRepo.updateMeta(program, program.category, level) }
    }

    fun deleteProgram() {
        viewModelScope.launch { programRepo.deleteProgram(programId) }
    }

    fun addDay(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { programRepo.addDay(programId, name) }
    }

    fun renameDay(dayId: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val dayUi = _state.value.days.firstOrNull { it.day.id == dayId } ?: return@launch
            programRepo.updateDay(dayUi.day.copy(name = name.trim()))
        }
    }

    fun removeDay(dayId: Long) {
        viewModelScope.launch { programRepo.deleteDay(dayId) }
    }

    fun addExerciseToDay(dayId: Long, exercise: ExerciseEntity) {
        viewModelScope.launch {
            programRepo.addExercise(
                dayId = dayId,
                exerciseId = exercise.id,
                targetSets = 3,
                targetRepsMin = if (exercise.kind == ExerciseKind.REPS) 10 else 8,
                targetRepsMax = 12,
                targetSeconds = 40,
                restSeconds = 60,
            )
        }
    }

    fun updateRow(
        row: ProgramExerciseEntity,
        targetSets: Int,
        targetRepsMin: Int,
        targetRepsMax: Int,
        targetSeconds: Int,
        restSeconds: Int,
    ) {
        viewModelScope.launch {
            programRepo.updateDayExercise(
                row.copy(
                    targetSets = targetSets,
                    targetRepsMin = targetRepsMin,
                    targetRepsMax = targetRepsMax,
                    targetSeconds = targetSeconds,
                    restSeconds = restSeconds,
                )
            )
        }
    }

    fun removeRow(rowId: Long) {
        viewModelScope.launch { programRepo.removeExerciseFromDay(rowId) }
    }

    /** Сохранение порядка упражнений дня после перетаскивания. */
    fun reorderRows(dayId: Long, orderedRowIds: List<Long>) {
        viewModelScope.launch { programRepo.reorderDayExercises(dayId, orderedRowIds) }
    }

    fun startDay(dayId: Long, onStarted: (Long) -> Unit) {
        val dayUi = _state.value.days.firstOrNull { it.day.id == dayId } ?: return
        viewModelScope.launch {
            val id = workoutRepo.startWorkout(dayUi.day.name, dayId)
            onStarted(id)
        }
    }

    /** Экспорт программы в JSON-файл через системный диалог сохранения. */
    fun exportTo(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val json = com.homefit.app.data.json.ProgramJsonExporter.build(programId, programRepo, exerciseRepo)
                getApplication<HomeFitApp>().contentResolver
                    .openOutputStream(uri)
                    ?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                _state.update { it.copy(exportMessage = "Программа экспортирована ✅") }
            } catch (e: Exception) {
                _state.update { it.copy(exportMessage = "Ошибка экспорта: ${e.message}") }
            }
        }
    }

    fun clearExportMessage() = _state.update { it.copy(exportMessage = null) }
}

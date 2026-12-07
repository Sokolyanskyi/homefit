package com.homefit.app.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.data.db.entities.WorkoutSetEntity
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.domain.stats.StatsCalculator
import com.homefit.app.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailGroupUi(
    val exercise: ExerciseEntity?,
    val sets: List<WorkoutSetEntity>,
)

data class WorkoutDetailUiState(
    val loading: Boolean = true,
    val workout: WorkoutEntity? = null,
    val groups: List<DetailGroupUi> = emptyList(),
    val totalVolume: Double = 0.0,
    val totalSeconds: Int = 0,
    val durationSeconds: Long = 0,
    /** JSON тренировки уже собран — можно открывать «Сохранить файл». */
    val exportJson: String? = null,
    val exporting: Boolean = false,
    val exportError: String? = null,
    val exported: Boolean = false,
)

class WorkoutDetailViewModel(application: Application, private val workoutId: Long) : AndroidViewModel(application) {

    private val app = getApplication<HomeFitApp>()
    private val workoutRepo = app.workoutRepository
    private val exerciseRepo = app.exerciseRepository

    private val _state = MutableStateFlow(WorkoutDetailUiState())
    val state: StateFlow<WorkoutDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val workout = workoutRepo.getById(workoutId)
            if (workout == null) {
                _state.update { it.copy(loading = false) }
                return@launch
            }
            val sets = workoutRepo.getSets(workoutId)
            val exerciseById = exerciseRepo.getByIds(sets.map { it.exerciseId }.distinct())
                .associateBy { it.id }

            val order = mutableListOf<Long>()
            sets.forEach { s -> if (s.exerciseId !in order) order += s.exerciseId }
            val groups = order.map { id ->
                DetailGroupUi(
                    exercise = exerciseById[id],
                    sets = sets.filter { it.exerciseId == id }.sortedBy { it.position },
                )
            }
            val logged = sets.map { LoggedSet(it.reps, it.seconds, it.weight) }
            _state.update {
                it.copy(
                    loading = false,
                    workout = workout,
                    groups = groups,
                    totalVolume = StatsCalculator.totalVolume(logged),
                    totalSeconds = StatsCalculator.totalSeconds(logged),
                    durationSeconds = ((workout.endedAt ?: workout.startedAt) - workout.startedAt) / 1000,
                )
            }
        }
    }

    /** Имя файла для «Сохранить в JSON»: название тренировки + дата. */
    fun suggestedFileName(): String {
        val workout = _state.value.workout ?: return "homefit-workout.json"
        val date = Formatters.toLocalDate(workout.startedAt).toString()
        val safe = workout.name
            .replace(Regex("[\\\\/:*?\"<>|]"), "-")
            .replace(Regex("\\s+"), "_")
            .take(40)
        return "homefit-$safe-$date.json"
    }

    /** Готовит JSON тренировки, дальше экран открывает SAF-диалог сохранения. */
    fun prepareExport() {
        if (_state.value.exporting) return
        viewModelScope.launch {
            _state.update { it.copy(exporting = true, exportError = null, exported = false) }
            try {
                val json = com.homefit.app.data.json.WorkoutJsonExporter.build(
                    workoutId = workoutId,
                    workoutRepo = workoutRepo,
                    exerciseRepo = exerciseRepo,
                )
                _state.update { it.copy(exporting = false, exportJson = json) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(exporting = false, exportError = e.message ?: "Не удалось собрать файл")
                }
            }
        }
    }

    fun exportTo(uri: android.net.Uri) {
        val json = _state.value.exportJson ?: return
        viewModelScope.launch {
            try {
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("Файл не открылся на запись")
                _state.update { it.copy(exported = true, exportJson = null) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(exportError = e.message ?: "Не удалось сохранить файл", exportJson = null)
                }
            }
        }
    }
}

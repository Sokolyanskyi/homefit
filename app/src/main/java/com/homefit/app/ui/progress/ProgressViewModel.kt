package com.homefit.app.ui.progress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.domain.stats.StatsCalculator
import com.homefit.app.util.Formatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ChartPointUi(val date: LocalDate, val value: Float)
data class PrUi(val exerciseName: String, val label: String, val date: LocalDate)
data class WeekUi(val label: String, val count: Int)

data class ProgressUiState(
    val loading: Boolean = true,
    val exercises: List<ExerciseEntity> = emptyList(),
    /** Только те упражнения, что реально выполнялись: выбор и ротация идут по ним. */
    val performed: List<ExerciseEntity> = emptyList(),
    val selectedExerciseId: Long? = null,
    val chartPoints: List<ChartPointUi> = emptyList(),
    val chartCaption: String = "",
    val prs: List<PrUi> = emptyList(),
    val weeks: List<WeekUi> = emptyList(),
)

class ProgressViewModel(application: Application) : AndroidViewModel(application) {

    private companion object {
        /** График сам перелистывается на следующее упражнение раз в 5 минут. */
        const val ROTATE_MS = 5 * 60 * 1000L
    }

    private val exerciseRepo = (getApplication<HomeFitApp>()).exerciseRepository
    private val workoutRepo = (getApplication<HomeFitApp>()).workoutRepository

    private val _state = MutableStateFlow(ProgressUiState())
    val state: StateFlow<ProgressUiState> = _state.asStateFlow()

    private var rotationJob: Job? = null

    init {
        viewModelScope.launch {
            exerciseRepo.observeAll().collect { exercises ->
                val performedIds = workoutRepo.exerciseIdsWithHistory().toSet()
                val performed = exercises.filter { it.id in performedIds }
                _state.update {
                    it.copy(loading = false, exercises = exercises, performed = performed)
                }
                // Выбранное упражнение удалили из истории (или выбор ещё пуст) —
                // переключаемся на первое выполненное.
                val current = _state.value.selectedExerciseId
                if (current == null || current !in performedIds) {
                    selectExercise(performed.firstOrNull()?.id)
                }
                startRotation()
            }
        }
        viewModelScope.launch {
            workoutRepo.observeCompleted().collect { workouts ->
                recomputeWeeks(workouts)
                recomputePrs()
            }
        }
        startRotation()
    }

    /**
     * Ротация выбора: раз в 5 минут график переходит к следующему упражнению
     * из тех, что выполнялись. Ручной выбор перевзводит таймер.
     */
    private fun startRotation() {
        rotationJob?.cancel()
        rotationJob = viewModelScope.launch {
            while (isActive) {
                delay(ROTATE_MS)
                rotateToNext()
            }
        }
    }

    private fun rotateToNext() {
        val performed = _state.value.performed
        if (performed.size < 2) return
        val index = performed.indexOfFirst { it.id == _state.value.selectedExerciseId }
        val next = performed[(index + 1).mod(performed.size)]
        selectExercise(next.id, restartTimer = false)
    }

    private fun recomputeWeeks(completed: List<WorkoutEntity>) {
        val monday = Formatters.mondayOfWeek(LocalDate.now())
        val weeks = (7 downTo 0).map { back ->
            val start = monday.minusWeeks(back.toLong())
            val end = start.plusWeeks(1)
            val count = completed.count {
                val d = Formatters.toLocalDate(it.startedAt)
                d >= start && d < end
            }
            val label = if (back == 0) "эта нед." else "${start.dayOfMonth}.${start.monthValue}"
            WeekUi(label, count)
        }
        _state.update { it.copy(weeks = weeks) }
    }

    private suspend fun recomputePrs() {
        val ids = workoutRepo.exerciseIdsWithHistory()
        val byId = _state.value.exercises.associateBy { it.id }
        val prs = ids.mapNotNull { id ->
            val exercise = byId[id] ?: return@mapNotNull null
            val sets = workoutRepo.completedSetsForExercise(id)
                .map { LoggedSet(it.reps, it.seconds, it.weight) }
            val best = StatsCalculator.bestResult(exercise.kind, sets) ?: return@mapNotNull null
            val lastWorkout = workoutRepo.recentWorkoutsWithExercise(id, 1).firstOrNull()
            PrUi(
                exerciseName = exercise.name,
                label = StatsCalculator.prLabel(exercise.kind, best),
                date = lastWorkout?.let { Formatters.toLocalDate(it.startedAt) } ?: LocalDate.now(),
            )
        }.sortedByDescending { it.date }
        _state.update { it.copy(prs = prs) }
    }

    fun selectExercise(id: Long?) {
        selectExercise(id, restartTimer = true)
    }

    private fun selectExercise(id: Long?, restartTimer: Boolean) {
        _state.update { it.copy(selectedExerciseId = id) }
        if (restartTimer) startRotation()
        viewModelScope.launch {
            if (id == null) {
                _state.update { it.copy(chartPoints = emptyList(), chartCaption = "") }
                return@launch
            }
            val exercise = exerciseRepo.getById(id) ?: return@launch
            val rows = workoutRepo.completedSetsWithDate(id)
            val byWorkout = rows.groupBy { it.workoutStartedAt }
            val points = byWorkout.map { (startedAt, list) ->
                val logged = list.map { LoggedSet(it.set.reps, it.set.seconds, it.set.weight) }
                val value = StatsCalculator.bestResult(exercise.kind, logged) ?: 0f
                ChartPointUi(Formatters.toLocalDate(startedAt), value)
            }
            // Пока грузили, ротация могла увести выбор дальше — не перетираем.
            _state.update {
                if (it.selectedExerciseId != id) {
                    it
                } else {
                    it.copy(chartPoints = points, chartCaption = captionFor(exercise.kind))
                }
            }
        }
    }

    private fun captionFor(kind: ExerciseKind): String = when (kind) {
        ExerciseKind.TIME -> "Максимум секунд за тренировку"
        ExerciseKind.REPS -> "Максимум повторений за тренировку"
        ExerciseKind.WEIGHT_REPS -> "Оценка 1ПМ, кг (формула Эпли)"
    }
}

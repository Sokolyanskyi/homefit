package com.homefit.app.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.domain.stats.StatsCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryItemUi(
    val workout: WorkoutEntity,
    val durationSeconds: Long,
    val setsCount: Int,
    val volume: Double,
)

data class HistoryUiState(
    val loading: Boolean = true,
    val items: List<HistoryItemUi> = emptyList(),
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val workoutRepo = (getApplication<HomeFitApp>()).workoutRepository

    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            workoutRepo.observeCompleted().collect { workouts ->
                val items = workouts.map { workout ->
                    val sets = workoutRepo.getSets(workout.id).map {
                        LoggedSet(it.reps, it.seconds, it.weight)
                    }
                    HistoryItemUi(
                        workout = workout,
                        durationSeconds = ((workout.endedAt ?: workout.startedAt) - workout.startedAt) / 1000,
                        setsCount = sets.size,
                        volume = StatsCalculator.totalVolume(sets),
                    )
                }
                _state.update { it.copy(loading = false, items = items) }
            }
        }
    }

    fun deleteWorkout(id: Long) {
        viewModelScope.launch { workoutRepo.deleteWorkout(id) }
    }
}

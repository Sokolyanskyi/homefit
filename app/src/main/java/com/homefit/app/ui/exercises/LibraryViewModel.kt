package com.homefit.app.ui.exercises

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.model.MuscleGroups
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val loading: Boolean = true,
    val exercises: List<ExerciseEntity> = emptyList(),
    val query: String = "",
    /** Редактируемое упражнение (null = диалог закрыт; id = 0 — новое). */
    val editing: ExerciseEntity? = null,
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val exerciseRepo = (getApplication<HomeFitApp>()).exerciseRepository

    private val _state = MutableStateFlow(LibraryUiState())
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            exerciseRepo.observeAll().collect { list ->
                _state.update { it.copy(loading = false, exercises = list) }
            }
        }
    }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    /** null — начать создание нового упражнения. */
    fun startEdit(exercise: ExerciseEntity?) {
        val target = exercise
            ?: ExerciseEntity(name = "", muscleGroup = MuscleGroups.CHEST, kind = ExerciseKind.REPS)
        _state.update { it.copy(editing = target) }
    }

    fun saveExercise(id: Long, name: String, muscleGroup: String, kind: ExerciseKind) {
        if (name.isBlank()) return
        viewModelScope.launch {
            if (id == 0L) {
                exerciseRepo.addCustom(name, muscleGroup, kind)
            } else {
                val existing = exerciseRepo.getById(id) ?: return@launch
                exerciseRepo.update(
                    existing.copy(name = name.trim(), muscleGroup = muscleGroup, kind = kind)
                )
            }
            _state.update { it.copy(editing = null) }
        }
    }

    /** Удаление своего упражнения — вызывается hold-кнопкой (подтверждено удержанием). */
    fun deleteExerciseById(id: Long) {
        viewModelScope.launch { exerciseRepo.deleteCustom(id) }
    }
}

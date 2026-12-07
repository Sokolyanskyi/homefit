package com.homefit.app.ui.weight

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.WeightEntryEntity
import com.homefit.app.domain.weight.WeightTips
import com.homefit.app.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WeightUiState(
    val loading: Boolean = true,
    /** Все записи по возрастанию времени — источник для графика и истории. */
    val entries: List<WeightEntryEntity> = emptyList(),
    val currentWeightKg: Float? = null,
    /** Дата последней записи (epoch millis). */
    val lastEntryAt: Long? = null,
    /** Изменение против записи недельной давности; null — с чем сравнивать нет. */
    val weekDeltaKg: Float? = null,
    /** Изменение с самой первой записи. */
    val totalDeltaKg: Float? = null,
    /** Тренд кг/нед по последним записям; null — данных мало. */
    val weeklyTrendKg: Float? = null,
    /** Есть ли запись за сегодня (повторная запись правит её, а не дублирует). */
    val hasTodayEntry: Boolean = false,
    /** Вес за эту неделю уже записан — баннер-напоминание не нужен. */
    val weekHasEntry: Boolean = false,
    val remindersEnabled: Boolean = true,
)

class WeightViewModel(application: Application) : AndroidViewModel(application) {

    private val weightRepo = (getApplication<HomeFitApp>()).weightRepository
    private val settingsRepo = (getApplication<HomeFitApp>()).settingsRepository

    private val _state = MutableStateFlow(WeightUiState())
    val state: StateFlow<WeightUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                weightRepo.observeEntries(),
                settingsRepo.weightRemindersEnabled,
            ) { entries, reminders ->
                entries to reminders
            }.collect { (entries, reminders) ->
                recompute(entries, reminders)
            }
        }
    }

    private fun recompute(entries: List<WeightEntryEntity>, reminders: Boolean) {
        val now = System.currentTimeMillis()
        val latest = entries.lastOrNull()

        // «За неделю»: против последней записи возрастом от 5 дней — она
        // точно из прошлой недели, даже если взвешивания не строго еженедельные.
        val weekAgoRef = entries.lastOrNull { it.recordedAt <= now - 5L * 24 * 60 * 60 * 1000 }

        // Тренд для советов: окно до 8 недель, чтобы давние колебания не
        // размывали текущую динамику.
        val windowStart = now - 8L * 7 * 24 * 60 * 60 * 1000
        val recent = entries.filter { it.recordedAt >= windowStart }
        val trend = WeightTips.weeklyTrend(recent.map { it.recordedAt to it.weightKg })

        val monday = Formatters.mondayOfWeek(LocalDate.now())
        _state.update {
            it.copy(
                loading = false,
                entries = entries,
                currentWeightKg = latest?.weightKg,
                lastEntryAt = latest?.recordedAt,
                weekDeltaKg = weekAgoRef?.let { ref -> latest?.weightKg?.minus(ref.weightKg) },
                totalDeltaKg = latest?.let { cur -> entries.firstOrNull()?.let { first -> cur.weightKg - first.weightKg } },
                weeklyTrendKg = trend,
                hasTodayEntry = entries.any { Formatters.toLocalDate(it.recordedAt) == LocalDate.now() },
                weekHasEntry = entries.any { Formatters.toLocalDate(it.recordedAt) >= monday },
                remindersEnabled = reminders,
            )
        }
    }

    /** Записать вес за сегодня: повторная запись в этот же день обновляет значение. */
    fun addWeight(weightKg: Float) {
        viewModelScope.launch { weightRepo.saveToday(weightKg) }
    }

    fun deleteEntry(entry: WeightEntryEntity) {
        viewModelScope.launch { weightRepo.delete(entry) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setWeightRemindersEnabled(enabled)
            if (enabled) {
                // Включили: ставим будильник на ближайший понедельник.
                com.homefit.app.notify.WeightReminder.scheduleNext(getApplication())
            } else {
                com.homefit.app.notify.WeightReminder.cancel(getApplication())
            }
        }
    }

    /**
     * Советы для вкладки «Вес»: 3 штуки, зависят от тренда и вращаются
     * раз в неделю (номер недели = эпоха-дни / 7).
     */
    fun tips(): List<WeightTips.Tip> {
        val rotation = (LocalDate.now().toEpochDay() / 7).toInt()
        return WeightTips.tips(
            WeightTips.Input(
                weeklyTrendKg = _state.value.weeklyTrendKg,
                entriesCount = _state.value.entries.size,
                rotationIndex = rotation,
            )
        )
    }
}

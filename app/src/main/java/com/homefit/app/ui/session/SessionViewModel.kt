package com.homefit.app.ui.session

import android.app.AlarmManager
import android.app.Application
import android.os.Build
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.data.db.entities.ProgramExerciseEntity
import com.homefit.app.data.db.entities.ProgressionStateEntity
import com.homefit.app.data.db.entities.WorkoutSetEntity
import com.homefit.app.domain.coach.CoachEngine
import com.homefit.app.domain.coach.CoachExerciseInput
import com.homefit.app.domain.coach.CoachTip
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.domain.progression.ProgressionEngine
import com.homefit.app.domain.progression.ProgressionInput
import com.homefit.app.domain.progression.ProgressionSuggestion
import com.homefit.app.domain.stats.StatsCalculator
import com.homefit.app.notify.RestAlarm
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Цели упражнения: план программы, поверх него — принятая прогрессия. */
data class SessionTarget(
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val targetSeconds: Int,
    val restSeconds: Int,
    val hasPlan: Boolean,
    /** Принятый рабочий вес; null — работа без веса. */
    val weightKg: Float? = null,
) {
    companion object {
        fun fromPlan(row: ProgramExerciseEntity) = SessionTarget(
            targetSets = row.targetSets,
            targetRepsMin = row.targetRepsMin,
            targetRepsMax = row.targetRepsMax,
            targetSeconds = row.targetSeconds,
            restSeconds = row.restSeconds,
            hasPlan = true,
        )

        fun default() = SessionTarget(
            targetSets = 3,
            targetRepsMin = 8,
            targetRepsMax = 12,
            targetSeconds = 40,
            restSeconds = 60,
            hasPlan = false,
        )
    }

    fun withOverride(state: ProgressionStateEntity) = copy(
        targetRepsMin = state.repsMin,
        targetRepsMax = state.repsMax,
        targetSeconds = state.seconds,
        weightKg = state.weightKg,
    )

    fun targetText(kind: ExerciseKind): String = when (kind) {
        ExerciseKind.TIME -> "${targetSets} × ${targetSeconds}с"
        ExerciseKind.REPS -> "$targetSets × $targetRepsMin–$targetRepsMax"
        ExerciseKind.WEIGHT_REPS -> {
            val weight = weightKg?.takeIf { it > 0f }?.let { " · ${fmtWeight(it)} кг" } ?: ""
            "$targetSets × $targetRepsMin–$targetRepsMax$weight · отдых ${restSeconds}с"
        }
    }
}

private fun fmtWeight(w: Float): String =
    if (w % 1f == 0f) w.toInt().toString() else w.toString()

data class SessionExerciseUi(
    val exercise: ExerciseEntity,
    val sets: List<WorkoutSetEntity>,
    val target: SessionTarget,
    val suggestion: ProgressionSuggestion?,
    /** Подсказка содержит конкретное изменение — её можно принять. */
    val canAccept: Boolean = false,
    /** Советы встроенного тренера: техника, отдых, что дальше. */
    val coachTips: List<CoachTip> = emptyList(),
)

data class SessionSummaryUi(
    val setsCount: Int,
    val totalVolume: Double,
    val totalReps: Int,
    val totalSeconds: Int,
    val durationSeconds: Long,
    /** Заметка тренера: сравнение объёма с прошлой такой тренировкой. */
    val note: CoachTip? = null,
)

data class SessionUiState(
    val loading: Boolean = true,
    val workoutId: Long = 0,
    val workoutName: String = "",
    val startedAt: Long = 0,
    val exercises: List<SessionExerciseUi> = emptyList(),
    val allExercises: List<ExerciseEntity> = emptyList(),
    val summary: SessionSummaryUi? = null,
    /** Нет разрешения на точные будильники — отдых может опоздать. */
    val askExactAlarm: Boolean = false,
    /** Совет тренера уровня тренировки: что делать прямо сейчас. */
    val workoutTip: CoachTip? = null,
    /** Секунды до автоскрытия клавиатуры в полях подхода; 0 — не скрывать. */
    val keyboardHideSeconds: Int = com.homefit.app.data.SettingsRepository.KEYBOARD_HIDE_DEFAULT,
)

/** Тикающее состояние отдыха — вынесено из общего состояния, чтобы
 *  посекундный отсчёт не перерисовывал список карточек. */
data class RestUiState(
    val remaining: Int? = null,
    val total: Int = 60,
    val justFinished: Boolean = false,
)

class SessionViewModel(application: Application, private val workoutId: Long) : AndroidViewModel(application) {

    private val app = getApplication<HomeFitApp>()
    private val workoutRepo = app.workoutRepository
    private val programRepo = app.programRepository
    private val exerciseRepo = app.exerciseRepository
    private val progressionRepo = app.progressionRepository

    private val _state = MutableStateFlow(SessionUiState(workoutId = workoutId))
    val state: StateFlow<SessionUiState> = _state.asStateFlow()

    /** Секундный таймер тренировки — отдельный поток, читается только часами. */
    private val _elapsed = MutableStateFlow(0L)
    val elapsed: StateFlow<Long> = _elapsed.asStateFlow()

    /** Отдых — отдельный поток: кольцо и баннер читают его, список не трогает. */
    private val _rest = MutableStateFlow(RestUiState())
    val rest: StateFlow<RestUiState> = _rest.asStateFlow()

    private var plan: List<ProgramExerciseEntity> = emptyList()
    private var lastSets: List<WorkoutSetEntity> = emptyList()
    private var overrides: Map<Long, ProgressionStateEntity> = emptyMap()
    private var suggestions: Map<Long, ProgressionSuggestion?> = emptyMap()
    private val extraExerciseIds = mutableListOf<Long>()
    private var restJob: Job? = null
    private var finishedFlagJob: Job? = null

    /** Дедлайн отдыха на монотонных часах: переживает смену системного времени. */
    private var restDeadline: Long = 0L

    /** Тот же дедлайн в wall-clock времени — для сохранения и RTC-будильника. */
    private var restEndsAt: Long = 0L

    /** Смещение старта тренировки на монотонных часах — для честного таймера. */
    private var startAnchor: Long = 0L

    init {
        viewModelScope.launch {
            val workout = workoutRepo.getById(workoutId)
            if (workout == null) {
                _state.update { it.copy(loading = false) }
                return@launch
            }
            plan = workout.programDayId?.let { programRepo.getDayExercises(it) } ?: emptyList()
            startAnchor = SystemClock.elapsedRealtime() - (System.currentTimeMillis() - workout.startedAt)
            _state.update {
                it.copy(loading = false, workoutName = workout.name, startedAt = workout.startedAt)
            }

            // Swipe-back убивает ViewModel вместе с экраном. Дополнительные
            // упражнения и отдых живут в DataStore — возврат в тренировку
            // продолжает её с того же места, а не с чистого листа.
            val stored = app.settingsRepository.activeSession.first()
            if (stored?.workoutId == workoutId && workout.endedAt == null) {
                extraExerciseIds += stored.extraExerciseIds
                restoreRest(stored.restEndsAt, stored.restTotal)
            } else if (stored?.workoutId == workoutId) {
                app.applicationScope.launch { app.settingsRepository.clearSessionState() }
            }

            launch {
                workoutRepo.observeSets(workoutId).collect { sets ->
                    lastSets = sets
                    refreshSuggestions()
                    rebuild()
                }
            }
            launch {
                exerciseRepo.observeAll().collect { list ->
                    _state.update { it.copy(allExercises = list) }
                    rebuild()
                }
            }
            launch {
                progressionRepo.observeAll().collect { list ->
                    overrides = list.associateBy { it.exerciseId }
                    refreshSuggestions()
                    rebuild()
                }
            }
            launch {
                app.settingsRepository.keyboardHideSeconds.collect { seconds ->
                    _state.update { it.copy(keyboardHideSeconds = seconds) }
                }
            }
            launch {
                while (isActive) {
                    delay(1000)
                    _elapsed.value = (SystemClock.elapsedRealtime() - startAnchor) / 1000
                }
            }
            checkExactAlarmPermission()
        }
    }

    /**
     * Точный будильник отдыха на Android 12+ требует разрешения. Без него
     * система даёт окно в десятки секунд — при отдыхе в минуту уведомление
     * приходит, когда уже пора делать следующий подход. Спрашиваем один раз.
     */
    private suspend fun checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val manager = app.getSystemService(AlarmManager::class.java) ?: return
        if (manager.canScheduleExactAlarms()) return
        if (app.settingsRepository.exactAlarmAsked.first()) return
        _state.update { it.copy(askExactAlarm = true) }
    }

    fun dismissExactAlarmAsk() {
        _state.update { it.copy(askExactAlarm = false) }
        viewModelScope.launch { app.settingsRepository.setExactAlarmAsked() }
    }

    /** Сохраняем только то, чего нет в базе: список «сверху плана» и отдых. */
    private fun persistSession() {
        // Не viewModelScope: свайп «назад» убивает ViewModel раньше, чем
        // DataStore успеет записать состояние.
        app.applicationScope.launch {
            app.settingsRepository.saveSessionState(
                workoutId = workoutId,
                extraExerciseIds = extraExerciseIds,
                restEndsAt = restEndsAt,
                restTotal = _rest.value.total,
            )
        }
    }

    /** Остановка отдыха без записи — используется перед очисткой всей сессии. */
    private fun stopRestLocal() {
        restJob?.cancel()
        restJob = null
        restDeadline = 0L
        restEndsAt = 0L
        RestAlarm.cancel(app)
        _rest.value = RestUiState()
    }

    private fun rebuild() {
        val exerciseById = _state.value.allExercises.associateBy { it.id }
        val grouped = lastSets.groupBy { it.exerciseId }

        val order = mutableListOf<Long>()
        plan.forEach { row -> if (row.exerciseId !in order) order += row.exerciseId }
        extraExerciseIds.forEach { id -> if (id !in order) order += id }
        lastSets.forEach { s -> if (s.exerciseId !in order) order += s.exerciseId }

        val list = order.mapNotNull { id ->
            val exercise = exerciseById[id] ?: return@mapNotNull null
            val target = targetFor(id)
            val suggestion = suggestions[id]
            val sets = grouped[id].orEmpty().sortedBy { it.position }
            SessionExerciseUi(
                exercise = exercise,
                sets = sets,
                target = target,
                suggestion = suggestion,
                canAccept = suggestion != null && applySuggestion(target, suggestion) != null,
                coachTips = coachTipsFor(exercise, target, sets, suggestion),
            )
        }
        // «Текущее» упражнение — то, куда лег последний записанный подход:
        // тренер ведёт пользователя по его следам, а не строго по плану.
        val currentIndex = lastSets.maxByOrNull { it.id }?.exerciseId
            ?.let { id -> list.indexOfFirst { it.exercise.id == id } }
            ?.takeIf { it >= 0 }
        val workoutTip = CoachEngine.workoutTip(
            inputs = list.map { it.toCoachInput() },
            currentIndex = currentIndex,
        )
        _state.update { it.copy(exercises = list, workoutTip = workoutTip) }
    }

    /** Снимок для тренера: план и подходы текущей тренировки. */
    private fun SessionExerciseUi.toCoachInput() = CoachExerciseInput(
        name = exercise.name,
        muscleGroup = exercise.muscleGroup,
        kind = exercise.kind,
        targetSets = target.targetSets,
        targetRepsMin = target.targetRepsMin,
        targetRepsMax = target.targetRepsMax,
        targetSeconds = target.targetSeconds,
        restSeconds = target.restSeconds,
        setsDone = sets.map { LoggedSet(it.reps, it.seconds, it.weight) },
    )

    /**
     * Советы карточки: техника — всегда, отдых — по состоянию подходов,
     * «что дальше» — если прогрессия не подсказывает своё (без дублей).
     */
    private fun coachTipsFor(
        exercise: ExerciseEntity,
        target: SessionTarget,
        sets: List<WorkoutSetEntity>,
        suggestion: ProgressionSuggestion?,
    ): List<CoachTip> {
        val input = CoachExerciseInput(
            name = exercise.name,
            muscleGroup = exercise.muscleGroup,
            kind = exercise.kind,
            targetSets = target.targetSets,
            targetRepsMin = target.targetRepsMin,
            targetRepsMax = target.targetRepsMax,
            targetSeconds = target.targetSeconds,
            restSeconds = target.restSeconds,
            setsDone = sets.map { LoggedSet(it.reps, it.seconds, it.weight) },
        )
        val tips = mutableListOf(CoachEngine.techniqueTip(input))
        CoachEngine.restTip(input)?.let { tips += it }
        if (suggestion == null || input.setsDone.size >= input.targetSets) {
            CoachEngine.nextTip(input)?.let { tips += it }
        }
        return tips
    }

    /** План программы, перекрытый принятой прогрессией. */
    private fun targetFor(exerciseId: Long): SessionTarget {
        val planRow = plan.firstOrNull { it.exerciseId == exerciseId }
        val base = planRow?.let { SessionTarget.fromPlan(it) } ?: SessionTarget.default()
        val override = overrides[exerciseId] ?: return base
        return base.withOverride(override)
    }

    /**
     * Пересчёт подсказок для всех упражнений сессии. Дешёвый по числу запросов:
     * на упражнение один проход по его истории; вызывается на изменение подходов,
     * библиотеки и принятой прогрессии — то есть редко.
     */
    private suspend fun refreshSuggestions() {
        val ids = buildList {
            plan.forEach { if (it.exerciseId !in this) add(it.exerciseId) }
            extraExerciseIds.forEach { if (it !in this) add(it) }
            lastSets.forEach { if (it.exerciseId !in this) add(it.exerciseId) }
        }
        val map = mutableMapOf<Long, ProgressionSuggestion?>()
        ids.forEach { id ->
            map[id] = computeSuggestion(id, targetFor(id))
        }
        suggestions = map
    }

    private suspend fun computeSuggestion(
        exerciseId: Long,
        target: SessionTarget,
    ): ProgressionSuggestion? {
        val exercise = exerciseRepo.getById(exerciseId) ?: return null
        val history = workoutRepo.completedSetsForExercise(exerciseId)
            .filter { it.workoutId != workoutId }
        val lastWorkoutId = history.firstOrNull()?.workoutId ?: return null
        val sets = history.filter { it.workoutId == lastWorkoutId }
            .sortedBy { it.position }
            .map { LoggedSet(it.reps, it.seconds, it.weight) }
        val input = ProgressionInput(
            kind = exercise.kind,
            targetSets = target.targetSets,
            targetRepsMin = target.targetRepsMin,
            targetRepsMax = target.targetRepsMax,
            targetSeconds = target.targetSeconds,
        )
        return ProgressionEngine.suggest(input, sets)
    }

    /**
     * Принятие подсказки: цель сдвигается и сохраняется в `progression_state`.
     * Ширина диапазона повторений сохраняется — «добавь» двигает окно вверх,
     * «снизь планку» ставит новый минимум. Вес и время берутся из подсказки.
     */
    fun acceptSuggestion(exerciseId: Long) {
        viewModelScope.launch {
            val item = _state.value.exercises.firstOrNull { it.exercise.id == exerciseId } ?: return@launch
            val suggestion = item.suggestion ?: return@launch
            val next = applySuggestion(item.target, suggestion) ?: return@launch
            progressionRepo.save(
                ProgressionStateEntity(
                    exerciseId = exerciseId,
                    repsMin = next.targetRepsMin,
                    repsMax = next.targetRepsMax,
                    seconds = next.targetSeconds,
                    weightKg = next.weightKg,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    /** Возвращает новую цель или null, если подсказка не содержит изменений. */
    private fun applySuggestion(base: SessionTarget, s: ProgressionSuggestion): SessionTarget? {
        val reps = s.suggestedReps
        val seconds = s.suggestedSeconds
        val weight = s.suggestedWeightKg
        if (reps == null && seconds == null && weight == null) return null

        var min = base.targetRepsMin
        var max = base.targetRepsMax
        if (reps != null) {
            val width = (base.targetRepsMax - base.targetRepsMin).coerceAtLeast(0)
            if (reps >= base.targetRepsMax) {
                max = reps
                min = (reps - width).coerceAtLeast(1)
            } else {
                min = reps
                max = reps + width
            }
        }
        val next = base.copy(
            targetRepsMin = min,
            targetRepsMax = max,
            targetSeconds = seconds ?: base.targetSeconds,
            weightKg = weight ?: base.weightKg,
        )
        return next.takeIf { it != base }
    }

    fun addSet(exerciseId: Long, reps: Int?, seconds: Int?, weight: Float?) {
        viewModelScope.launch {
            // Номер — за текущим максимумом, иначе удаление среднего подхода
            // выдаёт следующему занятый номер и порядок карточек едет.
            val position = (lastSets
                .filter { it.exerciseId == exerciseId }
                .maxOfOrNull { it.position } ?: -1) + 1
            val newSet = WorkoutSetEntity(
                workoutId = workoutId,
                exerciseId = exerciseId,
                position = position,
                reps = reps,
                seconds = seconds,
                weight = weight,
                done = true,
            )
            workoutRepo.addSet(newSet)
            val item = _state.value.exercises.firstOrNull { it.exercise.id == exerciseId }
            // Отдых советует тренер: план, а если подход не дотянул до цели —
            // надбавка, чтобы следующий подход был полноценным.
            val restSeconds = item?.let {
                CoachEngine.recommendedRestSeconds(
                    it.toCoachInput().copy(
                        setsDone = it.sets.map { s -> LoggedSet(s.reps, s.seconds, s.weight) } +
                            LoggedSet(reps, seconds, weight),
                    )
                )
            } ?: item?.target?.restSeconds ?: 60
            startRest(restSeconds)
        }
    }

    fun deleteSet(setId: Long) {
        viewModelScope.launch { workoutRepo.deleteSet(setId) }
    }

    fun addExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            extraExerciseIds += exercise.id
            refreshSuggestions()
            rebuild()
            persistSession()
        }
    }

    /**
     * Отдых с дедлайном на монотонных часах. Уведомление ставит AlarmManager,
     * поэтому оно дойдёт, даже если процесс выгрузили; UI считает остаток от
     * дедлайна, а не вычитанием единицы, и не уплывает при пропущенных тиках.
     */
    fun startRest(seconds: Int) {
        restJob?.cancel()
        if (seconds <= 0) {
            skipRest()
            return
        }
        beginRest(
            endsAt = System.currentTimeMillis() + seconds * 1000L,
            left = seconds,
            total = seconds,
        )
        persistSession()
    }

    /** Возврат в тренировку: дедлайн уже сохранён, будильник переставляем на него же. */
    private fun restoreRest(endsAt: Long, total: Int) {
        if (endsAt <= 0L || total <= 0) return
        val left = ((endsAt - System.currentTimeMillis()) / 1000L).toInt()
        if (left <= 0) {
            app.applicationScope.launch {
                app.settingsRepository.saveSessionState(workoutId, extraExerciseIds)
            }
            return
        }
        beginRest(endsAt, left.coerceAtMost(total), total)
    }

    private fun beginRest(endsAt: Long, left: Int, total: Int) {
        restEndsAt = endsAt
        restDeadline = SystemClock.elapsedRealtime() + left * 1000L
        _rest.value = RestUiState(remaining = left, total = total, justFinished = false)
        RestAlarm.scheduleAt(app, endsAt)
        runRestTicker()
    }

    private fun runRestTicker() {
        restJob?.cancel()
        restJob = viewModelScope.launch {
            while (isActive) {
                val left = ((restDeadline - SystemClock.elapsedRealtime()) / 1000L).toInt()
                if (left <= 0) {
                    restEndsAt = 0L
                    _rest.value = RestUiState(
                        remaining = null,
                        total = _rest.value.total,
                        justFinished = true,
                    )
                    clearFinishedFlagSoon()
                    app.applicationScope.launch {
                        // Между окончанием и записью мог начаться новый отдых.
                        if (restEndsAt == 0L) {
                            app.settingsRepository.saveSessionState(workoutId, extraExerciseIds)
                        }
                    }
                    break
                }
                _rest.update { it.copy(remaining = left) }
                delay(250)
            }
        }
    }

    fun skipRest() {
        stopRestLocal()
        persistSession()
    }

    private fun clearFinishedFlagSoon() {
        finishedFlagJob?.cancel()
        finishedFlagJob = viewModelScope.launch {
            delay(3000)
            _rest.update { if (it.justFinished) it.copy(justFinished = false) else it }
        }
    }

    fun finishWorkout() {
        viewModelScope.launch {
            stopRestLocal()
            val sets = lastSets.map { LoggedSet(it.reps, it.seconds, it.weight) }
            val volume = StatsCalculator.totalVolume(sets)
            val name = _state.value.workoutName
            // Прошлая тренировка с тем же названием — база для сравнения объёма.
            val previousVolume = workoutRepo.previousCompletedByName(name, workoutId)
                ?.let { prev ->
                    StatsCalculator.totalVolume(
                        workoutRepo.getSets(prev.id).map { LoggedSet(it.reps, it.seconds, it.weight) }
                    )
                }
            val summary = SessionSummaryUi(
                setsCount = sets.size,
                totalVolume = volume,
                totalReps = StatsCalculator.totalReps(sets),
                totalSeconds = StatsCalculator.totalSeconds(sets),
                durationSeconds = (SystemClock.elapsedRealtime() - startAnchor) / 1000,
                note = CoachEngine.summaryTip(
                    volume = volume,
                    reps = StatsCalculator.totalReps(sets),
                    setsCount = sets.size,
                    previousVolume = previousVolume,
                ),
            )
            workoutRepo.finishWorkout(workoutId)
            app.applicationScope.launch { app.settingsRepository.clearSessionState() }
            _state.update { it.copy(summary = summary) }
        }
    }

    fun discardWorkout() {
        stopRestLocal()
        // Экран закрывается сразу после вызова — ViewModel уже не гарантирует
        // выполнение coroutine, поэтому удаление живёт в области приложения.
        app.applicationScope.launch {
            workoutRepo.deleteWorkout(workoutId)
            app.settingsRepository.clearSessionState()
        }
    }
}

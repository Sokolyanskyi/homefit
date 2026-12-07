package com.homefit.app.ui.today

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homefit.app.HomeFitApp
import com.homefit.app.data.db.entities.WorkoutEntity
import com.homefit.app.domain.coach.CoachTip
import com.homefit.app.domain.coach.DailyCoach
import com.homefit.app.domain.coach.DailyCoachInput
import com.homefit.app.domain.model.MuscleGroups
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.domain.stats.StatsCalculator
import com.homefit.app.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.homefit.app.ui.theme.Themes
import java.time.LocalDate

/** «Тренировка дня» — следующий день активной программы или ротация готовых. */
data class WorkoutOfDayUi(
    val programId: Long,
    val dayId: Long,
    val programName: String,
    val dayName: String,
    val exerciseCount: Int,
    val estMinutes: Int,
    val categoryGroup: String,
    val photoExerciseName: String?,
    val isRestDay: Boolean = false,
) {
    val categoryLabel: String
        get() = if (isRestDay) "Отдых" else MuscleGroups.label(categoryGroup)
}

/** Короткая готовая тренировка из списка программ. */
data class QuickWorkoutUi(
    val programId: Long,
    val dayId: Long,
    val title: String,
    val categoryGroup: String,
    val exerciseCount: Int,
    val estMinutes: Int,
    val photoExerciseName: String?,
) {
    val categoryLabel: String
        get() = MuscleGroups.label(categoryGroup)
}

/** Активная программа с прогрессом по дням. */
data class MyProgramUi(
    val programId: Long,
    val name: String,
    val totalDays: Int,
    val doneDays: Int,
    val nextDayId: Long?,
    val nextDayName: String?,
)

/** Напоминание «пора взвеситься» на Главной: вес за текущую неделю не записан. */
data class WeightBannerUi(
    /** Записей нет вообще — призыв к первой записи, а не к недельной. */
    val firstTime: Boolean,
    val lastWeightKg: Float?,
    val lastEntryDate: LocalDate?,
)

data class TodayUiState(
    val loading: Boolean = true,
    val activeWorkoutId: Long? = null,
    val activeWorkoutName: String? = null,
    val workoutsThisWeek: Int = 0,
    val volumeThisWeek: Double = 0.0,
    val repsThisWeek: Int = 0,
    val weekStreak: Int = 0,
    val weekDone: Set<Int> = emptySet(),
    val activeSecondsThisWeek: Long = 0,
    val lastWorkoutId: Long? = null,
    val lastWorkoutTitle: String? = null,
    val lastWorkoutSubtitle: String? = null,
    val daily: WorkoutOfDayUi? = null,
    val quickWorkouts: List<QuickWorkoutUi> = emptyList(),
    val myProgram: MyProgramUi? = null,
    /** Советы тренера на сегодня: восстановление, цель недели, баланс групп. */
    val coachTips: List<CoachTip> = emptyList(),
    /** Напоминание о весе за эту неделю; null — запись есть, баннер не нужен. */
    val weightBanner: WeightBannerUi? = null,
)

class TodayViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        /** Цель недели для кольца прогресса. */
        const val WEEKLY_GOAL = 4

        /** Секунды на подход в оценке длительности тренировки. */
        private const val SECONDS_PER_SET = 35
    }

    private val workoutRepo = (getApplication<HomeFitApp>()).workoutRepository
    private val programRepo = (getApplication<HomeFitApp>()).programRepository
    private val exerciseRepo = (getApplication<HomeFitApp>()).exerciseRepository
    private val settingsRepo = (getApplication<HomeFitApp>()).settingsRepository
    private val weightRepo = (getApplication<HomeFitApp>()).weightRepository

    private val _state = MutableStateFlow(TodayUiState())
    val state: StateFlow<TodayUiState> = _state.asStateFlow()

    val themeId: StateFlow<String> = settingsRepo.themeId
        .stateIn(viewModelScope, SharingStarted.Eagerly, Themes.DEFAULT_ID)

    /** Оформление: «system» / «light» / «dark». */
    val themeMode: StateFlow<String> = settingsRepo.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, "system")

    private var lastProgramId: Long? = null

    /** Старт уже идёт — второй тап по карточке игнорируется. */
    private var startingWorkout = false

    init {
        // Один поток данных вместо двух независимых collect: раньше прогрев
        // DataStore успевал пересчитать экран с пустой историей и Главная на
        // секунды показывала «нет тренировок» при живых данных в базе.
        viewModelScope.launch {
            combine(
                workoutRepo.observeCompleted(),
                settingsRepo.lastProgramId,
                weightRepo.observeEntries(),
            ) { workouts, id, weights -> Triple(workouts, id, weights) }
                .collect { (workouts, id, weights) ->
                    lastProgramId = id
                    recompute(workouts, weights)
                }
        }
    }

    fun setTheme(id: String) {
        viewModelScope.launch { settingsRepo.setTheme(id) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    /** Секунды автоскрытия клавиатуры в полях подхода; 0 — не скрывать. */
    val keyboardHideSeconds: StateFlow<Int> = settingsRepo.keyboardHideSeconds
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            com.homefit.app.data.SettingsRepository.KEYBOARD_HIDE_DEFAULT,
        )

    fun setKeyboardHideSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepo.setKeyboardHideSeconds(seconds) }
    }

    private suspend fun recompute(
        completed: List<WorkoutEntity>,
        weightEntries: List<com.homefit.app.data.db.entities.WeightEntryEntity> = emptyList(),
    ) {
        val monday = Formatters.mondayOfWeek(LocalDate.now())
        val thisWeek = completed.filter { Formatters.toLocalDate(it.startedAt) >= monday }

        // Неделя — одним запросом по подходам. Раньше здесь был N+1:
        // getSets() в цикле по каждой тренировке на каждое изменение базы.
        val weekSets = workoutRepo.setsSince(Formatters.startOfDayMillis(monday))
            .map { LoggedSet(it.reps, it.seconds, it.weight) }
        val volume = StatsCalculator.totalVolume(weekSets)
        val reps = StatsCalculator.totalReps(weekSets)
        val activeSeconds = thisWeek.sumOf { w ->
            ((w.endedAt ?: w.startedAt) - w.startedAt) / 1000
        }

        // Стрик: сколько последних недель подряд (начиная с текущей, если в ней
        // уже есть тренировка) была хотя бы одна тренировка.
        var streak = 0
        var weekStart = monday
        if (thisWeek.isEmpty()) weekStart = weekStart.minusWeeks(1)
        while (true) {
            val weekEnd = weekStart.plusWeeks(1)
            val hasWorkout = completed.any {
                val d = Formatters.toLocalDate(it.startedAt)
                d >= weekStart && d < weekEnd
            }
            if (hasWorkout) {
                streak++
                weekStart = weekStart.minusWeeks(1)
            } else break
        }

        val active = workoutRepo.getActiveWorkout()
        val last = completed.firstOrNull()
        val lastSubtitle = last?.let {
            val duration = ((it.endedAt ?: it.startedAt) - it.startedAt) / 1000
            val sets = workoutRepo.getSets(it.id).map { s -> LoggedSet(s.reps, s.seconds, s.weight) }
            "${Formatters.workoutDate(it.startedAt)} · ${Formatters.duration(duration)} · " +
                "объём ${Formatters.volume(StatsCalculator.totalVolume(sets))}"
        }

        val doneDayIds = completed.mapNotNull { it.programDayId }.toSet()
        val daily = pickDaily(doneDayIds)
        val quick = pickQuickWorkouts()
        val tips = coachTips(completed, daily, thisWeek.size, active != null)

        // Баннер «пора взвеситься»: вес за текущую неделю не записан.
        val latestWeight = weightEntries.lastOrNull()
        val weightBanner = if (latestWeight != null &&
            Formatters.toLocalDate(latestWeight.recordedAt) >= monday
        ) {
            null
        } else {
            WeightBannerUi(
                firstTime = weightEntries.isEmpty(),
                lastWeightKg = latestWeight?.weightKg,
                lastEntryDate = latestWeight?.let { Formatters.toLocalDate(it.recordedAt) },
            )
        }

        _state.update {
            it.copy(
                loading = false,
                activeWorkoutId = active?.id,
                activeWorkoutName = active?.name,
                workoutsThisWeek = thisWeek.size,
                volumeThisWeek = volume,
                repsThisWeek = reps,
                weekStreak = streak,
                weekDone = thisWeek.map { w ->
                    Formatters.toLocalDate(w.startedAt).dayOfWeek.value
                }.toSet(),
                activeSecondsThisWeek = activeSeconds,
                lastWorkoutId = last?.id,
                lastWorkoutTitle = last?.name,
                lastWorkoutSubtitle = lastSubtitle,
                daily = daily,
                quickWorkouts = quick,
                myProgram = myProgram(doneDayIds),
                coachTips = tips,
                weightBanner = weightBanner,
            )
        }
    }

    /**
     * Советы тренера на главный экран. Один запрос по подходам за 7 дней:
     * группы с нулём подходов и перекос недели считаются из него же.
     */
    private suspend fun coachTips(
        completed: List<WorkoutEntity>,
        daily: WorkoutOfDayUi?,
        workoutsThisWeek: Int,
        activeWorkout: Boolean,
    ): List<CoachTip> {
        val today = LocalDate.now()
        val weekAgo = Formatters.startOfDayMillis(today.minusDays(6))
        val recent = workoutRepo.setsWithGroupSince(weekAgo)
        val threeDaysAgo = Formatters.startOfDayMillis(today.minusDays(2))
        return DailyCoach.tips(
            DailyCoachInput(
                today = today,
                lastWorkoutDate = completed.firstOrNull()?.let { Formatters.toLocalDate(it.startedAt) },
                workoutsThisWeek = workoutsThisWeek,
                weeklyGoal = WEEKLY_GOAL,
                plannedTitle = daily?.dayName,
                plannedGroup = daily?.categoryGroup,
                setsByGroup = recent.groupingBy { it.muscleGroup.lowercase() }.eachCount(),
                groupsLastThreeDays = recent
                    .filter { it.workoutStartedAt >= threeDaysAgo }
                    .map { it.muscleGroup.lowercase() }
                    .toSet(),
                activeWorkout = activeWorkout,
            )
        )
    }

    /** Активная программа с прогрессом по дням (из последней открытой программы). */
    private suspend fun myProgram(doneDayIds: Set<Long>): MyProgramUi? {
        val id = lastProgramId ?: return null
        val program = programRepo.getWithDays(id) ?: return null
        val days = program.days.sortedBy { d -> d.day.position }
        val done = days.count { it.day.id in doneDayIds }
        val next = days.firstOrNull { it.day.id !in doneDayIds }
        return MyProgramUi(
            programId = id,
            name = program.program.name,
            totalDays = days.size,
            doneDays = done,
            nextDayId = next?.day?.id,
            nextDayName = next?.day?.name,
        )
    }

    /**
     * «Тренировка дня»: если открыта программа — первый ещё не выполненный её
     * день (все выполнены — начинаем с первого); иначе ротация готовых программ
     * по дню года.
     */
    private suspend fun pickDaily(doneDayIds: Set<Long>): WorkoutOfDayUi? {
        val programs = programRepo.getAllPrograms().sortedBy { it.id }
        if (programs.isEmpty()) return null

        lastProgramId?.let { id ->
            val program = programs.firstOrNull { it.id == id } ?: return@let
            val days = programRepo.getDays(id)
            val next = days.firstOrNull { it.id !in doneDayIds } ?: days.firstOrNull()
            if (next != null) return buildDaily(program, next)
        }

        val dayOfYear = LocalDate.now().dayOfYear - 1
        val program = programs[dayOfYear % programs.size]
        val days = programRepo.getDays(program.id)
        val day = days.getOrNull((dayOfYear / programs.size) % days.size) ?: return null
        return buildDaily(program, day)
    }

    private suspend fun buildDaily(
        program: com.homefit.app.data.db.entities.ProgramEntity,
        day: com.homefit.app.data.db.entities.ProgramDayEntity,
    ): WorkoutOfDayUi? {
        val rows = programRepo.getDayExercises(day.id)
        if (rows.isEmpty()) {
            return WorkoutOfDayUi(
                programId = program.id,
                dayId = day.id,
                programName = program.name,
                dayName = day.name,
                exerciseCount = 0,
                estMinutes = 0,
                categoryGroup = MuscleGroups.CORE,
                photoExerciseName = null,
                isRestDay = true,
            )
        }
        val exercises = exerciseRepo.getByIds(rows.map { it.exerciseId })
        val byId = exercises.associateBy { it.id }
        val minutes = rows.sumOf { it.targetSets * (SECONDS_PER_SET + it.restSeconds) } / 60
        return WorkoutOfDayUi(
            programId = program.id,
            dayId = day.id,
            programName = program.name,
            dayName = day.name,
            exerciseCount = rows.size,
            estMinutes = minutes,
            categoryGroup = dominantGroup(rows.mapNotNull { byId[it.exerciseId]?.muscleGroup }),
            photoExerciseName = byId[rows.first().exerciseId]?.name,
            isRestDay = false,
        )
    }

    /** Три коротких готовых тренировки; если именованных не нашлось — самые компактные. */
    private suspend fun pickQuickWorkouts(): List<QuickWorkoutUi> {
        val programs = programRepo.getAllPrograms().sortedBy { it.id }
        if (programs.isEmpty()) return emptyList()
        val preferred = listOf("Пресс за 10 минут", "Утро 15 минут", "HIIT жиросжигание")
        val chosen = preferred.mapNotNull { name -> programs.firstOrNull { it.name == name } }
            .ifEmpty { programs.take(3) }

        return chosen.mapNotNull { program ->
            val day = programRepo.getDays(program.id).firstOrNull() ?: return@mapNotNull null
            val rows = programRepo.getDayExercises(day.id)
            if (rows.isEmpty()) return@mapNotNull null
            val exercises = exerciseRepo.getByIds(rows.map { it.exerciseId })
            val byId = exercises.associateBy { it.id }
            QuickWorkoutUi(
                programId = program.id,
                dayId = day.id,
                title = program.name,
                categoryGroup = dominantGroup(rows.mapNotNull { byId[it.exerciseId]?.muscleGroup }),
                exerciseCount = rows.size,
                estMinutes = rows.sumOf { it.targetSets * (SECONDS_PER_SET + it.restSeconds) } / 60,
                photoExerciseName = byId[rows.first().exerciseId]?.name,
            )
        }
    }

    /** Самая частая группа мышц в списке (для цветового кодирования карточек). */
    private fun dominantGroup(groups: List<String>): String =
        groups.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: MuscleGroups.CARDIO

    fun startFreeWorkout(onStarted: (Long) -> Unit) {
        if (startingWorkout) return
        startingWorkout = true
        viewModelScope.launch {
            try {
                val id = workoutRepo.startWorkout("Свободная тренировка", null)
                onStarted(id)
            } finally {
                startingWorkout = false
            }
        }
    }

    /**
     * Старт дня программы. Двойной тап раньше создавал две тренировки и два
     * экрана сессии: одна строка оставалась открытой и всплывала на Главной
     * как «продолжить тренировку». Флаг делает старт однократным.
     */
    fun startProgramDay(dayId: Long, name: String, onStarted: (Long) -> Unit) {
        if (startingWorkout) return
        startingWorkout = true
        viewModelScope.launch {
            try {
                val id = workoutRepo.startWorkout(name, dayId)
                onStarted(id)
            } finally {
                startingWorkout = false
            }
        }
    }
}

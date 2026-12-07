package com.homefit.app.domain.catalog

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.model.MuscleGroups
import kotlin.math.roundToInt

/** Верхний ряд каталога: категория тренировки. */
enum class WorkoutCategory(val id: String, val label: String) {
    STRENGTH("strength", "Сила"),
    CARDIO("cardio", "Кардио"),
    YOGA("yoga", "Йога"),
    STRETCH("stretch", "Растяжка"),
    ;

    companion object {
        fun fromId(id: String): WorkoutCategory? = values().firstOrNull { it.id == id }
    }
}

/** Уровень подготовки — вторая строка карточки. */
enum class WorkoutLevel(val id: String, val label: String) {
    ANY("any", "Любой"),
    BEGINNER("beginner", "Начальный"),
    MEDIUM("medium", "Средний"),
    ADVANCED("advanced", "Продвинутый"),
    ;

    companion object {
        fun fromId(id: String): WorkoutLevel? = values().firstOrNull { it.id == id }
    }
}

/** Второй ряд каталога: быстрые фильтры поверх категории. */
enum class CatalogFilter(val label: String) {
    SHORT("до 15 мин"),
    NO_EQUIPMENT("Без инвентаря"),
    BEGINNER("Новичкам"),
    QUIET("Тихие (без прыжков)"),
    ;

    companion object {
        fun fromName(name: String?): CatalogFilter? = values().firstOrNull { it.name == name }
    }
}

/** Сортировка сетки «Все тренировки». */
enum class CatalogSort(val label: String) {
    POPULAR("Популярные"),
    SHORTEST("Сначала короткие"),
    ALPHABET("По алфавиту"),
    ;

    companion object {
        fun fromName(name: String?): CatalogSort =
            values().firstOrNull { it.name == name } ?: POPULAR
    }
}

/**
 * Блок упражнения внутри дня — только то, что нужно для оценки длительности.
 * [timed] разделяет подходы по времени и подходы по повторениям: у последних
 * targetSeconds в программе не используется.
 */
data class ExerciseBlock(
    val sets: Int,
    val repsMax: Int,
    val seconds: Int,
    val restSeconds: Int,
    val timed: Boolean,
)

/** Карточка каталога: программа или одиночная тренировка — считается одинаково. */
data class CatalogWorkout(
    val id: Long,
    val name: String,
    val note: String,
    val dayCount: Int,
    val category: WorkoutCategory,
    val level: WorkoutLevel,
    val minutes: Int,
    val kcal: Int,
    val equipmentFree: Boolean,
    val quiet: Boolean,
    val searchText: String,
) {
    /** Много дней — программа (карусель), один день — тренировка (сетка). */
    val isProgram: Boolean get() = dayCount >= 2

    val durationLabel: String get() = "$minutes мин"

    val metaLabel: String get() = "${level.label} · $kcal ккал"
}

object CatalogRules {

    /** Порог фильтра «до 15 мин». */
    const val SHORT_MINUTES = 15

    private val NAME_MINUTES = Regex("""(\d{1,3})\s*мин""", RegexOption.IGNORE_CASE)
    private val YOGA_WORDS = listOf("йог", "асана", "пранаям")
    private val STRETCH_WORDS = listOf("растяж", "мобильн", "гибкост", "размин", "перед сном")
    private val JUMP_WORDS = listOf(
        "прыж", "выпрыг", "берпи", "скакал", "спринт", "джек",
        "скалолаз", "альпинист", "табата", "качалка",
    )

    /**
     * Длительность одной тренировки в минутах. Если в названии указано время
     * («Пресс за 10 минут») — берём его, это заявленный формат. Иначе считаем
     * объём: подходы × (работа + отдых) плюс 90 секунд на разминку и переходы.
     */
    fun estimateMinutes(name: String, days: List<List<ExerciseBlock>>): Int {
        NAME_MINUTES.find(name)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { declared ->
            if (declared in 3..180) return declared
        }
        if (days.isEmpty()) return 0
        val perDay = days.map { blocks ->
            blocks.sumOf { block ->
                val work = if (block.timed) block.seconds.coerceAtLeast(10)
                else block.repsMax.coerceAtLeast(1) * 3
                block.sets.coerceAtLeast(1) * (work + block.restSeconds.coerceAtLeast(0))
            }
        }
        val average = perDay.average() + 90.0
        return (average / 60.0).roundToInt().coerceIn(3, 180)
    }

    /**
     * Калории — грубая оценка по минутам с поправкой на характер нагрузки.
     * Кардио дороже, йога и растяжка заметно дешевле силовой.
     */
    fun estimateKcal(minutes: Int, category: WorkoutCategory = WorkoutCategory.STRENGTH): Int {
        val perMinute = when (category) {
            WorkoutCategory.STRENGTH -> 8.0
            WorkoutCategory.CARDIO -> 10.0
            WorkoutCategory.YOGA -> 4.5
            WorkoutCategory.STRETCH -> 3.5
        }
        return ((minutes * perMinute) / 10.0).roundToInt() * 10
    }

    /** Без прыжков и берпи — «тихая» тренировка для квартиры. */
    fun isQuiet(exerciseNames: List<String>): Boolean =
        exerciseNames.none { name ->
            val lower = name.lowercase()
            JUMP_WORDS.any { lower.contains(it) }
        }

    /** Инвентарь нужен, если в программе есть упражнения с весом. */
    fun isEquipmentFree(kinds: List<ExerciseKind>): Boolean =
        kinds.none { it == ExerciseKind.WEIGHT_REPS }

    /** Категория по названию и составу, если её не задали руками. */
    fun inferCategory(name: String, groupCounts: Map<String, Int>): WorkoutCategory {
        val lower = name.lowercase()
        if (YOGA_WORDS.any { lower.contains(it) }) return WorkoutCategory.YOGA
        if (STRETCH_WORDS.any { lower.contains(it) }) return WorkoutCategory.STRETCH
        val cardio = groupCounts[MuscleGroups.CARDIO] ?: 0
        val total = groupCounts.values.sum()
        return if (total > 0 && cardio * 2 > total) WorkoutCategory.CARDIO
        else WorkoutCategory.STRENGTH
    }

    /** Уровень по объёму: сколько подходов набирается за круг. */
    fun inferLevel(dayCount: Int, totalSets: Int): WorkoutLevel = when {
        totalSets >= 60 || dayCount >= 4 -> WorkoutLevel.ADVANCED
        totalSets >= 30 -> WorkoutLevel.MEDIUM
        totalSets > 0 -> WorkoutLevel.BEGINNER
        else -> WorkoutLevel.ANY
    }

    /**
     * Отбор и порядок карточек. Пустой [query] и [category] = null означают
     * «без ограничения»; [filters] складываются по «И».
     */
    fun filter(
        all: List<CatalogWorkout>,
        query: String = "",
        category: WorkoutCategory? = null,
        filters: Set<CatalogFilter> = emptySet(),
        favoritesOnly: Boolean = false,
        favoriteIds: Set<Long> = emptySet(),
        lastProgramId: Long? = null,
        sort: CatalogSort = CatalogSort.POPULAR,
    ): List<CatalogWorkout> {
        val needle = query.trim().lowercase()
        val matched = all.filter { workout ->
            (needle.isEmpty() || workout.searchText.contains(needle)) &&
                (category == null || workout.category == category) &&
                (!favoritesOnly || workout.id in favoriteIds) &&
                filters.all { filter ->
                    when (filter) {
                        CatalogFilter.SHORT -> workout.minutes <= SHORT_MINUTES
                        CatalogFilter.NO_EQUIPMENT -> workout.equipmentFree
                        CatalogFilter.BEGINNER ->
                            workout.level == WorkoutLevel.BEGINNER || workout.level == WorkoutLevel.ANY
                        CatalogFilter.QUIET -> workout.quiet
                    }
                }
        }
        return when (sort) {
            CatalogSort.POPULAR -> matched.sortedWith(
                compareByDescending<CatalogWorkout> { it.id == lastProgramId }
                    .thenByDescending { it.id in favoriteIds }
                    .thenByDescending { it.dayCount }
                    .thenBy { it.name.lowercase() }
            )
            CatalogSort.SHORTEST -> matched.sortedWith(
                compareBy<CatalogWorkout> { it.minutes }.thenBy { it.name.lowercase() }
            )
            CatalogSort.ALPHABET -> matched.sortedBy { it.name.lowercase() }
        }
    }
}

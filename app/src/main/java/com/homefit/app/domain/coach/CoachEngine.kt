package com.homefit.app.domain.coach

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.content.ExerciseDescriptions
import com.homefit.app.domain.progression.LoggedSet
import com.homefit.app.util.Formatters

/** Категория совета тренера. */
enum class CoachCategory { TECHNIQUE, REST, NEXT }

/** Один совет тренера: короткий заголовок и объяснение «почему так». */
data class CoachTip(
    val category: CoachCategory,
    val title: String,
    val detail: String,
)

/**
 * Снимок упражнения на экране тренировки: план (цели), группа мышц
 * и подходы, уже записанные в текущей тренировке.
 */
data class CoachExerciseInput(
    val name: String,
    val muscleGroup: String,
    val kind: ExerciseKind,
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val targetSeconds: Int,
    val restSeconds: Int,
    val setsDone: List<LoggedSet> = emptyList(),
)

/**
 * Встроенный фитнес-тренер: rule-based советы без сети и моделей —
 * по мотивам ProgressionEngine (double progression) и стандартных
 * рекомендаций по отдыху (сила — длиннее, объём — короче).
 * Каждый совет объясним: почему такой отдых и что делать дальше.
 */
object CoachEngine {

    /** Надбавка к отдыху, если последний подход не дотянул до цели. */
    const val REST_BONUS_SECONDS = 30

    /** Техника: ключевой совет из библиотеки описаний, иначе — cue по группе мышц. */
    fun techniqueTip(input: CoachExerciseInput): CoachTip = CoachTip(
        category = CoachCategory.TECHNIQUE,
        title = "Техника",
        detail = techniqueAdvice(input.name, input.muscleGroup),
    )

    /**
     * Отдых: ориентир из плана с объяснением под диапазон повторений.
     * Если последний подход был тяжёлым — рекомендация длиннее.
     */
    fun restTip(input: CoachExerciseInput): CoachTip? {
        if (input.restSeconds <= 0) return null
        val done = input.setsDone
        val base = input.restSeconds
        return when {
            done.isEmpty() -> CoachTip(
                category = CoachCategory.REST,
                title = "Отдых $base с",
                detail = restExplain(input) + " Начни с $base с между подходами.",
            )
            done.size >= input.targetSets -> null
            else -> {
                val recommended = recommendedRestSeconds(input)
                if (recommended > base) CoachTip(
                    category = CoachCategory.REST,
                    title = "Отдыхай дольше — $recommended с",
                    detail = "Последний подход был тяжёлым, до цели не хватило. " +
                        "Дай организму восстановиться, чтобы следующий подход был чистым.",
                ) else CoachTip(
                    category = CoachCategory.REST,
                    title = "Отдых $base с",
                    detail = restExplain(input),
                )
            }
        }
    }

    /** Что делать дальше по объёму плана (прогрессия показывается отдельно). */
    fun nextTip(input: CoachExerciseInput): CoachTip? {
        val remaining = input.targetSets - input.setsDone.size
        return if (remaining > 0) CoachTip(
            category = CoachCategory.NEXT,
            title = "Осталось подходов: $remaining",
            detail = when (input.kind) {
                ExerciseKind.TIME -> "Держи ${input.targetSeconds} с под нагрузкой и ровное дыхание до конца подхода."
                ExerciseKind.REPS -> "Ориентир на подход — ${input.targetRepsMin}–${input.targetRepsMax} повторений."
                ExerciseKind.WEIGHT_REPS -> "Ориентир — ${input.targetRepsMin}–${input.targetRepsMax} повторений; последняя пара повторений должна даваться тяжело."
            },
        ) else CoachTip(
            category = CoachCategory.NEXT,
            title = "План по упражнению выполнен",
            detail = "Переходи к следующему упражнению — эти мышцы уже получили свою нагрузку.",
        )
    }

    /**
     * Отдых после записанного подхода: план плюс надбавка, если подход
     * не дотянул до цели. Используется и для авто-таймера отдыха.
     */
    fun recommendedRestSeconds(input: CoachExerciseInput): Int {
        if (input.restSeconds <= 0) return input.restSeconds
        val last = input.setsDone.lastOrNull() ?: return input.restSeconds
        val fellShort = when (input.kind) {
            ExerciseKind.TIME -> (last.seconds ?: 0) < input.targetSeconds
            ExerciseKind.REPS -> (last.reps ?: 0) < input.targetRepsMin
            ExerciseKind.WEIGHT_REPS -> (last.reps ?: 0) < input.targetRepsMin
        }
        return if (fellShort) input.restSeconds + REST_BONUS_SECONDS else input.restSeconds
    }

    /**
     * Совет уровня тренировки — «что делать прямо сейчас»:
     * сначала недовыполненное текущее упражнение (по последнему записанному
     * подходу), затем первое недовыполненное по порядку плана.
     */
    fun workoutTip(
        inputs: List<CoachExerciseInput>,
        currentIndex: Int?,
    ): CoachTip? {
        if (inputs.isEmpty()) return null
        val start = currentIndex?.takeIf { it in inputs.indices } ?: 0
        val next = inputs[start].takeIf { it.setsDone.size < it.targetSets }
            ?: inputs.firstOrNull { it.setsDone.size < it.targetSets }
            ?: return CoachTip(
                category = CoachCategory.NEXT,
                title = "План на сегодня выполнен",
                detail = "Все подходы записаны — можно завершать тренировку. 💪",
            )
        val remaining = next.targetSets - next.setsDone.size
        val goal = when (next.kind) {
            ExerciseKind.TIME -> "${next.targetSeconds} с под нагрузкой"
            else -> "${next.targetRepsMin}–${next.targetRepsMax} повторений в подходе"
        }
        val lead = when {
            next.setsDone.isEmpty() && currentIndex == null -> "Начни с «${next.name}»"
            next === inputs[start] -> "Сейчас: «${next.name}»"
            else -> "Переходи к «${next.name}»"
        }
        return CoachTip(
            category = CoachCategory.NEXT,
            title = lead,
            detail = "Осталось $remaining ${pluralSets(remaining)} — $goal, отдых ${next.restSeconds} с между подходами.",
        )
    }

    // ─── Итог тренировки ────────────────────────────────────────────────

    /**
     * Заметка к итогам: сравнение объёма с прошлой тренировкой того же дня.
     * Проценты считаются только когда есть с чем сравнивать — иначе это
     * «база записана», а не выдуманный прогресс.
     */
    fun summaryTip(
        volume: Double,
        reps: Int,
        setsCount: Int,
        previousVolume: Double?,
    ): CoachTip? {
        if (setsCount == 0) return CoachTip(
            category = CoachCategory.NEXT,
            title = "Без записанных подходов",
            detail = "Тренировка сохранилась, но объёма в ней нет. Отмечай каждый подход — " +
                "по этим цифрам работает прогрессия.",
        )
        if (volume <= 0.0) return CoachTip(
            category = CoachCategory.NEXT,
            title = "Работа без веса",
            detail = "Записано $reps ${pluralReps(reps)} — прогресс виден по ним. " +
                "Добавь вес, и объём появится в килограммах.",
        )
        if (previousVolume == null) return CoachTip(
            category = CoachCategory.NEXT,
            title = "База записана",
            detail = "Объём ${Formatters.volume(volume)} — с этого сравниваем. " +
                "Следующая такая тренировка покажет динамику.",
        )
        if (previousVolume <= 0.0) return CoachTip(
            category = CoachCategory.NEXT,
            title = "Первый объём в цифрах",
            detail = "Раньше эта тренировка была без веса, теперь объём ${Formatters.volume(volume)}. " +
                "Держи темп и не прыгай с весом резко.",
        )

        val percent = ((volume - previousVolume) / previousVolume * 100).toInt()
        return when {
            percent >= 3 -> CoachTip(
                category = CoachCategory.NEXT,
                title = "Объём +$percent% к прошлой",
                detail = "Больше работы за ту же тренировку. Если техника просела — " +
                    "верни вес: объём без техники не считается прогрессом.",
            )
            percent <= -3 -> CoachTip(
                category = CoachCategory.REST,
                title = "Объём −${-percent}% к прошлой",
                detail = "Просадка нормальна после тяжёлой недели или недосыпа. " +
                    "Следующая тренировка покажет, разовый это спад или пора разгрузиться.",
            )
            else -> CoachTip(
                category = CoachCategory.NEXT,
                title = "Объём держится",
                detail = "Почти тот же объём — стабильность тоже результат. Добавь пару " +
                    "повторений в последнем подходе, чтобы двинуться дальше.",
            )
        }
    }

    // ─── Внутренние правила ─────────────────────────────────────────────

    private fun restExplain(input: CoachExerciseInput): String = when {
        input.kind == ExerciseKind.TIME ->
            "Упражнение на время под нагрузкой — восстанавливай дыхание полностью."
        input.targetRepsMax <= 6 ->
            "Низкоповторная силовая работа: пауза 90–120 с помогает держать вес на следующих подходах."
        input.targetRepsMax <= 12 ->
            "Рабочий диапазон на силу и объём: 60–90 с — баланс восстановления и нагрузки."
        else ->
            "Многоповторная работа на выносливость: 45–60 с достаточно."
    }

    private fun techniqueAdvice(name: String, muscleGroup: String): String {
        val description = ExerciseDescriptions.forName(name) ?: return muscleCue(muscleGroup)
        val marker = "Совет:"
        val idx = description.lastIndexOf(marker)
        val advice = if (idx >= 0) description.substring(idx + marker.length).trim() else ""
        return advice.ifBlank { muscleCue(muscleGroup) }
    }

    private fun muscleCue(muscleGroup: String): String = when (muscleGroup) {
        "chest" -> "Лопатки вниз и назад, локти под углом ~45° к телу, поясница прижата."
        "back" -> "Начинай тягу лопатками, веди локоть вдоль тела, корпус не раскачивай."
        "legs" -> "Колени идут по линии стоп, вес на пятках, спина прямая."
        "shoulders" -> "Плечи не поднимай к ушам, движение строго вверх, корпус жёсткий."
        "arms" -> "Зафиксируй локти на месте — двигается только предплечье, без раскачки."
        "core" -> "Поясница прижата, выдох на усилии, без рывков за счёт инерции."
        "cardio" -> "Ровный темп и дыхание: если можешь говорить — темп правильный."
        else -> "Следи за дыханием: выдох на усилии, и не жертвуй техникой ради повторений."
    }

    private fun pluralSets(n: Int): String = when {
        n % 10 == 1 && n % 100 != 11 -> "подход"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "подхода"
        else -> "подходов"
    }

    private fun pluralReps(n: Int): String = when {
        n % 10 == 1 && n % 100 != 11 -> "повторение"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "повторения"
        else -> "повторений"
    }
}

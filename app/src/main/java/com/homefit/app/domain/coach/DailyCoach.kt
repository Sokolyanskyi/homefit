package com.homefit.app.domain.coach

import com.homefit.app.domain.model.MuscleGroups
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Снимок для советов на главном экране: история, неделя и то, что запланировано.
 * Ничего не знает про Android — можно проверять обычным unit-тестом.
 */
data class DailyCoachInput(
    val today: LocalDate,
    /** Дата последней завершённой тренировки; null — история пуста. */
    val lastWorkoutDate: LocalDate?,
    val workoutsThisWeek: Int,
    val weeklyGoal: Int,
    /** Название тренировки дня и её доминирующая группа мышц. */
    val plannedTitle: String? = null,
    val plannedGroup: String? = null,
    /** Подходы по группам мышц за последние 7 дней. */
    val setsByGroup: Map<String, Int> = emptyMap(),
    /** Группы, которые получали нагрузку за последние три дня. */
    val groupsLastThreeDays: Set<String> = emptySet(),
    /** Тренировка уже идёт — советы про «пора начинать» не нужны. */
    val activeWorkout: Boolean = false,
)

/**
 * Тренер главного экрана: 2–3 совета на сегодня, собранные из истории.
 *
 * Правила детерминированы — никакой случайности и дат-сидов: при одинаковых
 * данных советы те же. Порядок фиксирован по важности: восстановление →
 * недельная цель → баланс групп мышц.
 */
object DailyCoach {

    /** Сколько советов показываем: больше — уже стена текста, а не подсказка. */
    const val MAX_TIPS = 3

    /** Порядок, в котором ищем «забытую» группу: крупные раньше мелких. */
    private val GROUP_PRIORITY = listOf(
        MuscleGroups.LEGS,
        MuscleGroups.BACK,
        MuscleGroups.CHEST,
        MuscleGroups.SHOULDERS,
        MuscleGroups.CORE,
        MuscleGroups.ARMS,
    )

    /** Группы, которые имеет смысл советовать отдельно (кардио живёт своим ритмом). */
    private val TRAINABLE = GROUP_PRIORITY.toSet()

    fun tips(input: DailyCoachInput): List<CoachTip> {
        val out = mutableListOf<CoachTip>()

        val since = input.lastWorkoutDate
            ?.let { ChronoUnit.DAYS.between(it, input.today).toInt().coerceAtLeast(0) }

        if (since == null) {
            if (input.activeWorkout) return out
            out += CoachTip(
                category = CoachCategory.NEXT,
                title = "Первый шаг",
                detail = if (input.plannedTitle != null) {
                    "«${input.plannedTitle}» уже собрана под тебя. Первые недели важнее регулярность, " +
                        "чем вес: две-три тренировки в неделю закрепляют привычку."
                } else {
                    "Выбери готовую программу на 15–20 минут и сделай первую тренировку сегодня — " +
                        "тело отвечает на нагрузку, а не на планы."
                },
            )
            return out
        }

        // 1. Восстановление и фокус ближайшей тренировки. Пока сессия идёт,
        // этот блок бессмысленен — советы про старт не нужны.
        val plannedOverlapsRecent = input.plannedGroup != null &&
            input.plannedGroup in input.groupsLastThreeDays

        if (!input.activeWorkout) {
            when {
                since == 0 -> out += CoachTip(
                    category = CoachCategory.REST,
                    title = "Сегодня уже тренировался",
                    detail = "Мышцам нужно 24–48 часов на восстановление — рост идёт в покое. " +
                        "Следующая нагрузка: другая группа или лёгкая активность.",
                )

                since == 1 && plannedOverlapsRecent && input.plannedTitle != null -> out += CoachTip(
                    category = CoachCategory.REST,
                    title = "Смени фокус",
                    detail = "«${input.plannedTitle}» грузит ту же группу, что работала вчера. " +
                        "Дай ей 48 часов или выбери день на другую часть тела.",
                )

                since == 1 -> out += CoachTip(
                    category = CoachCategory.REST,
                    title = "Сутки после тренировки",
                    detail = "Восстановление в разгаре: сон и белок сейчас работают на тебя больше, " +
                        "чем ещё одна тяжёлая сессия. Лёгкая активность — по самочувствию.",
                )

                since in 2..6 -> out += CoachTip(
                    category = CoachCategory.NEXT,
                    title = "Пора на тренировку",
                    detail = buildString {
                        append("Без нагрузки ${since} ${days(since)} — мышцы восстановились. ")
                        append(
                            input.plannedTitle?.let { "«$it» ждёт." }
                                ?: "Выбери программу и начни с базового упражнения.",
                        )
                    },
                )

                else -> out += CoachTip(
                    category = CoachCategory.NEXT,
                    title = "Возвращайся мягко",
                    detail = "Пауза $since ${days(since)}. Первую тренировку сделай на 70–80% привычного " +
                        "веса — мышцы и связки догоняют форму не сразу.",
                )
            }
        }

        // 2. Недельная цель.
        val remaining = input.weeklyGoal - input.workoutsThisWeek
        when {
            remaining in 1..2 -> out += CoachTip(
                category = CoachCategory.NEXT,
                title = "До цели недели — $remaining ${workouts(remaining)}",
                detail = "Выполнено ${input.workoutsThisWeek} из ${input.weeklyGoal}. " +
                    "Поставь оставшиеся дни заранее и не делай две тяжёлые тренировки подряд.",
            )

            remaining <= 0 && input.weeklyGoal > 0 -> out += CoachTip(
                category = CoachCategory.REST,
                title = "Цель недели закрыта",
                detail = "Выполнено ${input.workoutsThisWeek} из ${input.weeklyGoal}. Дальше — " +
                    "восстановление: сон 7–9 часов и достаточно белка, иначе объём не превратится в результат.",
            )
        }

        // 3. Баланс групп мышц — только когда в неделе уже есть подходы.
        muscleTip(input)?.let { out += it }

        return out.take(MAX_TIPS)
    }

    private fun muscleTip(input: DailyCoachInput): CoachTip? {
        val total = input.setsByGroup.values.sum()
        if (total <= 0) return null

        val forgotten = GROUP_PRIORITY
            .filter { it in TRAINABLE }
            .firstOrNull { (input.setsByGroup[it] ?: 0) == 0 }
        if (forgotten != null) {
            return CoachTip(
                category = CoachCategory.TECHNIQUE,
                title = "${MuscleGroups.label(forgotten)} без нагрузки",
                detail = "За последние 7 дней — ни одного подхода. ${groupAdvice(forgotten)}",
            )
        }

        // Перекос: больше 60% подходов недели — на одну группу.
        val top = input.setsByGroup.entries
            .filter { it.key in TRAINABLE }
            .maxByOrNull { it.value }
            ?: return null
        if (total < 12 || top.value * 100 / total < 60) return null
        val weakest = input.setsByGroup.entries
            .filter { it.key in TRAINABLE }
            .minByOrNull { it.value }
            ?.key
            ?: return null
        if (weakest == top.key) return null

        return CoachTip(
            category = CoachCategory.TECHNIQUE,
            title = "Перекос нагрузки",
            detail = "${top.value} из $total подходов недели — на «${MuscleGroups.label(top.key)}». " +
                "Добавь базовое упражнение на ${MuscleGroups.label(weakest).lowercase()}: " +
                "баланс держит осанку и суставы.",
        )
    }

    private fun groupAdvice(group: String): String = when (group) {
        MuscleGroups.LEGS -> "Приседания или выпады — крупная группа даёт самый быстрый рост силы."
        MuscleGroups.BACK -> "Тяга или подтягивания: 3 подхода по 8–12 повторений."
        MuscleGroups.CHEST -> "Жим или отжимания: 3 подхода по 8–12 повторений."
        MuscleGroups.SHOULDERS -> "Жим над головой или махи: 3 подхода по 10–15 повторений."
        MuscleGroups.CORE -> "Планка и подъёмы ног: 3 подхода до уверенного жжения."
        MuscleGroups.ARMS -> "Сгибания и разгибания: 2–3 подхода по 10–12 повторений."
        else -> "Добавь одно базовое упражнение на эту группу в ближайшую тренировку."
    }

    private fun days(n: Int): String = when {
        n % 10 == 1 && n % 100 != 11 -> "день"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "дня"
        else -> "дней"
    }

    private fun workouts(n: Int): String = when {
        n % 10 == 1 && n % 100 != 11 -> "тренировка"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "тренировки"
        else -> "тренировок"
    }
}

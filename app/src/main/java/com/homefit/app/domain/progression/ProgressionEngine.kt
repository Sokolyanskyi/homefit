package com.homefit.app.domain.progression

import com.homefit.app.data.db.entities.ExerciseKind

/** Выполненный подход в доменных терминах — без Android-зависимостей. */
data class LoggedSet(
    val reps: Int? = null,
    val seconds: Int? = null,
    val weightKg: Float? = null,
)

/** Целевые параметры упражнения из программы. */
data class ProgressionInput(
    val kind: ExerciseKind,
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val targetSeconds: Int,
)

/** Подсказка «что делать на следующей тренировке». */
data class ProgressionSuggestion(
    val headline: String,
    val detail: String,
    val suggestedReps: Int? = null,
    val suggestedSeconds: Int? = null,
    val suggestedWeightKg: Float? = null,
)

/**
 * Rule-based double progression: если все подходы последней тренировки достигли
 * верха диапазона — повышаем цель (вес или повторения/время); если не дотянули
 * до минимума — снижаем; иначе держим темп. Правила объяснимы текстом.
 */
object ProgressionEngine {

    const val WEIGHT_STEP_KG = 2.5f
    const val SECONDS_STEP = 10

    fun suggest(input: ProgressionInput, lastSession: List<LoggedSet>?): ProgressionSuggestion? {
        val sets = lastSession?.takeIf { it.isNotEmpty() } ?: return null
        return when (input.kind) {
            ExerciseKind.TIME -> suggestForTime(input, sets)
            ExerciseKind.REPS -> suggestForReps(input, sets)
            ExerciseKind.WEIGHT_REPS -> suggestForWeightReps(input, sets)
        }
    }

    private fun formatWeight(w: Float): String =
        if (w % 1f == 0f) w.toInt().toString() else w.toString()

    private fun formatReps(sets: List<LoggedSet>): String {
        val reps = sets.mapNotNull { it.reps }
        val weight = sets.mapNotNull { it.weightKg }.filter { it > 0f }.maxOrNull()
        val weightPart = weight?.let { " с ${formatWeight(it)} кг" } ?: ""
        return "${sets.size}×${reps.minOrNull()}–${reps.maxOrNull()}$weightPart"
    }

    private fun suggestForReps(input: ProgressionInput, sets: List<LoggedSet>): ProgressionSuggestion? {
        val reps = sets.mapNotNull { it.reps }
        if (reps.size != sets.size) return null
        val min = reps.min()
        val max = reps.max()
        val lastText = formatReps(sets)
        return when {
            min >= input.targetRepsMax -> ProgressionSuggestion(
                headline = "Добавь повторения",
                detail = "В прошлый раз: $lastText — все подходы на максимуме (${input.targetRepsMax}). " +
                    "Попробуй поднять цель до ${input.targetRepsMax + 2}.",
                suggestedReps = input.targetRepsMax + 2,
            )
            min < input.targetRepsMin -> ProgressionSuggestion(
                headline = "Снизь планку",
                detail = "В прошлый раз: $lastText — не хватило до минимума (${input.targetRepsMin}). " +
                    "Попробуй ${maxOf(1, input.targetRepsMin - 1)} повторений и добей все подходы.",
                suggestedReps = maxOf(1, input.targetRepsMin - 1),
            )
            else -> ProgressionSuggestion(
                headline = "Держи темп",
                detail = "В прошлый раз: $lastText. " +
                    "Ориентир — ${input.targetRepsMin}–${input.targetRepsMax} повторений в каждом подходе.",
            )
        }
    }

    private fun suggestForWeightReps(input: ProgressionInput, sets: List<LoggedSet>): ProgressionSuggestion? {
        val reps = sets.mapNotNull { it.reps }
        if (reps.size != sets.size) return null
        val min = reps.min()
        val max = reps.max()
        val weight = sets.mapNotNull { it.weightKg }.filter { it > 0f }.maxOrNull()
        val lastText = formatReps(sets)

        return when {
            min >= input.targetRepsMax && weight != null -> ProgressionSuggestion(
                headline = "Повышай вес",
                detail = "В прошлый раз: $lastText — все подходы на максимуме с ${formatWeight(weight)} кг. " +
                    "Переходи на ${formatWeight(weight + WEIGHT_STEP_KG)} кг по ${input.targetRepsMin} повторений.",
                suggestedReps = input.targetRepsMin,
                suggestedWeightKg = weight + WEIGHT_STEP_KG,
            )
            min >= input.targetRepsMax -> ProgressionSuggestion(
                headline = "Добавь вес",
                detail = "В прошлый раз: $lastText без веса. Возьми гантели (~${formatWeight(WEIGHT_STEP_KG)} кг) " +
                    "и сделай ${input.targetRepsMin} повторений в подходе.",
                suggestedReps = input.targetRepsMin,
                suggestedWeightKg = WEIGHT_STEP_KG,
            )
            min < input.targetRepsMin -> ProgressionSuggestion(
                headline = "Снизь планку",
                detail = "В прошлый раз: $lastText — не хватило до минимума (${input.targetRepsMin}). " +
                    "Попробуй ${maxOf(1, input.targetRepsMin - 1)} повторений и добей все подходы.",
                suggestedReps = maxOf(1, input.targetRepsMin - 1),
            )
            else -> ProgressionSuggestion(
                headline = "Держи темп",
                detail = "В прошлый раз: $lastText. " +
                    "Ориентир — ${input.targetRepsMin}–${input.targetRepsMax} повторений в каждом подходе.",
            )
        }
    }

    private fun suggestForTime(input: ProgressionInput, sets: List<LoggedSet>): ProgressionSuggestion? {
        val seconds = sets.mapNotNull { it.seconds }
        if (seconds.size != sets.size) return null
        val min = seconds.min()
        val max = seconds.max()
        val lastText = "${sets.size}×${max}с"
        return when {
            min >= input.targetSeconds -> ProgressionSuggestion(
                headline = "Добавь время",
                detail = "В прошлый раз: $lastText — всё выше цели (${input.targetSeconds} с). " +
                    "Попробуй ${input.targetSeconds + SECONDS_STEP} с на подход.",
                suggestedSeconds = input.targetSeconds + SECONDS_STEP,
            )
            min < input.targetSeconds / 2 -> ProgressionSuggestion(
                headline = "Снизь планку",
                detail = "В прошлый раз: $lastText — до цели (${input.targetSeconds} с) было далеко. " +
                    "Попробуй ${maxOf(5, input.targetSeconds / 2)} с и держи форму.",
                suggestedSeconds = maxOf(5, input.targetSeconds / 2),
            )
            else -> ProgressionSuggestion(
                headline = "Держи темп",
                detail = "В прошлый раз: $lastText. Ориентир — ${input.targetSeconds} с на подход.",
            )
        }
    }
}

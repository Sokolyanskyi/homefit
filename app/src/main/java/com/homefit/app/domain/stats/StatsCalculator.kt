package com.homefit.app.domain.stats

import com.homefit.app.data.db.entities.ExerciseKind
import com.homefit.app.domain.progression.LoggedSet

/** Расчёты объёма и рекордов — чистый Kotlin. */
object StatsCalculator {

    /**
     * Объём подхода в килограммах: вес × повторы.
     *
     * Без веса объём нулевой — раньше повторы без веса прибавлялись к объёму
     * как килограммы, и сто отжиманий давали «+100 кг» в недельной сводке.
     * Повторы без веса считаются отдельно, см. [totalReps].
     */
    fun setVolume(set: LoggedSet): Double {
        val reps = set.reps ?: 0
        val weight = set.weightKg ?: 0f
        return if (weight > 0f && reps > 0) reps * weight.toDouble() else 0.0
    }

    /** Суммарный объём подходов (для TIME-упражнений объём — это секунды, см. totalSeconds). */
    fun totalVolume(sets: List<LoggedSet>): Double = sets.sumOf { setVolume(it) }

    fun totalSeconds(sets: List<LoggedSet>): Int = sets.sumOf { it.seconds ?: 0 }

    /** Все повторения набора подходов — в том числе без веса. */
    fun totalReps(sets: List<LoggedSet>): Int = sets.sumOf { it.reps ?: 0 }

    /** Оценка 1ПМ по формуле Эпли: w × (1 + reps/30). */
    fun estimated1RM(weightKg: Float, reps: Int): Float =
        if (weightKg <= 0f || reps <= 0) 0f else weightKg * (1f + reps / 30f)

    /**
     * Лучший результат по упражнению.
     * WEIGHT_REPS — максимум расчётного 1ПМ; REPS — максимум повторений; TIME — максимум секунд.
     */
    fun bestResult(kind: ExerciseKind, sets: List<LoggedSet>): Float? = when (kind) {
        ExerciseKind.TIME -> sets.mapNotNull { it.seconds?.toFloat() }.maxOrNull()
        ExerciseKind.REPS -> sets.mapNotNull { it.reps?.toFloat() }.maxOrNull()
        ExerciseKind.WEIGHT_REPS ->
            sets.mapNotNull { s ->
                val w = s.weightKg ?: 0f
                val r = s.reps ?: 0
                if (w > 0f && r > 0f) estimated1RM(w, r) else null
            }.maxOrNull()
    }

    /** Подпись рекорда в зависимости от типа упражнения. */
    fun prLabel(kind: ExerciseKind, value: Float): String = when (kind) {
        ExerciseKind.TIME -> "• ${value.toInt()} с"
        ExerciseKind.REPS -> "• ${value.toInt()} повт."
        ExerciseKind.WEIGHT_REPS -> {
            // 1ПМ считается с плавающей точкой — показываем с одним знаком.
            val rounded = (value * 10).toInt() / 10f
            val text = if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
            "• 1ПМ ≈ $text кг"
        }
    }
}

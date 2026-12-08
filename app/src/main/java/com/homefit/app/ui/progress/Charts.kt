package com.homefit.app.ui.progress

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.homefit.app.ui.motion.FitMotion
import com.homefit.app.ui.motion.LocalMotionEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.VectorConverter

/**
 * Линейный график с пружинными точками — порт springPath из кита:
 * каждая точка — пружина (200/17), новые данные каскадом слева направо
 * (30 мс × точка, волна ≤64). Анимация читается в draw-фазе —
 * рекомпозиций на кадр нет.
 */
@Composable
fun LineChart(values: List<Float>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.surfaceVariant
    val motionOn = LocalMotionEnabled.current

    // Нормализованные координаты (x 0..1, y 0..1 снизу вверх) — не зависят
    // от размера Canvas. Пружины живут между рекомпозициями.
    val springs = remember { mutableStateListOf<Animatable<Offset, AnimationVector2D>>() }
    val curveSpec = spring<Offset>(dampingRatio = FitMotion.CURVE_DAMPING, stiffness = FitMotion.CURVE_STIFFNESS)
    val snapSpec = snap<Offset>()

    fun target(i: Int): Offset {
        val max = values.max()
        val min = minOf(values.min(), 0f)
        val range = (max - min).takeIf { it > 0f } ?: 1f
        val x = if (values.size == 1) 0.5f else i.toFloat() / (values.size - 1)
        val v = values[i]
        val y = 0.07f + ((v - min) / range).coerceIn(0f, 1f) * 0.86f
        return Offset(x, 1f - y)
    }

    LaunchedEffect(values, motionOn) {
        if (values.isEmpty()) return@LaunchedEffect
        if (springs.size != values.size) {
            // Новая выборка: точки стартуют снизу и каскадом влетают.
            springs.clear()
            repeat(values.size) { springs.add(Animatable(Offset(0f, 1f), Offset.VectorConverter)) }
        }
        val wave = minOf(values.size, FitMotion.CHART_WAVE_MAX)
        values.forEachIndexed { i, _ ->
            launch {
                if (motionOn && i < wave) delay(i.toLong() * FitMotion.CHART_STAGGER_MS)
                val t = target(i)
                springs[i].animateTo(t, if (motionOn) curveSpec else snapSpec)
            }
        }
    }

    // Canvas для TalkBack пустой: описываем последнее значение и диапазон.
    val chartDescription = if (values.isEmpty()) {
        "График без данных"
    } else {
        "График прогресса: последнее ${chartValue(values.last())}, " +
            "от ${chartValue(values.min())} до ${chartValue(values.max())}"
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(180.dp)
            .semantics { contentDescription = chartDescription }
    ) {
        if (springs.size != values.size || springs.isEmpty()) return@Canvas

        // Сетка: три горизонтальные линии
        val gridStep = size.height / 4f
        for (i in 1..3) {
            drawLine(
                color = gridColor,
                start = Offset(0f, gridStep * i),
                end = Offset(size.width, gridStep * i),
                strokeWidth = 2f,
            )
        }

        val points = springs.map { s ->
            val p = s.value
            Offset(p.x * size.width, p.y * size.height)
        }

        if (points.size > 1) {
            val line = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            // Заливка под линией
            val fill = Path().apply {
                addPath(line)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(
                fill,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                    endY = size.height,
                ),
            )
            drawPath(line, color = lineColor, style = Stroke(width = 7f, cap = StrokeCap.Round))
        }

        points.forEach {
            drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 13f, center = it)
            drawCircle(color = dotColor, radius = 7f, center = it)
        }
    }
}

/** Столбчатый график: столбцы вырастают пружиной, каскад слева направо. */
@Composable
fun BarChart(values: List<Int>, highlightLast: Boolean = false, modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val highlightColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val motionOn = LocalMotionEnabled.current

    // Нормализованные высоты столбцов.
    val springs = remember { mutableStateListOf<Animatable<Float, AnimationVector1D>>() }
    val growSpec = spring<Float>(dampingRatio = 0.55f, stiffness = 260f)
    val snapSpec = snap<Float>()

    LaunchedEffect(values, motionOn) {
        if (values.isEmpty()) return@LaunchedEffect
        val maxCount = maxOf(values.max(), 1)
        if (springs.size != values.size) {
            springs.clear()
            repeat(values.size) { springs.add(Animatable(0f)) }
        }
        val wave = minOf(values.size, FitMotion.CHART_WAVE_MAX)
        values.forEachIndexed { i, count ->
            launch {
                if (motionOn && i < wave) delay(i.toLong() * FitMotion.CHART_STAGGER_MS)
                springs[i].animateTo(count.toFloat() / maxCount, if (motionOn) growSpec else snapSpec)
            }
        }
    }

    val chartDescription = if (values.isEmpty()) {
        "График без данных"
    } else {
        "Тренировок по неделям: всего ${values.sum()}, максимум за неделю ${values.max()}"
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(140.dp)
            .semantics { contentDescription = chartDescription }
    ) {
        if (springs.size != values.size || springs.isEmpty()) return@Canvas
        val slot = size.width / springs.size
        val barWidth = (slot * 0.48f).coerceAtLeast(10f)
        val trackHeight = size.height * 0.9f
        val trackTop = size.height - trackHeight

        springs.forEachIndexed { i, s ->
            val left = i * slot + (slot - barWidth) / 2f
            // Фоновая капсула слота недели
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, trackTop),
                size = Size(barWidth, trackHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
            // Активный столбец с пружинным ростом
            val h = s.value.coerceIn(0f, 1f) * trackHeight
            if (h > 2f) {
                val top = size.height - h
                drawRoundRect(
                    color = if (highlightLast && i == springs.lastIndex) highlightColor else barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
    }
}

/** Значение для озвучки: без хвостовых нулей. */
private fun chartValue(v: Float): String =
    if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)

package com.homefit.app.ui.weight

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homefit.app.ui.motion.FitMotion
import com.homefit.app.ui.motion.LocalMotionEnabled
import com.homefit.app.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * График веса: гладкая кривая (Catmull-Rom) с пружинными точками —
 * та же механика, что в прогрессе (springPath 200/17, каскад 30 мс × точка),
 * плюс подписи шкалы слева и дат по краям. Анимация читается в draw-фазе —
 * рекомпозиций на кадр нет.
 */
@Composable
fun WeightChart(
    points: List<Pair<LocalDate, Float>>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val motionOn = LocalMotionEnabled.current
    val measurer = rememberTextMeasurer()
    // 10sp не читался на плотных экранах; 12sp влезает и остаётся подписью.
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, color = labelColor)

    // Нормализованные координаты (x 0..1, y 0..1 сверху вниз) — не зависят
    // от размера Canvas. Пружины живут между рекомпозициями.
    val springs = remember { mutableStateListOf<Animatable<Offset, AnimationVector2D>>() }
    val curveSpec = spring<Offset>(dampingRatio = FitMotion.CURVE_DAMPING, stiffness = FitMotion.CURVE_STIFFNESS)
    val snapSpec = snap<Offset>()

    // Границы шкалы: мягкий отступ сверху и снизу, чтобы кривая не тёрлась
    // об края, но диапазон оставался читабельным (не сплющенным в линию).
    val bounds = remember(points) { niceBounds(points) }

    fun target(i: Int): Offset {
        val x = if (points.size == 1) 0.5f else i.toFloat() / (points.size - 1)
        return Offset(x, weightToY(points[i].second, bounds.first, bounds.second))
    }

    LaunchedEffect(points, motionOn) {
        if (points.isEmpty()) return@LaunchedEffect
        if (springs.size != points.size) {
            // Новая выборка: точки стартуют снизу и каскадом влетают.
            springs.clear()
            repeat(points.size) { springs.add(Animatable(Offset(0f, 1f), Offset.VectorConverter)) }
        }
        val wave = minOf(points.size, FitMotion.CHART_WAVE_MAX)
        points.forEachIndexed { i, _ ->
            launch {
                if (motionOn && i < wave) delay(i.toLong() * FitMotion.CHART_STAGGER_MS)
                springs[i].animateTo(target(i), if (motionOn) curveSpec else snapSpec)
            }
        }
    }

    // Canvas для TalkBack пустой: описываем последнее значение и диапазон.
    val chartDescription = if (points.isEmpty()) {
        "График веса без данных"
    } else {
        val values = points.map { it.second }
        "График веса: последний ${Formatters.weightNum(values.last())} кг, " +
            "от ${Formatters.weightNum(values.min())} до ${Formatters.weightNum(values.max())} кг"
    }
    Canvas(modifier.semantics { contentDescription = chartDescription }) {
        if (springs.isEmpty() || springs.size != points.size) return@Canvas

        // Сетка: три внутренние горизонтальные линии
        val gridStep = size.height / 4f
        for (i in 1..3) {
            drawLine(
                color = gridColor,
                start = Offset(0f, gridStep * i),
                end = Offset(size.width, gridStep * i),
                strokeWidth = 2f,
            )
        }

        // Подписи шкалы: максимум — над верхней линией сетки, минимум — под
        // нижней. Не в самых углах: там внизу стоят даты первой/последней точки.
        drawAxisLabel(measurer, labelStyle, "${bounds.first + bounds.second}", Offset(12f, gridStep - 8f), start = true)
        drawAxisLabel(measurer, labelStyle, "${bounds.first}", Offset(12f, gridStep * 3 + 14f), start = true)

        val pts = springs.map { s -> Offset(s.value.x * size.width, s.value.y * size.height) }
        if (pts.size > 1) {
            val line = smoothPath(pts)

            val fill = Path().apply {
                addPath(line)
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }
            drawPath(
                fill,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0.02f)),
                    endY = size.height,
                ),
            )
            drawPath(line, color = lineColor, style = Stroke(width = 6f, cap = StrokeCap.Round))

            // Даты: под первой и последней точкой.
            drawAxisLabel(
                measurer, labelStyle,
                Formatters.dateShort(points.first().first),
                Offset(pts.first().x + 6.dp.toPx(), size.height - 4f),
                start = true,
            )
            drawAxisLabel(
                measurer, labelStyle,
                Formatters.dateShort(points.last().first),
                Offset(pts.last().x - 6.dp.toPx(), size.height - 4f),
                start = false,
            )
        }

        // Точки: гало + ядро; последняя — крупнее, с кольцом.
        pts.forEachIndexed { i, p ->
            val isLast = i == pts.lastIndex
            drawCircle(color = lineColor.copy(alpha = 0.22f), radius = if (isLast) 18f else 12f, center = p)
            drawCircle(color = dotColor, radius = if (isLast) 9f else 6f, center = p)
            if (isLast && pts.size > 1) {
                drawCircle(
                    color = lineColor,
                    radius = 13f,
                    center = p,
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
            }
        }
    }
}

/**
 * Y-доля точки (0..1 сверху вниз): чем больше вес, тем выше на графике.
 * Canvas растёт вниз, поэтому нормировка инвертируется - без этого падение
 * веса рисовалось бы как рост.
 */
internal fun weightToY(value: Float, bottom: Float, range: Float): Float {
    if (range <= 0f) return 0.5f
    val norm = ((value - bottom) / range).coerceIn(0f, 1f)
    return 0.08f + (1f - norm) * 0.8f
}

/** Подпись у шкалы: start — по левому краю точки, иначе по правому. */
private fun DrawScope.drawAxisLabel(
    measurer: TextMeasurer,
    style: TextStyle,
    text: String,
    at: Offset,
    start: Boolean,
) {
    val layout: TextLayoutResult = measurer.measure(text, style)
    val x = if (start) at.x else at.x - layout.size.width
    val y = at.y - layout.size.height
    drawText(layout, topLeft = Offset(x, y))
}

/**
 * Плавная кривая через точки: Catmull-Rom → кубические безье
 * (контрольные точки — на 1/6 расстояния до соседей).
 */
private fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.size - 1) {
        val p0 = points[if (i == 0) 0 else i - 1]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[if (i + 2 < points.size) i + 2 else i + 1]
        val c1 = Offset(p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f)
        val c2 = Offset(p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f)
        path.cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
    }
    return path
}

/**
 * Границы шкалы: (низ, высота диапазона). Низ/верх с мягким отступом,
 * кратны 0.5, высота — не меньше 1.5 кг, чтобы плоский период не слился
 * в горизонтальную линию.
 */
private fun niceBounds(points: List<Pair<LocalDate, Float>>): Pair<Float, Float> {
    if (points.isEmpty()) return 0f to 1f
    val values = points.map { it.second }
    val min = values.min()
    val max = values.max()
    if (min == max) return (min - 0.75f) to 1.5f
    val pad = (max - min) * 0.2f
    val bottom = kotlin.math.floor((min - pad) * 2f) / 2f
    val top = kotlin.math.ceil((max + pad) * 2f) / 2f
    return bottom to (top - bottom).coerceAtLeast(1.5f)
}

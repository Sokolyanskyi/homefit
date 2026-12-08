package com.homefit.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.homefit.app.domain.model.MuscleGroups

/**
 * Дизайн-токены HomeFit в духе M3 Expressive: контрастные формы,
 * цветовое кодирование групп мышц и один градиентный CTA.
 */
object Fit {

    /** Формы: крупные радиусы для карточек, pill для чипов и кнопок. */
    val card: Shape = RoundedCornerShape(24.dp)
    val cardSmall: Shape = RoundedCornerShape(16.dp)
    val hero: Shape = RoundedCornerShape(28.dp)
    val pill: Shape = RoundedCornerShape(50)

    /** Кнопки — заметно прямоугольнее пилюли (12dp, как у полей ввода). */
    val button: Shape = RoundedCornerShape(12.dp)

    /** Шкала отступов — вместо разрозненных inline-значений. */
    object Space {
        val xs = 4.dp
        val s = 8.dp
        val m = 12.dp
        val l = 16.dp
        val xl = 20.dp
        val xxl = 24.dp
    }

    /**
     * Нижний клиренс списков под плавающим навбаром: бар 78dp + отступ от
     * краёв + зона жестов + воздух. Контент заходит под бар (прозрачный
     * вырез под FAB), поэтому хвост списка обязан дотягиваться выше него.
     */
    val navBarClearance = 132.dp

    /** Цветовое кодирование групп мышц — фиксированное, не зависит от темы. */
    fun muscle(group: String): Color = when (group) {
        MuscleGroups.CHEST -> Color(0xFFEF5350)
        MuscleGroups.BACK -> Color(0xFF42A5F5)
        MuscleGroups.LEGS -> Color(0xFF66BB6A)
        MuscleGroups.SHOULDERS -> Color(0xFFFFB300)
        MuscleGroups.ARMS -> Color(0xFFAB47BC)
        MuscleGroups.CORE -> Color(0xFF26C6DA)
        MuscleGroups.CARDIO -> Color(0xFFFF7043)
        else -> Color(0xFF90A4AE)
    }

    /**
     * Контрастный цвет иконки/текста поверх [muscle]: белый на тёмных цветах,
     * почти чёрный на светлых (жёлтый, циан). Порог считается по WCAG.
     */
    fun onMuscle(group: String): Color {
        val base = muscle(group)
        val dark = Color(0xFF17170F)
        return if (contrastRatio(dark, base) >= contrastRatio(Color.White, base)) dark else Color.White
    }

    /** Мягкая подложка цвета группы для тёмных и светлых тем. */
    @Composable
    fun muscleContainer(group: String): Color {
        val base = muscle(group)
        return if (LocalDarkTheme.current) base.copy(alpha = 0.22f) else base.copy(alpha = 0.14f)
    }

    /**
     * Акцент для текста и иконок на поверхности: primary, если он проходит
     * WCAG AA (4.5:1), иначе onPrimaryContainer. В «Неоне» лайм primary на
     * светлом фоне не читается (~1.1:1) — там берётся тёмный onPrimaryContainer.
     */
    @Composable
    fun accentTextOn(background: Color): Color {
        val scheme = MaterialTheme.colorScheme
        return if (contrastRatio(scheme.primary, background) >= 4.5f) scheme.primary
        else scheme.onPrimaryContainer
    }

    /** [accentTextOn] для текущего фона surface. */
    @Composable
    fun accentText(): Color = accentTextOn(MaterialTheme.colorScheme.surface)

    /**
     * [preferred], если он контрастнее на [background], чем [fallback]:
     * семантический цвет (успех/ошибка) не слепнет на цветных контейнерах,
     * где тот же оттенок уходит в фон.
     */
    fun readableOn(background: Color, preferred: Color, fallback: Color): Color =
        if (contrastRatio(preferred, background) >= contrastRatio(fallback, background)) preferred
        else fallback

    /** Коэффициент контраста двух цветов по WCAG 2.1. */
    private fun contrastRatio(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /** Градиент главного призыва к действию — из цветов текущей темы. */
    @Composable
    fun heroBrush(): Brush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
        )
    )

    /** Градиентная подложка hero-карточки статистики. */
    @Composable
    fun statBrush(): Brush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.04f),
        )
    )

    /**
     * Цифры табло (таймеры, счётчики): моноширинные цифры не дают тексту
     * дёргаться при каждом тике. Вызывается внутри @Composable.
     */
    @Composable
    fun tabular(style: TextStyle): TextStyle =
        style.copy(
            fontFamily = FitFontFamily,
            fontFeatureSettings = "tnum",
        )
}

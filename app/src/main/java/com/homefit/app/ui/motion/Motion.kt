package com.homefit.app.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.provider.Settings

/**
 * Глобальный флаг анимаций — аналог html[data-motion="off"] из кита.
 * Уважает системную настройку «Длительность анимации» (0 = выключены):
 * все пружины переходят в snap, вид не ломается.
 */
val LocalMotionEnabled: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { true }

@Composable
fun rememberMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
            ) > 0f
        } catch (_: Exception) {
            true
        }
    }
}

/**
 * Пружина, уважающая флаг анимаций: при выключенных — мгновенный snap.
 * Тип T выводится по месту вызова (Float / Dp / Offset).
 */
@Composable
inline fun <reified T> motionSpring(damping: Float, stiffness: Float): AnimationSpec<T> =
    if (LocalMotionEnabled.current) spring(dampingRatio = damping, stiffness = stiffness)
    else snap()

/** Единый пружинный отклик нажатия для карточек, кнопок и чипов. */
fun Modifier.pressScale(
    source: MutableInteractionSource,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = motionSpring(FitMotion.SOFT_DAMPING, FitMotion.SOFT_STIFFNESS),
        label = "pressScale",
    )
    // Значение читается внутри graphicsLayer — без рекомпозиции на кадр.
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Источник взаимодействий для связки pressScale + clickable. */
@Composable
fun rememberPressSource(): MutableInteractionSource = remember { MutableInteractionSource() }

/**
 * Каскадный влёт при первом появлении (дети × 45ms + 70ms, как в ките).
 * Играет один раз на экран (rememberSaveable) — не переигрывается при
 * повторном входе элемента во вьюпорт. Применять только к статичным
 * секциям, НЕ к элементам LazyColumn без ключей.
 */
fun Modifier.staggerIn(index: Int): Modifier = composed {
    val enabled = LocalMotionEnabled.current
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (enabled && !played) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            kotlinx.coroutines.delay(FitMotion.staggerMs(index).toLong())
            progress.animateTo(1f, spring(dampingRatio = FitMotion.SOFT_DAMPING, stiffness = FitMotion.SOFT_STIFFNESS))
            played = true
        }
    }
    // Значение читается внутри graphicsLayer — без рекомпозиции на кадр.
    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 28.dp.toPx()
    }
}

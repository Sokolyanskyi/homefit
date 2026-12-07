package com.homefit.app.ui.motion.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import com.homefit.app.ui.motion.FitMotion
import com.homefit.app.ui.motion.motionSpring
import com.homefit.app.ui.motion.pressScale
import com.homefit.app.ui.motion.rememberPressSource

/** Вкладка нижней навигации. */
data class PillTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val PILL_SIZE = 44.dp
private val PILL_RADIUS = 14.dp
private val FAB_SIZE = 62.dp
private val LABEL_FONT = 12.sp
// Запас внутри ячейки: «Программы» шире своих соседей и без него упирается
// в кольцо FAB-кнопки.
private val LABEL_MARGIN = 8.dp
// Ниже этого подпись не сжимаем: лучше чуть подсократить, чем сделать
// нечитабельной (сработает только на очень узких экранах).
private const val MIN_LABEL_SCALE = 0.75f

/**
 * Плавающая нижняя навигация: тёмная пилюля на отступе от краёв, внутри —
 * вкладки и центральная круглая FAB-кнопка (старт тренировки). Квадратный
 * индикатор едет за иконкой выбранной вкладки на жёсткой пружине (620/40),
 * иконка отскакивает при выборе. Геометрия не пересчитывается: индикатор
 * рисуется в draw-фазе по одному Animatable-отклику.
 */
@Composable
fun SpringPillNav(
    tabs: List<PillTab>,
    selectedRoute: String?,
    onSelect: (PillTab) -> Unit,
    modifier: Modifier = Modifier,
    centerIcon: ImageVector? = null,
    centerContentDescription: String? = null,
    onCenterClick: () -> Unit = {},
) {
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    var barWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val pillPx = remember(density) { with(density) { PILL_SIZE.toPx() } }
    val fabSlot = tabs.size / 2

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            // Зона жестов — снаружи бара: тёмная поверхность целиком floats
            // над ней, и отступы внутри бара симметричны на любом устройстве.
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    ) {
        // Слоты подобраны так, чтобы ВИЗУАЛЬНЫЕ зазоры были одинаковыми: зазор
        // между соседними иконками равен зазору между иконкой и краем круга FAB
        // (иначе большой круг FAB «съедает» зазор и соседние вкладки выглядят
        // прижатыми). Из равенства зазоров:
        //   slot − iconW = (slot + fabSlotW)/2 − iconW/2 − fabW/2
        //   → fabSlotW = slot + fabW − iconW
        // и из N−1 слотов + fabSlotW = ширина бара → slot = (W − (fabW − iconW))/N,
        // где N = табы + FAB-слот. При 4 табах формула сама даёт FAB в центре бара.
        val iconWidth = 24.dp
        val fabExtra = FAB_SIZE - iconWidth
        val slotCount = tabs.size + if (centerIcon != null) 1 else 0
        val slotWidth = if (centerIcon != null) {
            (maxWidth - fabExtra) / slotCount
        } else {
            maxWidth / tabs.size
        }
        val fabSlotWidth = if (centerIcon != null) slotWidth + fabExtra else 0.dp
        val cellIndex = if (centerIcon != null && selectedIndex >= fabSlot) selectedIndex + 1 else selectedIndex
        val fabCenter = slotWidth * fabSlot + fabSlotWidth / 2
        val holeCenterXFrac = if (maxWidth.value > 0f) fabCenter.value / maxWidth.value else 0.5f

        // Подписи всех вкладок рисуются одним размером: он подбирается по самому
        // широкому лейблу («Прогресс») в его самом широком весе (Bold у выбранной
        // вкладки). Без подбора на узких экранах подпись шире своей ячейки и
        // упирается в кольцо FAB, а жёсткий maxLines=1 дал бы обрезку.
        val measurer = rememberTextMeasurer()
        val labelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        val labelFontSize: TextUnit = if (barWidth <= 0) LABEL_FONT else {
            val availPx = with(density) { (slotWidth - LABEL_MARGIN).toPx() }
            var scale = 1f
            for (tab in tabs) {
                val textWidth = measurer.measure(
                    text = AnnotatedString(tab.label),
                    style = labelStyle,
                    softWrap = false,
                    maxLines = 1,
                    constraints = Constraints(),
                ).size.width
                if (textWidth > 0) scale = min(scale, availPx / textWidth)
            }
            LABEL_FONT * scale.coerceIn(MIN_LABEL_SCALE, 1f)
        }

        Surface(
            // Квадратнее пилюли: явный радиус вместо полного скругления.
            // Форма с круглым вырезом под FAB — кольцо вокруг кнопки прозрачное
            // со всех сторон (кнопка целиком внутри бара, вырез её окружает):
            // сквозь просвет видно содержимое приложения. Тень минимальная:
            // на большой высоте тень внутри выреза затемняет просвет.
            // Вырез центрируется на слоте FAB, а не на центре бара.
            shape = NotchedBarShape(
                cornerRadius = 20.dp,
                holeRadius = 35.dp,
                holeCenterY = 39.dp,
                holeCenterXFrac = holeCenterXFrac,
            ),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shadowElevation = 4.dp,
            modifier = Modifier.onSizeChanged { barWidth = it.width },
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(78.dp),
            ) {
                val pos = remember { Animatable(0f) }
                var hasMeasured by remember { mutableStateOf(false) }

                // Спецификация и цвет захватываются в композабл-контексте:
                // внутри LaunchedEffect/drawBehind вызывать @Composable нельзя.
                val posSpec = motionSpring<Float>(FitMotion.PILL_LEAD_DAMPING, FitMotion.PILL_LEAD_STIFFNESS)
                val indicatorColor = MaterialTheme.colorScheme.primary

                LaunchedEffect(selectedIndex, barWidth) {
                    if (barWidth <= 0 || tabs.isEmpty()) return@LaunchedEffect
                    val extraPx = with(density) { if (centerIcon != null) fabExtra.toPx() else 0f }
                    val slotPx = (barWidth - extraPx) / slotCount
                    val slotStart = cellIndex * slotPx + if (cellIndex > fabSlot) extraPx else 0f
                    val target = slotStart + (slotPx - pillPx) / 2f
                    if (!hasMeasured) {
                        // Первый показ: мгновенный снап (грабль про нулевую геометрию).
                        pos.snapTo(target)
                        hasMeasured = true
                        return@LaunchedEffect
                    }
                    pos.animateTo(target, posSpec)
                }

                // Квадратный индикатор: только draw, без layout на кадр.
                // Центр на 9dp от верха: сверху и снизу бара одинаковые отступы
                // (блок «иконка+подпись» 60dp центрируется в 78dp).
                Box(
                    Modifier
                        .matchParentSize()
                        .drawBehind {
                            if (!hasMeasured) return@drawBehind
                            val extraPx = if (centerIcon != null) fabExtra.toPx() else 0f
                            val slotPx = (size.width - extraPx) / slotCount
                            val slotStart = cellIndex * slotPx + if (cellIndex > fabSlot) extraPx else 0f
                            val pillCenterY = PILL_SIZE.toPx() / 2f + 9.dp.toPx()
                            drawRoundRect(
                                color = indicatorColor,
                                topLeft = Offset(slotStart + (slotPx - pillPx) / 2f, pillCenterY - PILL_SIZE.toPx() / 2f),
                                size = Size(pillPx, pillPx),
                                cornerRadius = CornerRadius(PILL_RADIUS.toPx(), PILL_RADIUS.toPx()),
                            )
                        }
                )

                // Вкладки центрируются по вертикали; слот FAB — распорка нужной
                // ширины (сама кнопка рисуется поверх бара отдельным Box).
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEachIndexed { index, tab ->
                        if (index == fabSlot && centerIcon != null) {
                            Spacer(Modifier.width(fabSlotWidth))
                        }
                        NavItem(
                            tab = tab,
                            selected = index == selectedIndex,
                            labelSize = labelFontSize,
                            onSelect = { onSelect(tab) },
                            modifier = Modifier.width(slotWidth),
                        )
                    }
                }
            }
        }
        if (centerIcon != null) {
            // Кнопка по центру своего слота (он совпадает с центром выреза):
            // при чётном числе ячеек это не центр бара.
            val fabX = fabCenter
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = fabX - FAB_SIZE / 2)
            ) {
                CenterFab(
                    icon = centerIcon,
                    contentDescription = centerContentDescription,
                    onClick = onCenterClick,
                )
            }
        }
    }
}

@Composable
private fun CenterFab(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = rememberPressSource()
    Box(modifier, contentAlignment = Alignment.Center) {
        // Кнопка целиком внутри бара: вырез в форме бара окружает её по всему
        // периметру, и кольцо вокруг прозрачное (см. NotchedBarShape).
        Box(
            Modifier
                .size(FAB_SIZE)
                .shadow(6.dp, CircleShape)
                .pressScale(src)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(interactionSource = src, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/** Форма бара: скруглённый прямоугольник минус круг под FAB (центр — по доле ширины). */
private class NotchedBarShape(
    private val cornerRadius: Dp,
    private val holeRadius: Dp,
    private val holeCenterY: Dp,
    /** Доля ширины бара, где центр выреза; 0.5 — центр бара (4 таба + FAB). */
    private val holeCenterXFrac: Float = 0.5f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = with(density) { cornerRadius.toPx() }
        val holeR = with(density) { holeRadius.toPx() }
        val holeY = with(density) { holeCenterY.toPx() }
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(r, r),
                )
            )
            addOval(Rect(center = Offset(size.width * holeCenterXFrac, holeY), radius = holeR))
            fillType = PathFillType.EvenOdd
        }
        return Outline.Generic(path)
    }
}

@Composable
private fun NavItem(
    tab: PillTab,
    selected: Boolean,
    labelSize: TextUnit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = rememberPressSource()
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = motionSpring(FitMotion.BOUNCY_DAMPING, FitMotion.BOUNCY_STIFFNESS),
        label = "navIconScale",
    )
    val tint by animateColorAsState(
        // Иконка стоит НА индикаторе (primary), значит цвет — «на primary»:
        // во всех темах это тёмный на светлом акценте, а не «на контейнере».
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onTertiaryContainer,
        animationSpec = motionSpring(FitMotion.SOFT_DAMPING, FitMotion.SOFT_STIFFNESS),
        label = "navTint",
    )
    // Подпись ниже индикатора — на фоне бара, поэтому выбирается акцентом,
    // а не цветом «на акценте» (иначе тёмный текст на тёмной пилюле).
    val labelTint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onTertiaryContainer,
        animationSpec = motionSpring(FitMotion.SOFT_DAMPING, FitMotion.SOFT_STIFFNESS),
        label = "navLabelTint",
    )
    Column(
        modifier
            .pressScale(src)
            .clickable(interactionSource = src, indication = null, onClick = onSelect),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Зона иконки фиксированной высоты — индикатор совпадает с ней,
        // блок иконка+подпись центрируется по вертикали в баре.
        Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier
                    .size(24.dp)
                    .scale(scale),
            )
        }
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = labelSize,
            color = labelTint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

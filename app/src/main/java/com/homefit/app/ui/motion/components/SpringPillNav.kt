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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homefit.app.ui.motion.FitMotion
import com.homefit.app.ui.motion.motionSpring
import com.homefit.app.ui.motion.pressScale
import com.homefit.app.ui.motion.rememberPressSource

/** Р’РєР»Р°РґРєР° РЅРёР¶РЅРµР№ РЅР°РІРёРіР°С†РёРё. */
data class PillTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val PILL_SIZE = 44.dp
private val PILL_RADIUS = 14.dp
private val FAB_SIZE = 62.dp
private val BAR_HEIGHT = 78.dp
// РџРѕРґРїРёСЃСЊ РЅРµ РІС‹РєР»СЋС‡Р°РµС‚СЃСЏ РЅР° СѓР·РєРёС… СЌРєСЂР°РЅР°С…: СЂР°Р·РјРµСЂ РїРѕРґР±РёСЂР°РµС‚СЃСЏ РїРѕРґ СЏС‡РµР№РєСѓ
// (СЃРј. labelSize РЅРёР¶Рµ), 11sp - РїРѕС‚РѕР»РѕРє, 8sp - РїРѕР», РЅРёР¶Рµ РЅРµС‡РёС‚Р°РµРјРѕ.
private val LABEL_MAX = 11.sp
private val LABEL_FLOOR = 8.sp
private val LABEL_REF = 10.sp
private val LABEL_MARGIN = 2.dp

/**
 * РџР»Р°РІР°СЋС‰Р°СЏ РЅРёР¶РЅСЏСЏ РЅР°РІРёРіР°С†РёСЏ: С‚С‘РјРЅР°СЏ РїРёР»СЋР»СЏ РЅР° РѕС‚СЃС‚СѓРїРµ РѕС‚ РєСЂР°С‘РІ, РІРЅСѓС‚СЂРё вЂ”
 * РІРєР»Р°РґРєРё Рё С†РµРЅС‚СЂР°Р»СЊРЅР°СЏ РєСЂСѓРіР»Р°СЏ FAB-РєРЅРѕРїРєР° (СЃС‚Р°СЂС‚ С‚СЂРµРЅРёСЂРѕРІРєРё). РљРІР°РґСЂР°С‚РЅС‹Р№
 * РёРЅРґРёРєР°С‚РѕСЂ РµРґРµС‚ Р·Р° РёРєРѕРЅРєРѕР№ РІС‹Р±СЂР°РЅРЅРѕР№ РІРєР»Р°РґРєРё РЅР° Р¶С‘СЃС‚РєРѕР№ РїСЂСѓР¶РёРЅРµ (620/40),
 * РёРєРѕРЅРєР° РѕС‚СЃРєР°РєРёРІР°РµС‚ РїСЂРё РІС‹Р±РѕСЂРµ. Р“РµРѕРјРµС‚СЂРёСЏ РЅРµ РїРµСЂРµСЃС‡РёС‚С‹РІР°РµС‚СЃСЏ: РёРЅРґРёРєР°С‚РѕСЂ
 * СЂРёСЃСѓРµС‚СЃСЏ РІ draw-С„Р°Р·Рµ РїРѕ РѕРґРЅРѕРјСѓ Animatable-РѕС‚РєР»РёРєСѓ.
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
            // Р—РѕРЅР° Р¶РµСЃС‚РѕРІ вЂ” СЃРЅР°СЂСѓР¶Рё Р±Р°СЂР°: С‚С‘РјРЅР°СЏ РїРѕРІРµСЂС…РЅРѕСЃС‚СЊ С†РµР»РёРєРѕРј floats
            // РЅР°Рґ РЅРµР№, Рё РѕС‚СЃС‚СѓРїС‹ РІРЅСѓС‚СЂРё Р±Р°СЂР° СЃРёРјРјРµС‚СЂРёС‡РЅС‹ РЅР° Р»СЋР±РѕРј СѓСЃС‚СЂРѕР№СЃС‚РІРµ.
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    ) {
        // РЎР»РѕС‚С‹ РїРѕРґРѕР±СЂР°РЅС‹ С‚Р°Рє, С‡С‚РѕР±С‹ Р’РР—РЈРђР›Р¬РќР«Р• Р·Р°Р·РѕСЂС‹ Р±С‹Р»Рё РѕРґРёРЅР°РєРѕРІС‹РјРё: Р·Р°Р·РѕСЂ
        // РјРµР¶РґСѓ СЃРѕСЃРµРґРЅРёРјРё РёРєРѕРЅРєР°РјРё СЂР°РІРµРЅ Р·Р°Р·РѕСЂСѓ РјРµР¶РґСѓ РёРєРѕРЅРєРѕР№ Рё РєСЂР°РµРј РєСЂСѓРіР° FAB
        // (РёРЅР°С‡Рµ Р±РѕР»СЊС€РѕР№ РєСЂСѓРі FAB В«СЃСЉРµРґР°РµС‚В» Р·Р°Р·РѕСЂ Рё СЃРѕСЃРµРґРЅРёРµ РІРєР»Р°РґРєРё РІС‹РіР»СЏРґСЏС‚
        // РїСЂРёР¶Р°С‚С‹РјРё). РР· СЂР°РІРµРЅСЃС‚РІР° Р·Р°Р·РѕСЂРѕРІ:
        //   slot в€’ iconW = (slot + fabSlotW)/2 в€’ iconW/2 в€’ fabW/2
        //   в†’ fabSlotW = slot + fabW в€’ iconW
        // Рё РёР· Nв€’1 СЃР»РѕС‚РѕРІ + fabSlotW = С€РёСЂРёРЅР° Р±Р°СЂР° в†’ slot = (W в€’ (fabW в€’ iconW))/N,
        // РіРґРµ N = С‚Р°Р±С‹ + FAB-СЃР»РѕС‚. РџСЂРё 4 С‚Р°Р±Р°С… С„РѕСЂРјСѓР»Р° СЃР°РјР° РґР°С‘С‚ FAB РІ С†РµРЅС‚СЂРµ Р±Р°СЂР°.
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

        // РџРѕРґРїРёСЃРё РІРёРґРЅС‹ РІСЃРµРіРґР°. Р Р°Р·РјРµСЂ РѕР±С‰РёР№ РґР»СЏ РІСЃРµС… Рё СЂР°РІРµРЅ max(8sp, min(11sp,
        // С‡С‚Рѕ РІР»РµР·Р°РµС‚ РІ СЏС‡РµР№РєСѓ)): РЅР° СѓР·РєРѕРј СЌРєСЂР°РЅРµ В«РџСЂРѕРіСЂРµСЃСЃВ» РїСЂРё 130% С€СЂРёС„С‚Р°
        // РёРЅР°С‡Рµ РѕР±СЂРµР·Р°РµС‚СЃСЏ, РїРѕСЌС‚РѕРјСѓ СЃРёСЃС‚РµРјРЅС‹Р№ РјР°СЃС€С‚Р°Р± СЃРІРµСЂС… РІР»РµР·Р°СЋС‰РµРіРѕ РЅРµ
        // РїСЂРёРјРµРЅСЏРµС‚СЃСЏ - С‚РµРєСЃС‚ РѕСЃС‚Р°С‘С‚СЃСЏ С†РµР»С‹Рј, Р° РЅРµ В«РџСЂРѕРіСЂРµСЃ...В».
        val fontScale = LocalDensity.current.fontScale
        val measurer = rememberTextMeasurer()
        val labelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        val widestPerSp = remember(tabs, labelStyle, fontScale) {
            val widestPx = tabs.maxOfOrNull { tab ->
                measurer.measure(
                    text = AnnotatedString(tab.label),
                    style = labelStyle.copy(fontSize = LABEL_REF),
                    softWrap = false,
                    maxLines = 1,
                    constraints = Constraints(),
                ).size.width
            } ?: 0
            widestPx / LABEL_REF.value
        } / fontScale
        val availPx = with(density) { (slotWidth - LABEL_MARGIN).toPx() }
        val fitSp = if (widestPerSp > 0f) availPx / widestPerSp else LABEL_MAX.value
        val labelSize = (minOf(LABEL_MAX.value, fitSp).coerceAtLeast(LABEL_FLOOR.value) / fontScale).sp

        Surface(
            // РљРІР°РґСЂР°С‚РЅРµРµ РїРёР»СЋР»Рё: СЏРІРЅС‹Р№ СЂР°РґРёСѓСЃ РІРјРµСЃС‚Рѕ РїРѕР»РЅРѕРіРѕ СЃРєСЂСѓРіР»РµРЅРёСЏ.
            // Р¤РѕСЂРјР° СЃ РєСЂСѓРіР»С‹Рј РІС‹СЂРµР·РѕРј РїРѕРґ FAB вЂ” РєРѕР»СЊС†Рѕ РІРѕРєСЂСѓРі РєРЅРѕРїРєРё РїСЂРѕР·СЂР°С‡РЅРѕРµ
            // СЃРѕ РІСЃРµС… СЃС‚РѕСЂРѕРЅ (РєРЅРѕРїРєР° С†РµР»РёРєРѕРј РІРЅСѓС‚СЂРё Р±Р°СЂР°, РІС‹СЂРµР· РµС‘ РѕРєСЂСѓР¶Р°РµС‚):
            // СЃРєРІРѕР·СЊ РїСЂРѕСЃРІРµС‚ РІРёРґРЅРѕ СЃРѕРґРµСЂР¶РёРјРѕРµ РїСЂРёР»РѕР¶РµРЅРёСЏ. РўРµРЅСЊ РјРёРЅРёРјР°Р»СЊРЅР°СЏ:
            // РЅР° Р±РѕР»СЊС€РѕР№ РІС‹СЃРѕС‚Рµ С‚РµРЅСЊ РІРЅСѓС‚СЂРё РІС‹СЂРµР·Р° Р·Р°С‚РµРјРЅСЏРµС‚ РїСЂРѕСЃРІРµС‚.
            // Р’С‹СЂРµР· С†РµРЅС‚СЂРёСЂСѓРµС‚СЃСЏ РЅР° СЃР»РѕС‚Рµ FAB, Р° РЅРµ РЅР° С†РµРЅС‚СЂРµ Р±Р°СЂР°.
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
                    .height(BAR_HEIGHT),
            ) {
                val pos = remember { Animatable(0f) }
                var hasMeasured by remember { mutableStateOf(false) }

                // РЎРїРµС†РёС„РёРєР°С†РёСЏ Рё С†РІРµС‚ Р·Р°С…РІР°С‚С‹РІР°СЋС‚СЃСЏ РІ РєРѕРјРїРѕР·Р°Р±Р»-РєРѕРЅС‚РµРєСЃС‚Рµ:
                // РІРЅСѓС‚СЂРё LaunchedEffect/drawBehind РІС‹Р·С‹РІР°С‚СЊ @Composable РЅРµР»СЊР·СЏ.
                val posSpec = motionSpring<Float>(FitMotion.PILL_LEAD_DAMPING, FitMotion.PILL_LEAD_STIFFNESS)
                val indicatorColor = MaterialTheme.colorScheme.primary

                LaunchedEffect(selectedIndex, barWidth) {
                    if (barWidth <= 0 || tabs.isEmpty()) return@LaunchedEffect
                    val extraPx = with(density) { if (centerIcon != null) fabExtra.toPx() else 0f }
                    val slotPx = (barWidth - extraPx) / slotCount
                    val slotStart = cellIndex * slotPx + if (cellIndex > fabSlot) extraPx else 0f
                    val target = slotStart + (slotPx - pillPx) / 2f
                    if (!hasMeasured) {
                        // РџРµСЂРІС‹Р№ РїРѕРєР°Р·: РјРіРЅРѕРІРµРЅРЅС‹Р№ СЃРЅР°Рї (РіСЂР°Р±Р»СЊ РїСЂРѕ РЅСѓР»РµРІСѓСЋ РіРµРѕРјРµС‚СЂРёСЋ).
                        pos.snapTo(target)
                        hasMeasured = true
                        return@LaunchedEffect
                    }
                    pos.animateTo(target, posSpec)
                }

                // РљРІР°РґСЂР°С‚РЅС‹Р№ РёРЅРґРёРєР°С‚РѕСЂ: С‚РѕР»СЊРєРѕ draw, Р±РµР· layout РЅР° РєР°РґСЂ.
                // Р¦РµРЅС‚СЂ РёРЅРґРёРєР°С‚РѕСЂР° = С†РµРЅС‚СЂ Р±Р»РѕРєР° РёРєРѕРЅРєРё, Р° РЅРµ РјР°РіРёС‡РµСЃРєРѕРµ 9dp РѕС‚
                // РІРµСЂС…Р°: Column В«РёРєРѕРЅРєР°+РїРѕРґРїРёСЃСЊВ» С†РµРЅС‚СЂРёСЂСѓРµС‚СЃСЏ РІ Р±Р°СЂРµ, РїРѕСЌС‚РѕРјСѓ
                // РїСЂРё СЃРєСЂС‹С‚С‹С… РїРѕРґРїРёСЃСЏС… РёРєРѕРЅРєР° СѓРµР·Р¶Р°РµС‚ РЅР° РїРѕР»РѕРІРёРЅСѓ РїРѕРґРїРёСЃРё РІРЅРёР·.
                val indicatorColumnHeight = PILL_SIZE + with(density) { labelStyle.lineHeight.toDp() }
                Box(
                    Modifier
                        .matchParentSize()
                        .drawBehind {
                            if (!hasMeasured) return@drawBehind
                            val extraPx = if (centerIcon != null) fabExtra.toPx() else 0f
                            val slotPx = (size.width - extraPx) / slotCount
                            val slotStart = cellIndex * slotPx + if (cellIndex > fabSlot) extraPx else 0f
                            val pillCenterY = ((BAR_HEIGHT - indicatorColumnHeight) / 2 + PILL_SIZE / 2).toPx()
                            drawRoundRect(
                                color = indicatorColor,
                                topLeft = Offset(slotStart + (slotPx - pillPx) / 2f, pillCenterY - PILL_SIZE.toPx() / 2f),
                                size = Size(pillPx, pillPx),
                                cornerRadius = CornerRadius(PILL_RADIUS.toPx(), PILL_RADIUS.toPx()),
                            )
                        }
                )

                // Р’РєР»Р°РґРєРё С†РµРЅС‚СЂРёСЂСѓСЋС‚СЃСЏ РїРѕ РІРµСЂС‚РёРєР°Р»Рё; СЃР»РѕС‚ FAB вЂ” СЂР°СЃРїРѕСЂРєР° РЅСѓР¶РЅРѕР№
                // С€РёСЂРёРЅС‹ (СЃР°РјР° РєРЅРѕРїРєР° СЂРёСЃСѓРµС‚СЃСЏ РїРѕРІРµСЂС… Р±Р°СЂР° РѕС‚РґРµР»СЊРЅС‹Рј Box).
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEachIndexed { index, tab ->
                        if (index == fabSlot && centerIcon != null) {
                            Spacer(Modifier.width(fabSlotWidth))
                        }
                        NavItem(
                            tab = tab,
                            selected = index == selectedIndex,
                            labelSize = labelSize,
                            onSelect = { onSelect(tab) },
                            modifier = Modifier.width(slotWidth),
                        )
                    }
                }
            }
        }
        if (centerIcon != null) {
            // РљРЅРѕРїРєР° РїРѕ С†РµРЅС‚СЂСѓ СЃРІРѕРµРіРѕ СЃР»РѕС‚Р° (РѕРЅ СЃРѕРІРїР°РґР°РµС‚ СЃ С†РµРЅС‚СЂРѕРј РІС‹СЂРµР·Р°):
            // РїСЂРё С‡С‘С‚РЅРѕРј С‡РёСЃР»Рµ СЏС‡РµРµРє СЌС‚Рѕ РЅРµ С†РµРЅС‚СЂ Р±Р°СЂР°.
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
        // РљРЅРѕРїРєР° С†РµР»РёРєРѕРј РІРЅСѓС‚СЂРё Р±Р°СЂР°: РІС‹СЂРµР· РІ С„РѕСЂРјРµ Р±Р°СЂР° РѕРєСЂСѓР¶Р°РµС‚ РµС‘ РїРѕ РІСЃРµРјСѓ
        // РїРµСЂРёРјРµС‚СЂСѓ, Рё РєРѕР»СЊС†Рѕ РІРѕРєСЂСѓРі РїСЂРѕР·СЂР°С‡РЅРѕРµ (СЃРј. NotchedBarShape).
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

/** Р¤РѕСЂРјР° Р±Р°СЂР°: СЃРєСЂСѓРіР»С‘РЅРЅС‹Р№ РїСЂСЏРјРѕСѓРіРѕР»СЊРЅРёРє РјРёРЅСѓСЃ РєСЂСѓРі РїРѕРґ FAB (С†РµРЅС‚СЂ вЂ” РїРѕ РґРѕР»Рµ С€РёСЂРёРЅС‹). */
private class NotchedBarShape(
    private val cornerRadius: Dp,
    private val holeRadius: Dp,
    private val holeCenterY: Dp,
    /** Р”РѕР»СЏ С€РёСЂРёРЅС‹ Р±Р°СЂР°, РіРґРµ С†РµРЅС‚СЂ РІС‹СЂРµР·Р°; 0.5 вЂ” С†РµРЅС‚СЂ Р±Р°СЂР° (4 С‚Р°Р±Р° + FAB). */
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
        // РРєРѕРЅРєР° СЃС‚РѕРёС‚ РќРђ РёРЅРґРёРєР°С‚РѕСЂРµ (primary), Р·РЅР°С‡РёС‚ С†РІРµС‚ вЂ” В«РЅР° primaryВ»:
        // РІРѕ РІСЃРµС… С‚РµРјР°С… СЌС‚Рѕ С‚С‘РјРЅС‹Р№ РЅР° СЃРІРµС‚Р»РѕРј Р°РєС†РµРЅС‚Рµ, Р° РЅРµ В«РЅР° РєРѕРЅС‚РµР№РЅРµСЂРµВ».
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onTertiaryContainer,
        animationSpec = motionSpring(FitMotion.SOFT_DAMPING, FitMotion.SOFT_STIFFNESS),
        label = "navTint",
    )
    // РџРѕРґРїРёСЃСЊ РЅРёР¶Рµ РёРЅРґРёРєР°С‚РѕСЂР° вЂ” РЅР° С„РѕРЅРµ Р±Р°СЂР°, РїРѕСЌС‚РѕРјСѓ РІС‹Р±РёСЂР°РµС‚СЃСЏ Р°РєС†РµРЅС‚РѕРј,
    // Р° РЅРµ С†РІРµС‚РѕРј В«РЅР° Р°РєС†РµРЅС‚РµВ» (РёРЅР°С‡Рµ С‚С‘РјРЅС‹Р№ С‚РµРєСЃС‚ РЅР° С‚С‘РјРЅРѕР№ РїРёР»СЋР»Рµ).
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
        // Р—РѕРЅР° РёРєРѕРЅРєРё С„РёРєСЃРёСЂРѕРІР°РЅРЅРѕР№ РІС‹СЃРѕС‚С‹ вЂ” РёРЅРґРёРєР°С‚РѕСЂ СЃРѕРІРїР°РґР°РµС‚ СЃ РЅРµР№,
        // Р±Р»РѕРє РёРєРѕРЅРєР°+РїРѕРґРїРёСЃСЊ С†РµРЅС‚СЂРёСЂСѓРµС‚СЃСЏ РїРѕ РІРµСЂС‚РёРєР°Р»Рё РІ Р±Р°СЂРµ.
        Box(Modifier.height(PILL_SIZE), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = tab.icon,
                // РџРѕРґРїРёСЃСЊ РІРёРґРЅР° СЂСЏРґРѕРј вЂ” РґСѓР±Р»РёСЂРѕРІР°С‚СЊ РµС‘ РІ TalkBack РЅРµ РЅСѓР¶РЅРѕ.
                contentDescription = null,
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
            overflow = TextOverflow.Ellipsis,
        )
    }
}


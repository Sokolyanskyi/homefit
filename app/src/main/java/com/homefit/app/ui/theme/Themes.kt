package com.homefit.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Именованная тема: светлые и тёмные схемы + цвет для превью. */
data class AppTheme(
    val id: String,
    val label: String,
    val preview: Color,
    val light: ColorScheme,
    val dark: ColorScheme,
)

/**
 * Полная палитра темы. Всё тематизировано явно: tertiary (CTA-градиент,
 * баннер «Поехали!»), фон и surfaceVariant — раньше там просачивался
 * дефолтный фиолетовый Material.
 */
private data class Palette(
    // primary
    val primaryL: Color, val containerL: Color, val onContainerL: Color,
    val primaryD: Color, val containerD: Color, val onContainerD: Color,
    // secondary
    val secondaryL: Color, val secondaryD: Color,
    // tertiary — второй акцент градиентов и «успешных» поверхностей
    val tertiaryL: Color, val tertiaryD: Color,
    val tertiaryContainerL: Color, val onTertiaryContainerL: Color,
    val tertiaryContainerD: Color, val onTertiaryContainerD: Color,
    // фон и нейтрали с подмесом тона темы
    val bgL: Color, val bgD: Color,
    val svL: Color, val onSvL: Color,
    val svD: Color, val onSvD: Color,
    val surfaceD: Color,
    // тёмный текст на светлом акценте в тёмной теме (раньше был бирюзовый у всех)
    val onAccentD: Color,
    // текст на primary в светлой схеме: светлым акцентам (лайм) нужен тёмный текст
    val onPrimaryL: Color = Color.White,
)

private fun lightScheme(p: Palette): ColorScheme = lightColorScheme(
    primary = p.primaryL,
    onPrimary = p.onPrimaryL,
    primaryContainer = p.containerL,
    onPrimaryContainer = p.onContainerL,
    secondary = p.secondaryL,
    onSecondary = Color.White,
    // Контейнер вторичного акцента (выбранные чипы-фильтры) — из палитры,
    // иначе M3 подставляет розово-сиреневый дефолт.
    secondaryContainer = p.containerL,
    onSecondaryContainer = p.onContainerL,
    tertiary = p.tertiaryL,
    onTertiary = Color.White,
    tertiaryContainer = p.tertiaryContainerL,
    onTertiaryContainer = p.onTertiaryContainerL,
    background = p.bgL,
    surface = p.bgL,
    surfaceVariant = p.svL,
    onSurfaceVariant = p.onSvL,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = p.bgL,
    surfaceContainer = p.svL,
    surfaceContainerHigh = p.svL,
    surfaceContainerHighest = p.svL,
)

private fun darkScheme(p: Palette): ColorScheme = darkColorScheme(
    primary = p.primaryD,
    onPrimary = p.onAccentD,
    primaryContainer = p.containerD,
    onPrimaryContainer = p.onContainerD,
    secondary = p.secondaryD,
    onSecondary = p.onAccentD,
    secondaryContainer = p.containerD,
    onSecondaryContainer = p.onContainerD,
    tertiary = p.tertiaryD,
    onTertiary = p.onAccentD,
    tertiaryContainer = p.tertiaryContainerD,
    onTertiaryContainer = p.onTertiaryContainerD,
    background = p.bgD,
    surface = p.bgD,
    surfaceVariant = p.svD,
    onSurfaceVariant = p.onSvD,
    surfaceContainerLowest = p.bgD,
    surfaceContainerLow = p.surfaceD,
    surfaceContainer = p.surfaceD,
    surfaceContainerHigh = p.surfaceD,
    surfaceContainerHighest = p.surfaceD,
)

object Themes {

    const val DEFAULT_ID = "neon"

    // ─── 7 светлых (пастельных) тем ────────────────────────────────────
    // Светлая схема здесь — главная: тонированные пастельные фоны и
    // мягкие акценты; тёмная пара — разумный тёмный аналог.

    private val mintPalette = Palette(
        primaryL = Color(0xFF2E7D6B), containerL = Color(0xFFC9E9DF), onContainerL = Color(0xFF0B332B),
        primaryD = Color(0xFF7FD8C0), containerD = Color(0xFF145043), onContainerD = Color(0xFFC9E9DF),
        secondaryL = Color(0xFF4E7CA8), secondaryD = Color(0xFF9FBFDB),
        tertiaryL = Color(0xFFC25E8F), tertiaryD = Color(0xFFE39BC0),
        tertiaryContainerL = Color(0xFFFFD5E4), onTertiaryContainerL = Color(0xFF55112F),
        tertiaryContainerD = Color(0xFF5C2340), onTertiaryContainerD = Color(0xFFFFD5E4),
        bgL = Color(0xFFEFF7F3), bgD = Color(0xFF0D1512),
        svL = Color(0xFFDCEAE4), onSvL = Color(0xFF3E4A45),
        svD = Color(0xFF3B4742), onSvD = Color(0xFFC5D1CB),
        surfaceD = Color(0xFF16211C),
        onAccentD = Color(0xFF0E2C25),
    )

    private val skyPalette = Palette(
        primaryL = Color(0xFF3178B5), containerL = Color(0xFFCCE3F7), onContainerL = Color(0xFF0C3050),
        primaryD = Color(0xFF85C1F0), containerD = Color(0xFF0F4C7A), onContainerD = Color(0xFFCCE3F7),
        secondaryL = Color(0xFF26A69A), secondaryD = Color(0xFF80CBC4),
        tertiaryL = Color(0xFFF2B01E), tertiaryD = Color(0xFFFFD54F),
        tertiaryContainerL = Color(0xFFFFECB3), onTertiaryContainerL = Color(0xFF4A3000),
        tertiaryContainerD = Color(0xFF5C4400), onTertiaryContainerD = Color(0xFFFFECB3),
        bgL = Color(0xFFEFF5FB), bgD = Color(0xFF0C1218),
        svL = Color(0xFFDEE8F2), onSvL = Color(0xFF3F4A56),
        svD = Color(0xFF3D4752), onSvD = Color(0xFFC6CFD9),
        surfaceD = Color(0xFF181F26),
        onAccentD = Color(0xFF0A1D33),
    )

    private val lemonPalette = Palette(
        primaryL = Color(0xFF8D6E00), containerL = Color(0xFFF9EFC0), onContainerL = Color(0xFF3E3200),
        primaryD = Color(0xFFE8C94A), containerD = Color(0xFF4A3D00), onContainerD = Color(0xFFF9EFC0),
        secondaryL = Color(0xFF00838F), secondaryD = Color(0xFF4DD0E1),
        tertiaryL = Color(0xFFE15A50), tertiaryD = Color(0xFFFF8A80),
        tertiaryContainerL = Color(0xFFFFD9D4), onTertiaryContainerL = Color(0xFF55100B),
        tertiaryContainerD = Color(0xFF5C1A14), onTertiaryContainerD = Color(0xFFFFD9D4),
        bgL = Color(0xFFFDF8E8), bgD = Color(0xFF14120A),
        svL = Color(0xFFEFEADB), onSvL = Color(0xFF4A4536),
        svD = Color(0xFF4A4437), onSvD = Color(0xFFD1CCBC),
        surfaceD = Color(0xFF1F1C10),
        onAccentD = Color(0xFF2E2500),
    )

    private val peachPalette = Palette(
        primaryL = Color(0xFFBF5B3B), containerL = Color(0xFFFFDCC8), onContainerL = Color(0xFF55200B),
        primaryD = Color(0xFFFFB59A), containerD = Color(0xFF7A3418), onContainerD = Color(0xFFFFDCC8),
        secondaryL = Color(0xFF5C8A50), secondaryD = Color(0xFFA5C998),
        tertiaryL = Color(0xFF8E4A9E), tertiaryD = Color(0xFFC88FD4),
        tertiaryContainerL = Color(0xFFEAD3F2), onTertiaryContainerL = Color(0xFF331043),
        tertiaryContainerD = Color(0xFF462057), onTertiaryContainerD = Color(0xFFEAD3F2),
        bgL = Color(0xFFFAF1EA), bgD = Color(0xFF17100B),
        svL = Color(0xFFEDE2D8), onSvL = Color(0xFF4A423A),
        svD = Color(0xFF4A4137), onSvD = Color(0xFFD0C7BB),
        surfaceD = Color(0xFF241A14),
        onAccentD = Color(0xFF331408),
    )

    private val vanillaPalette = Palette(
        primaryL = Color(0xFF8D5B34), containerL = Color(0xFFF3E1C8), onContainerL = Color(0xFF3D2712),
        primaryD = Color(0xFFD8A96E), containerD = Color(0xFF4E3218), onContainerD = Color(0xFFF3E1C8),
        secondaryL = Color(0xFF4E7C6A), secondaryD = Color(0xFF9CC7B4),
        tertiaryL = Color(0xFFC04A5A), tertiaryD = Color(0xFFE88B96),
        tertiaryContainerL = Color(0xFFFFD9DC), onTertiaryContainerL = Color(0xFF55121A),
        tertiaryContainerD = Color(0xFF5C1B24), onTertiaryContainerD = Color(0xFFFFD9DC),
        bgL = Color(0xFFFAF4EA), bgD = Color(0xFF16110B),
        svL = Color(0xFFECE5D8), onSvL = Color(0xFF494335),
        svD = Color(0xFF484234), onSvD = Color(0xFFCFC9BB),
        surfaceD = Color(0xFF221B12),
        onAccentD = Color(0xFF2C1B0D),
    )

    private val sakuraPalette = Palette(
        primaryL = Color(0xFFB0486E), containerL = Color(0xFFFFD3E0), onContainerL = Color(0xFF4E0F26),
        primaryD = Color(0xFFFFA8C5), containerD = Color(0xFF6E1F3C), onContainerD = Color(0xFFFFD3E0),
        secondaryL = Color(0xFF6A4FA3), secondaryD = Color(0xFFB39DDB),
        tertiaryL = Color(0xFF2E9E77), tertiaryD = Color(0xFF83D6B4),
        tertiaryContainerL = Color(0xFFC6EBDA), onTertiaryContainerL = Color(0xFF0C3828),
        tertiaryContainerD = Color(0xFF14503B), onTertiaryContainerD = Color(0xFFC6EBDA),
        bgL = Color(0xFFFAF1F4), bgD = Color(0xFF150E11),
        svL = Color(0xFFEBDFE4), onSvL = Color(0xFF494044),
        svD = Color(0xFF483F43), onSvD = Color(0xFFCCC2C7),
        surfaceD = Color(0xFF21161A),
        onAccentD = Color(0xFF2E0A18),
    )

    private val sagePalette = Palette(
        primaryL = Color(0xFF5F7A52), containerL = Color(0xFFD8E4C8), onContainerL = Color(0xFF22300F),
        primaryD = Color(0xFFB4C99A), containerD = Color(0xFF32401F), onContainerD = Color(0xFFD8E4C8),
        secondaryL = Color(0xFFB05C48), secondaryD = Color(0xFFE09A85),
        tertiaryL = Color(0xFF52779E), tertiaryD = Color(0xFF9BBBD9),
        tertiaryContainerL = Color(0xFFD3E1F2), onTertiaryContainerL = Color(0xFF10293E),
        tertiaryContainerD = Color(0xFF1E3A54), onTertiaryContainerD = Color(0xFFD3E1F2),
        bgL = Color(0xFFF3F6EB), bgD = Color(0xFF10140A),
        svL = Color(0xFFE2E8D5), onSvL = Color(0xFF434A38),
        svD = Color(0xFF434A37), onSvD = Color(0xFFCBCFBE),
        surfaceD = Color(0xFF191F11),
        onAccentD = Color(0xFF1D2A0D),
    )

    val all: List<AppTheme> = listOf(
        // Крем-лайм «Неон»: тёплый светлый фон, кислотный акцент с тёмным текстом
        // и угольные карточки-акценты (tertiary = уголь, кольцо цели и навбар тёмные).
        AppTheme(
            id = "neon",
            label = "Неон",
            preview = Color(0xFFC8F031),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFFC8F031), containerL = Color(0xFFE4FA7A), onContainerL = Color(0xFF23250A),
                    primaryD = Color(0xFFC8F031), containerD = Color(0xFF3A4212), onContainerD = Color(0xFFE4FA7A),
                    secondaryL = Color(0xFFEF6C00), secondaryD = Color(0xFFFFB74D),
                    tertiaryL = Color(0xFF21211E), tertiaryD = Color(0xFFD6F85A),
                    tertiaryContainerL = Color(0xFF1E1E1C), onTertiaryContainerL = Color(0xFFF1EFE6),
                    tertiaryContainerD = Color(0xFF262B16), onTertiaryContainerD = Color(0xFFDFF3B8),
                    bgL = Color(0xFFF1EFE6), bgD = Color(0xFF0E0F0A),
                    svL = Color(0xFFFBFAF4), onSvL = Color(0xFF57564C),
                    svD = Color(0xFF343828), onSvD = Color(0xFFC9CDB8),
                    surfaceD = Color(0xFF161810),
                    onAccentD = Color(0xFF131307),
                    onPrimaryL = Color(0xFF16160F),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFFC8F031), containerL = Color(0xFFE4FA7A), onContainerL = Color(0xFF23250A),
                    primaryD = Color(0xFFC8F031), containerD = Color(0xFF3A4212), onContainerD = Color(0xFFE4FA7A),
                    secondaryL = Color(0xFFEF6C00), secondaryD = Color(0xFFFFB74D),
                    tertiaryL = Color(0xFF21211E), tertiaryD = Color(0xFFD6F85A),
                    tertiaryContainerL = Color(0xFF1E1E1C), onTertiaryContainerL = Color(0xFFF1EFE6),
                    tertiaryContainerD = Color(0xFF262B16), onTertiaryContainerD = Color(0xFFDFF3B8),
                    bgL = Color(0xFFF1EFE6), bgD = Color(0xFF0E0F0A),
                    svL = Color(0xFFFBFAF4), onSvL = Color(0xFF57564C),
                    svD = Color(0xFF343828), onSvD = Color(0xFFC9CDB8),
                    surfaceD = Color(0xFF161810),
                    onAccentD = Color(0xFF131307),
                    onPrimaryL = Color(0xFF16160F),
                ),
            ),
        ),
        AppTheme(
            id = "emerald",
            label = "Изумруд",
            preview = Color(0xFF00695C),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFF00695C), containerL = Color(0xFFB2DFDB), onContainerL = Color(0xFF00332C),
                    primaryD = Color(0xFF4DB6AC), containerD = Color(0xFF004A40), onContainerD = Color(0xFFB2DFDB),
                    secondaryL = Color(0xFFFF7043), secondaryD = Color(0xFFFF8A65),
                    tertiaryL = Color(0xFF558B2F), tertiaryD = Color(0xFFAED581),
                    tertiaryContainerL = Color(0xFFDCEDC8), onTertiaryContainerL = Color(0xFF1F3300),
                    tertiaryContainerD = Color(0xFF33511B), onTertiaryContainerD = Color(0xFFDCEDC8),
                    bgL = Color(0xFFF4FAF7), bgD = Color(0xFF0D1512),
                    svL = Color(0xFFDDE8E2), onSvL = Color(0xFF414944),
                    svD = Color(0xFF3B4742), onSvD = Color(0xFFC5D1CB),
                    surfaceD = Color(0xFF16211C),
                    onAccentD = Color(0xFF0C1F1B),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFF00695C), containerL = Color(0xFFB2DFDB), onContainerL = Color(0xFF00332C),
                    primaryD = Color(0xFF4DB6AC), containerD = Color(0xFF004A40), onContainerD = Color(0xFFB2DFDB),
                    secondaryL = Color(0xFFFF7043), secondaryD = Color(0xFFFF8A65),
                    tertiaryL = Color(0xFF558B2F), tertiaryD = Color(0xFFAED581),
                    tertiaryContainerL = Color(0xFFDCEDC8), onTertiaryContainerL = Color(0xFF1F3300),
                    tertiaryContainerD = Color(0xFF33511B), onTertiaryContainerD = Color(0xFFDCEDC8),
                    bgL = Color(0xFFF4FAF7), bgD = Color(0xFF0D1512),
                    svL = Color(0xFFDDE8E2), onSvL = Color(0xFF414944),
                    svD = Color(0xFF3B4742), onSvD = Color(0xFFC5D1CB),
                    surfaceD = Color(0xFF16211C),
                    onAccentD = Color(0xFF0C1F1B),
                ),
            ),
        ),
        // Бело-красная: белая поверхность, красный акцент.
        AppTheme(
            id = "classic_red",
            label = "Классика",
            preview = Color(0xFFC62828),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFFC62828), containerL = Color(0xFFFFDAD6), onContainerL = Color(0xFF410002),
                    primaryD = Color(0xFFFF867C), containerD = Color(0xFF93000A), onContainerD = Color(0xFFFFDAD6),
                    secondaryL = Color(0xFF455A64), secondaryD = Color(0xFFB0BEC5),
                    tertiaryL = Color(0xFF1565C0), tertiaryD = Color(0xFF64B5F6),
                    tertiaryContainerL = Color(0xFFBBDEFB), onTertiaryContainerL = Color(0xFF002E5D),
                    tertiaryContainerD = Color(0xFF00458F), onTertiaryContainerD = Color(0xFFBBDEFB),
                    bgL = Color(0xFFFAF5F4), bgD = Color(0xFF150E0E),
                    svL = Color(0xFFEAE1E0), onSvL = Color(0xFF484443),
                    svD = Color(0xFF494140), onSvD = Color(0xFFCDC5C3),
                    surfaceD = Color(0xFF211817),
                    onAccentD = Color(0xFF2B0505),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFFC62828), containerL = Color(0xFFFFDAD6), onContainerL = Color(0xFF410002),
                    primaryD = Color(0xFFFF867C), containerD = Color(0xFF93000A), onContainerD = Color(0xFFFFDAD6),
                    secondaryL = Color(0xFF455A64), secondaryD = Color(0xFFB0BEC5),
                    tertiaryL = Color(0xFF1565C0), tertiaryD = Color(0xFF64B5F6),
                    tertiaryContainerL = Color(0xFFBBDEFB), onTertiaryContainerL = Color(0xFF002E5D),
                    tertiaryContainerD = Color(0xFF00458F), onTertiaryContainerD = Color(0xFFBBDEFB),
                    bgL = Color(0xFFFAF5F4), bgD = Color(0xFF150E0E),
                    svL = Color(0xFFEAE1E0), onSvL = Color(0xFF484443),
                    svD = Color(0xFF494140), onSvD = Color(0xFFCDC5C3),
                    surfaceD = Color(0xFF211817),
                    onAccentD = Color(0xFF2B0505),
                ),
            ),
        ),
        AppTheme(
            id = "ocean",
            label = "Океан",
            preview = Color(0xFF1565C0),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFF1565C0), containerL = Color(0xFFBBDEFB), onContainerL = Color(0xFF002E5D),
                    primaryD = Color(0xFF64B5F6), containerD = Color(0xFF00458F), onContainerD = Color(0xFFBBDEFB),
                    secondaryL = Color(0xFF00897B), secondaryD = Color(0xFF4DB6AC),
                    tertiaryL = Color(0xFFFFB300), tertiaryD = Color(0xFFFFD54F),
                    tertiaryContainerL = Color(0xFFFFECB3), onTertiaryContainerL = Color(0xFF4A3000),
                    tertiaryContainerD = Color(0xFF5C4400), onTertiaryContainerD = Color(0xFFFFECB3),
                    bgL = Color(0xFFF3F7FB), bgD = Color(0xFF0D1218),
                    svL = Color(0xFFDEE6EE), onSvL = Color(0xFF414752),
                    svD = Color(0xFF3D4752), onSvD = Color(0xFFC6CFD9),
                    surfaceD = Color(0xFF181F26),
                    onAccentD = Color(0xFF0A1D33),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFF1565C0), containerL = Color(0xFFBBDEFB), onContainerL = Color(0xFF002E5D),
                    primaryD = Color(0xFF64B5F6), containerD = Color(0xFF00458F), onContainerD = Color(0xFFBBDEFB),
                    secondaryL = Color(0xFF00897B), secondaryD = Color(0xFF4DB6AC),
                    tertiaryL = Color(0xFFFFB300), tertiaryD = Color(0xFFFFD54F),
                    tertiaryContainerL = Color(0xFFFFECB3), onTertiaryContainerL = Color(0xFF4A3000),
                    tertiaryContainerD = Color(0xFF5C4400), onTertiaryContainerD = Color(0xFFFFECB3),
                    bgL = Color(0xFFF3F7FB), bgD = Color(0xFF0D1218),
                    svL = Color(0xFFDEE6EE), onSvL = Color(0xFF414752),
                    svD = Color(0xFF3D4752), onSvD = Color(0xFFC6CFD9),
                    surfaceD = Color(0xFF181F26),
                    onAccentD = Color(0xFF0A1D33),
                ),
            ),
        ),
        AppTheme(
            id = "lavender",
            label = "Лаванда",
            preview = Color(0xFF6A4FA3),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFF6A4FA3), containerL = Color(0xFFD9CCF5), onContainerL = Color(0xFF24134D),
                    primaryD = Color(0xFFB39DDB), containerD = Color(0xFF4A2F7E), onContainerD = Color(0xFFD9CCF5),
                    secondaryL = Color(0xFFF06292), secondaryD = Color(0xFFF48FB1),
                    tertiaryL = Color(0xFFAD1457), tertiaryD = Color(0xFFF48FB1),
                    tertiaryContainerL = Color(0xFFFFD0E0), onTertiaryContainerL = Color(0xFF5C0027),
                    tertiaryContainerD = Color(0xFF7C0037), onTertiaryContainerD = Color(0xFFFFD0E0),
                    bgL = Color(0xFFF7F5FA), bgD = Color(0xFF110F17),
                    svL = Color(0xFFE5DFEE), onSvL = Color(0xFF464254),
                    svD = Color(0xFF443F52), onSvD = Color(0xFFC9C4D6),
                    surfaceD = Color(0xFF1A1822),
                    onAccentD = Color(0xFF1D1233),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFF6A4FA3), containerL = Color(0xFFD9CCF5), onContainerL = Color(0xFF24134D),
                    primaryD = Color(0xFFB39DDB), containerD = Color(0xFF4A2F7E), onContainerD = Color(0xFFD9CCF5),
                    secondaryL = Color(0xFFF06292), secondaryD = Color(0xFFF48FB1),
                    tertiaryL = Color(0xFFAD1457), tertiaryD = Color(0xFFF48FB1),
                    tertiaryContainerL = Color(0xFFFFD0E0), onTertiaryContainerL = Color(0xFF5C0027),
                    tertiaryContainerD = Color(0xFF7C0037), onTertiaryContainerD = Color(0xFFFFD0E0),
                    bgL = Color(0xFFF7F5FA), bgD = Color(0xFF110F17),
                    svL = Color(0xFFE5DFEE), onSvL = Color(0xFF464254),
                    svD = Color(0xFF443F52), onSvD = Color(0xFFC9C4D6),
                    surfaceD = Color(0xFF1A1822),
                    onAccentD = Color(0xFF1D1233),
                ),
            ),
        ),
        AppTheme(
            id = "sunset",
            label = "Закат",
            preview = Color(0xFFE65100),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFFE65100), containerL = Color(0xFFFFDCC2), onContainerL = Color(0xFF5C2B00),
                    primaryD = Color(0xFFFFB74D), containerD = Color(0xFF8A3C00), onContainerD = Color(0xFFFFDCC2),
                    secondaryL = Color(0xFF43A047), secondaryD = Color(0xFF66BB6A),
                    tertiaryL = Color(0xFFF9A825), tertiaryD = Color(0xFFFFD740),
                    tertiaryContainerL = Color(0xFFFFECB3), onTertiaryContainerL = Color(0xFF4A3000),
                    tertiaryContainerD = Color(0xFF634A00), onTertiaryContainerD = Color(0xFFFFECB3),
                    bgL = Color(0xFFFAF6F0), bgD = Color(0xFF171107),
                    svL = Color(0xFFEBE3D9), onSvL = Color(0xFF4A453D),
                    svD = Color(0xFF4A4337), onSvD = Color(0xFFD0C8BC),
                    surfaceD = Color(0xFF241B0F),
                    onAccentD = Color(0xFF2E1600),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFFE65100), containerL = Color(0xFFFFDCC2), onContainerL = Color(0xFF5C2B00),
                    primaryD = Color(0xFFFFB74D), containerD = Color(0xFF8A3C00), onContainerD = Color(0xFFFFDCC2),
                    secondaryL = Color(0xFF43A047), secondaryD = Color(0xFF66BB6A),
                    tertiaryL = Color(0xFFF9A825), tertiaryD = Color(0xFFFFD740),
                    tertiaryContainerL = Color(0xFFFFECB3), onTertiaryContainerL = Color(0xFF4A3000),
                    tertiaryContainerD = Color(0xFF634A00), onTertiaryContainerD = Color(0xFFFFECB3),
                    bgL = Color(0xFFFAF6F0), bgD = Color(0xFF171107),
                    svL = Color(0xFFEBE3D9), onSvL = Color(0xFF4A453D),
                    svD = Color(0xFF4A4337), onSvD = Color(0xFFD0C8BC),
                    surfaceD = Color(0xFF241B0F),
                    onAccentD = Color(0xFF2E1600),
                ),
            ),
        ),
        AppTheme(
            id = "rose",
            label = "Роза",
            preview = Color(0xFFAD1457),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFFAD1457), containerL = Color(0xFFFFD0E0), onContainerL = Color(0xFF5C0027),
                    primaryD = Color(0xFFF48FB1), containerD = Color(0xFF7C0037), onContainerD = Color(0xFFFFD0E0),
                    secondaryL = Color(0xFF7E57C2), secondaryD = Color(0xFFB39DDB),
                    tertiaryL = Color(0xFF6A4FA3), tertiaryD = Color(0xFFB39DDB),
                    tertiaryContainerL = Color(0xFFD9CCF5), onTertiaryContainerL = Color(0xFF24134D),
                    tertiaryContainerD = Color(0xFF4A2F7E), onTertiaryContainerD = Color(0xFFD9CCF5),
                    bgL = Color(0xFFFAF4F6), bgD = Color(0xFF160E11),
                    svL = Color(0xFFE9DEE5), onSvL = Color(0xFF484248),
                    svD = Color(0xFF483F45), onSvD = Color(0xFFCBC3C9),
                    surfaceD = Color(0xFF221819),
                    onAccentD = Color(0xFF2E0A18),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFFAD1457), containerL = Color(0xFFFFD0E0), onContainerL = Color(0xFF5C0027),
                    primaryD = Color(0xFFF48FB1), containerD = Color(0xFF7C0037), onContainerD = Color(0xFFFFD0E0),
                    secondaryL = Color(0xFF7E57C2), secondaryD = Color(0xFFB39DDB),
                    tertiaryL = Color(0xFF6A4FA3), tertiaryD = Color(0xFFB39DDB),
                    tertiaryContainerL = Color(0xFFD9CCF5), onTertiaryContainerL = Color(0xFF24134D),
                    tertiaryContainerD = Color(0xFF4A2F7E), onTertiaryContainerD = Color(0xFFD9CCF5),
                    bgL = Color(0xFFFAF4F6), bgD = Color(0xFF160E11),
                    svL = Color(0xFFE9DEE5), onSvL = Color(0xFF484248),
                    svD = Color(0xFF483F45), onSvD = Color(0xFFCBC3C9),
                    surfaceD = Color(0xFF221819),
                    onAccentD = Color(0xFF2E0A18),
                ),
            ),
        ),
        AppTheme(
            id = "graphite",
            label = "Графит",
            preview = Color(0xFF37474F),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFF37474F), containerL = Color(0xFFCFD8DC), onContainerL = Color(0xFF0F1C22),
                    primaryD = Color(0xFF90A4AE), containerD = Color(0xFF26343C), onContainerD = Color(0xFFCFD8DC),
                    secondaryL = Color(0xFFFF7043), secondaryD = Color(0xFFFF8A65),
                    tertiaryL = Color(0xFF00897B), tertiaryD = Color(0xFF4DB6AC),
                    tertiaryContainerL = Color(0xFFB2DFDB), onTertiaryContainerL = Color(0xFF00332C),
                    tertiaryContainerD = Color(0xFF004A40), onTertiaryContainerD = Color(0xFFB2DFDB),
                    bgL = Color(0xFFF4F6F7), bgD = Color(0xFF0F1417),
                    svL = Color(0xFFE1E5E8), onSvL = Color(0xFF44474B),
                    svD = Color(0xFF43474B), onSvD = Color(0xFFC8CCD0),
                    surfaceD = Color(0xFF192124),
                    onAccentD = Color(0xFF101B20),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFF37474F), containerL = Color(0xFFCFD8DC), onContainerL = Color(0xFF0F1C22),
                    primaryD = Color(0xFF90A4AE), containerD = Color(0xFF26343C), onContainerD = Color(0xFFCFD8DC),
                    secondaryL = Color(0xFFFF7043), secondaryD = Color(0xFFFF8A65),
                    tertiaryL = Color(0xFF00897B), tertiaryD = Color(0xFF4DB6AC),
                    tertiaryContainerL = Color(0xFFB2DFDB), onTertiaryContainerL = Color(0xFF00332C),
                    tertiaryContainerD = Color(0xFF004A40), onTertiaryContainerD = Color(0xFFB2DFDB),
                    bgL = Color(0xFFF4F6F7), bgD = Color(0xFF0F1417),
                    svL = Color(0xFFE1E5E8), onSvL = Color(0xFF44474B),
                    svD = Color(0xFF43474B), onSvD = Color(0xFFC8CCD0),
                    surfaceD = Color(0xFF192124),
                    onAccentD = Color(0xFF101B20),
                ),
            ),
        ),
        AppTheme(
            id = "lime",
            label = "Лайм",
            preview = Color(0xFF558B2F),
            light = lightScheme(
                Palette(
                    primaryL = Color(0xFF558B2F), containerL = Color(0xFFDCEDC8), onContainerL = Color(0xFF1F3300),
                    primaryD = Color(0xFFAED581), containerD = Color(0xFF33511B), onContainerD = Color(0xFFDCEDC8),
                    secondaryL = Color(0xFF00897B), secondaryD = Color(0xFF4DB6AC),
                    tertiaryL = Color(0xFFEF6C00), tertiaryD = Color(0xFFFFB74D),
                    tertiaryContainerL = Color(0xFFFFDCC2), onTertiaryContainerL = Color(0xFF5C2B00),
                    tertiaryContainerD = Color(0xFF8A3C00), onTertiaryContainerD = Color(0xFFFFDCC2),
                    bgL = Color(0xFFF6F9F0), bgD = Color(0xFF11150A),
                    svL = Color(0xFFE3E8D7), onSvL = Color(0xFF464A3C),
                    svD = Color(0xFF454A38), onSvD = Color(0xFFC9CFC0),
                    surfaceD = Color(0xFF1A2011),
                    onAccentD = Color(0xFF1C2A08),
                ),
            ),
            dark = darkScheme(
                Palette(
                    primaryL = Color(0xFF558B2F), containerL = Color(0xFFDCEDC8), onContainerL = Color(0xFF1F3300),
                    primaryD = Color(0xFFAED581), containerD = Color(0xFF33511B), onContainerD = Color(0xFFDCEDC8),
                    secondaryL = Color(0xFF00897B), secondaryD = Color(0xFF4DB6AC),
                    tertiaryL = Color(0xFFEF6C00), tertiaryD = Color(0xFFFFB74D),
                    tertiaryContainerL = Color(0xFFFFDCC2), onTertiaryContainerL = Color(0xFF5C2B00),
                    tertiaryContainerD = Color(0xFF8A3C00), onTertiaryContainerD = Color(0xFFFFDCC2),
                    bgL = Color(0xFFF6F9F0), bgD = Color(0xFF11150A),
                    svL = Color(0xFFE3E8D7), onSvL = Color(0xFF464A3C),
                    svD = Color(0xFF454A38), onSvD = Color(0xFFC9CFC0),
                    surfaceD = Color(0xFF1A2011),
                    onAccentD = Color(0xFF1C2A08),
                ),
            ),
        ),
        // ─── 7 светлых (пастельных) тем ────────────────────────────────
        AppTheme(
            id = "mint",
            label = "Мята",
            preview = Color(0xFF2E7D6B),
            light = lightScheme(mintPalette),
            dark = darkScheme(mintPalette),
        ),
        AppTheme(
            id = "sky",
            label = "Небо",
            preview = Color(0xFF3178B5),
            light = lightScheme(skyPalette),
            dark = darkScheme(skyPalette),
        ),
        AppTheme(
            id = "lemon",
            label = "Лимонад",
            preview = Color(0xFF8D6E00),
            light = lightScheme(lemonPalette),
            dark = darkScheme(lemonPalette),
        ),
        AppTheme(
            id = "peach",
            label = "Персик",
            preview = Color(0xFFBF5B3B),
            light = lightScheme(peachPalette),
            dark = darkScheme(peachPalette),
        ),
        AppTheme(
            id = "vanilla",
            label = "Ваниль",
            preview = Color(0xFF8D5B34),
            light = lightScheme(vanillaPalette),
            dark = darkScheme(vanillaPalette),
        ),
        AppTheme(
            id = "sakura",
            label = "Сакура",
            preview = Color(0xFFB0486E),
            light = lightScheme(sakuraPalette),
            dark = darkScheme(sakuraPalette),
        ),
        AppTheme(
            id = "sage",
            label = "Шалфей",
            preview = Color(0xFF5F7A52),
            light = lightScheme(sagePalette),
            dark = darkScheme(sagePalette),
        ),
    )

    fun byId(id: String): AppTheme = all.firstOrNull { it.id == id } ?: all.first()
}

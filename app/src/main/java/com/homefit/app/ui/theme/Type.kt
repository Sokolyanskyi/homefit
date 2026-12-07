package com.homefit.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.homefit.app.R

/**
 * Спортивный шрифт для заголовков и цифр табло — Montserrat (OFL),
 * статические файлы по весам (вариативный файл на части устройств
 * рендерится одним дефолтным весом).
 */
val FitFontFamily: FontFamily = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
    Font(R.font.montserrat_extrabold, FontWeight.ExtraBold),
)

/** Типографическая шкала: крупные стили — Montserrat, тело — дефолт. */
fun fitTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FitFontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = FitFontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = FitFontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = FitFontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = FitFontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = FitFontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = FitFontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = FitFontFamily),
    )
}

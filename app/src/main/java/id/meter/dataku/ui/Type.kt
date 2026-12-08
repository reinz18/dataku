package id.meter.dataku.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import id.meter.dataku.R

val GoogleSansFlex = FontFamily(
    Font(R.font.gsf_light, FontWeight.Light),
    Font(R.font.gsf_regular, FontWeight.Normal),
    Font(R.font.gsf_medium, FontWeight.Medium),
    Font(R.font.gsf_semibold, FontWeight.SemiBold),
    Font(R.font.gsf_bold, FontWeight.Bold),
    Font(R.font.gsf_extrabold, FontWeight.ExtraBold)
)

private val base = Typography()

val DwTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = GoogleSansFlex),
    displayMedium = base.displayMedium.copy(fontFamily = GoogleSansFlex),
    displaySmall = base.displaySmall.copy(fontFamily = GoogleSansFlex),
    headlineLarge = base.headlineLarge.copy(fontFamily = GoogleSansFlex),
    headlineMedium = base.headlineMedium.copy(fontFamily = GoogleSansFlex),
    headlineSmall = base.headlineSmall.copy(fontFamily = GoogleSansFlex),
    titleLarge = base.titleLarge.copy(fontFamily = GoogleSansFlex),
    titleMedium = base.titleMedium.copy(fontFamily = GoogleSansFlex),
    titleSmall = base.titleSmall.copy(fontFamily = GoogleSansFlex),
    bodyLarge = base.bodyLarge.copy(fontFamily = GoogleSansFlex),
    bodyMedium = base.bodyMedium.copy(fontFamily = GoogleSansFlex),
    bodySmall = base.bodySmall.copy(fontFamily = GoogleSansFlex),
    labelLarge = base.labelLarge.copy(fontFamily = GoogleSansFlex),
    labelMedium = base.labelMedium.copy(fontFamily = GoogleSansFlex),
    labelSmall = base.labelSmall.copy(fontFamily = GoogleSansFlex)
)

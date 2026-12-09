package id.meter.dataku.ui

import androidx.compose.material3.ProvideTextStyle
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// DATAKU 1.0.5: Expressive-inspired palette; existing Material 3 APIs.
private val LightScheme = lightColorScheme(
    primary = Color(0xFF164A9E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E8FA),
    onPrimaryContainer = Color(0xFF102F63),
    secondary = Color(0xFF4F6285),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7FA),
    onSecondaryContainer = Color(0xFF14284B),
    tertiary = Color(0xFF1E3A8A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE3FF),
    onTertiaryContainer = Color(0xFF0A1A4D),
    background = Color(0xFFF3F4FA),
    onBackground = Color(0xFF191C23),
    surface = Color(0xFFF3F4FA),
    onSurface = Color(0xFF191C23),
    surfaceVariant = Color(0xFFE0E8FA),
    onSurfaceVariant = Color(0xFF626978),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8FC),
    surfaceContainer = Color(0xFFECEEF6),
    surfaceContainerHigh = Color(0xFFE0E8FA),
    surfaceContainerHighest = Color(0xFFD8DEEB),
    outline = Color(0xFF8393AE),
    outlineVariant = Color(0xFFDADDE8),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFAEC6FF),
    onPrimary = Color(0xFF102F63),
    primaryContainer = Color(0xFF1C4585),
    onPrimaryContainer = Color(0xFFE0E8FA),
    secondary = Color(0xFFB8C7E4),
    onSecondary = Color(0xFF22324F),
    secondaryContainer = Color(0xFF34425D),
    onSecondaryContainer = Color(0xFFDCE7FA),
    tertiary = Color(0xFFB7C4FF),
    onTertiary = Color(0xFF0A2070),
    tertiaryContainer = Color(0xFF2A3F8F),
    onTertiaryContainer = Color(0xFFDDE3FF),
    background = Color(0xFF15171D),
    onBackground = Color(0xFFE6E8EF),
    surface = Color(0xFF15171D),
    onSurface = Color(0xFFE6E8EF),
    surfaceVariant = Color(0xFF454A58),
    onSurfaceVariant = Color(0xFFBFC6D5),
    surfaceContainerLowest = Color(0xFF22252E),
    surfaceContainerLow = Color(0xFF22252E),
    surfaceContainer = Color(0xFF292C36),
    surfaceContainerHigh = Color(0xFF34425D),
    surfaceContainerHighest = Color(0xFF3B4354),
    outline = Color(0xFF8B96AB),
    outlineVariant = Color(0xFF454A58),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/** Sudut membulat besar di seluruh komponen Material. */
private val DwShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/** Warna semantik untuk status (aman/waspada/bahaya). */
object Dw {
    val Green = Color(0xFF2DB87A)
    val Amber = Color(0xFFFFA726)
    val Orange = Color(0xFFFF7043)
    val Red = Color(0xFFEF5350)
    val Purple = Color(0xFF8E6CE8)
}

/** [themeMode]: "SYSTEM", "LIGHT", atau "DARK". [useDynamic]: warna mengikuti wallpaper (Android 12+). */
@Composable
fun DataWatcherTheme(
    themeMode: String = "SYSTEM",
    useDynamic: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    val scheme = when {
        useDynamic && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> DarkScheme
        else -> LightScheme
    }
    MaterialTheme(colorScheme = scheme, typography = DwTypography, shapes = DwShapes) {
        ProvideTextStyle(DwTypography.bodyLarge, content)
    }
}

/** Satu warna latar polos. */
@Composable
fun DwBackground(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
}

package id.meter.dataku.ui

import androidx.compose.material3.ProvideTextStyle
import android.os.Build
import androidx.compose.foundation.Canvas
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

// Palet Material 3 bernuansa biru lembut (mengacu pada desain referensi): latar biru sangat muda, kartu putih.
private val LightScheme = lightColorScheme(
    primary = Color(0xFF2B6AD9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FF),
    onPrimaryContainer = Color(0xFF0B2A66),
    secondary = Color(0xFF4F6285),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7FA),
    onSecondaryContainer = Color(0xFF14284B),
    tertiary = Color(0xFF1E3A8A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE3FF),
    onTertiaryContainer = Color(0xFF0A1A4D),
    background = Color(0xFFEEF4FF),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFEEF4FF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFDDE5F3),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = Color(0xFFE9F0FD),
    surfaceContainerHigh = Color(0xFFE1EAFA),
    surfaceContainerHighest = Color(0xFFD9E4F7),
    outline = Color(0xFF8393AE),
    outlineVariant = Color(0xFFD0DAEA),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF002F65),
    primaryContainer = Color(0xFF1C4585),
    onPrimaryContainer = Color(0xFFD8E6FF),
    secondary = Color(0xFFB8C7E4),
    onSecondary = Color(0xFF22324F),
    secondaryContainer = Color(0xFF2D3F5E),
    onSecondaryContainer = Color(0xFFDCE7FA),
    tertiary = Color(0xFFB7C4FF),
    onTertiary = Color(0xFF0A2070),
    tertiaryContainer = Color(0xFF2A3F8F),
    onTertiaryContainer = Color(0xFFDDE3FF),
    background = Color(0xFF0E1522),
    onBackground = Color(0xFFE2E8F5),
    surface = Color(0xFF0E1522),
    onSurface = Color(0xFFE2E8F5),
    surfaceVariant = Color(0xFF3B4659),
    onSurfaceVariant = Color(0xFFBFC9DB),
    surfaceContainerLowest = Color(0xFF0A101B),
    surfaceContainerLow = Color(0xFF151D2C),
    surfaceContainer = Color(0xFF192234),
    surfaceContainerHigh = Color(0xFF232D40),
    surfaceContainerHighest = Color(0xFF2E394D),
    outline = Color(0xFF8B96AB),
    outlineVariant = Color(0xFF3B4659),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/** Sudut membulat besar di seluruh komponen Material. */
private val DwShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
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

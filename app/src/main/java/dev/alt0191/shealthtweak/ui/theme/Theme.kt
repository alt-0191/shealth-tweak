package dev.alt0191.shealthtweak.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.alt0191.shealthtweak.SettingsPrefs

private val FallbackLight = lightColorScheme(
    primary = Color(0xFF00696D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF6FF6FA),
    onPrimaryContainer = Color(0xFF00393B),
    secondary = Color(0xFF4A6267),
    secondaryContainer = Color(0xFFCCE8ED),
    tertiary = Color(0xFF7A4E2E),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF2FBFB),
    surface = Color(0xFFF2FBFB),
    onSurfaceVariant = Color(0xFF3F494A),
    outlineVariant = Color(0xFFBEC8CA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFECF8F8),
    surfaceContainer = Color(0xFFE6F2F2),
    surfaceContainerHigh = Color(0xFFDCE8E8),
)

private val FallbackDark = darkColorScheme(
    primary = Color(0xFF4CD9DE),
    onPrimary = Color(0xFF003739),
    primaryContainer = Color(0xFF004F52),
    onPrimaryContainer = Color(0xFF6FF6FA),
    secondary = Color(0xFFB0CCD2),
    secondaryContainer = Color(0xFF324B50),
    tertiary = Color(0xFFE7B48D),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF091819),
    surface = Color(0xFF091819),
    onSurfaceVariant = Color(0xFFBEC8CA),
    outlineVariant = Color(0xFF3F494A),
    surfaceContainerLowest = Color(0xFF041011),
    surfaceContainerLow = Color(0xFF0E1D1E),
    surfaceContainer = Color(0xFF132223),
    surfaceContainerHigh = Color(0xFF1E2A2B),
)

private val AppShapes = Shapes(
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun AppTheme(
    dark: Boolean = when (SettingsPrefs.darkMode) {
        SettingsPrefs.DARK_LIGHT -> false
        SettingsPrefs.DARK_DARK -> true
        else -> isSystemInDarkTheme()
    },
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) {
        FallbackDark
    } else {
        FallbackLight
    }
    MaterialTheme(colorScheme = colors, shapes = AppShapes, content = content)
}

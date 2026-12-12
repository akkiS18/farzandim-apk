package uz.farzandim.teacher.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

// ── Design System v2 Radius & Shape Tokens ("00-2 Burchaklar") ──
val RadiusXs = 4.dp
val RadiusSm = 8.dp
val RadiusMd = 12.dp
val RadiusLg = 16.dp
val RadiusXl = 24.dp

val ShapeSharp = RoundedCornerShape(0.dp)
val ShapeXs = RoundedCornerShape(RadiusXs)
val ShapeSm = RoundedCornerShape(RadiusSm)
val ShapeMd = RoundedCornerShape(RadiusMd)
val ShapeLg = RoundedCornerShape(RadiusLg)
val ShapeSheet = RoundedCornerShape(topStart = RadiusXl, topEnd = RadiusXl)
val ShapeDialog = RoundedCornerShape(RadiusXl)
val ShapePill = RoundedCornerShape(999.dp)

private val LightColorScheme = lightColorScheme(
    primary = HarvardCrimson,
    onPrimary = CardBackground,
    primaryContainer = HarvardCrimsonLight,
    onPrimaryContainer = HarvardCrimsonDark,
    secondary = OxfordSlate,
    onSecondary = CardBackground,
    secondaryContainer = OxfordSlateLight,
    onSecondaryContainer = OxfordSlateDark,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardBackground,
    onSurface = TextPrimary,
    outline = BorderLight,
    outlineVariant = BorderMedium
)

@Composable
fun FarzandimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = LightColorScheme // Harvard Editorial light theme matching web /teacher
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.White.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

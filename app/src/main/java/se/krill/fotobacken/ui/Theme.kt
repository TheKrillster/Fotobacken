package se.krill.fotobacken.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import se.krill.fotobacken.R

/** Outfit (OFL): 600 till det stora, 400 till det lilla. */
val Outfit = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_semibold, FontWeight.Bold),
)

/** Familjens färger. Botten och text är alltid desamma – temat byter bara accenten. */
@Immutable
data class FotoColors(
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val empty: Color,
    val accent: Color,
    val dark: Boolean,
)

val LocalFoto = staticCompositionLocalOf {
    FotoColors(Color(0xFFECE7DA), Color(0xFF171412), Color(0xFF6B6458), Color(0x24171412), Color(0xFFE0DACB), Color(0xFF0F6B6A), false)
}

/** Ett färgtema = en accentfärg för dag och natt. Id:n är de som redan sparas i appen. */
data class AppTheme(val id: String, val name: String, val day: Color?, val night: Color?)

val appThemes: List<AppTheme> = listOf(
    AppTheme("petrol", "Petrol", Color(0xFF0F6B6A), Color(0xFF45BDB5)),
    AppTheme("barnsten", "Bärnsten", Color(0xFFA8670F), Color(0xFFE39B3B)),
    AppTheme("hav", "Hav", Color(0xFF2F6F9F), Color(0xFF6AA8D8)),
    AppTheme("skog", "Skog", Color(0xFF3F7A4E), Color(0xFF74B585)),
    AppTheme("lavendel", "Lavendel", Color(0xFF6C5BA8), Color(0xFFA797E6)),
    AppTheme("hallon", "Hallon", Color(0xFFB23A62), Color(0xFFEC7598)),
    // Svartvit: ingen färg alls, accenten blir textfärgen.
    AppTheme("natt", "Svartvit", null, null),
)

fun themeById(id: String): AppTheme = appThemes.firstOrNull { it.id == id } ?: appThemes.first()

fun fotoColors(themeId: String, dark: Boolean): FotoColors {
    val t = themeById(themeId)
    return if (dark) {
        val ink = Color(0xFFF1EBDE)
        FotoColors(Color(0xFF0B0A09), ink, Color(0xFF928A7D), Color(0x29F1EBDE), Color(0xFF1A1816), t.night ?: ink, true)
    } else {
        val ink = Color(0xFF171412)
        FotoColors(Color(0xFFECE7DA), ink, Color(0xFF6B6458), Color(0x24171412), Color(0xFFE0DACB), t.day ?: ink, false)
    }
}

/** Avgör om appen ska vara mörk utifrån valt läge. */
@Composable
fun useDarkMode(mode: String): Boolean = when (mode) {
    "ljust" -> false
    "morkt" -> true
    else -> isSystemInDarkTheme()
}

private fun typography(): Typography {
    val t = Typography()
    fun TextStyle.o() = copy(fontFamily = Outfit, fontWeight = if ((fontWeight?.weight ?: 400) >= 600) FontWeight.SemiBold else FontWeight.Normal)
    return Typography(
        displayLarge = t.displayLarge.o(), displayMedium = t.displayMedium.o(), displaySmall = t.displaySmall.o(),
        headlineLarge = t.headlineLarge.o(), headlineMedium = t.headlineMedium.o(), headlineSmall = t.headlineSmall.o(),
        titleLarge = t.titleLarge.o(), titleMedium = t.titleMedium.o(), titleSmall = t.titleSmall.o(),
        bodyLarge = t.bodyLarge.o(), bodyMedium = t.bodyMedium.o(), bodySmall = t.bodySmall.o(),
        labelLarge = t.labelLarge.o(), labelMedium = t.labelMedium.o(), labelSmall = t.labelSmall.o(),
    )
}

private val square = RoundedCornerShape(0.dp)
private val squareShapes = Shapes(square, square, square, square, square)

@Composable
fun FotobackenTheme(themeId: String, dark: Boolean, content: @Composable () -> Unit) {
    val c = fotoColors(themeId, dark)
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.paper, primaryContainer = c.paper, onPrimaryContainer = c.ink,
            secondary = c.accent, onSecondary = c.paper, secondaryContainer = c.empty, onSecondaryContainer = c.ink,
            background = c.paper, onBackground = c.ink, surface = c.paper, onSurface = c.ink,
            surfaceVariant = c.empty, onSurfaceVariant = c.muted,
            surfaceContainerLowest = c.paper, surfaceContainerLow = c.paper, surfaceContainer = c.paper,
            surfaceContainerHigh = c.paper, surfaceContainerHighest = c.empty,
            inverseSurface = c.ink, inverseOnSurface = c.paper, inversePrimary = c.accent,
            outline = c.muted, outlineVariant = c.line,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.paper, primaryContainer = c.paper, onPrimaryContainer = c.ink,
            secondary = c.accent, onSecondary = c.paper, secondaryContainer = c.empty, onSecondaryContainer = c.ink,
            background = c.paper, onBackground = c.ink, surface = c.paper, onSurface = c.ink,
            surfaceVariant = c.empty, onSurfaceVariant = c.muted,
            surfaceContainerLowest = c.paper, surfaceContainerLow = c.paper, surfaceContainer = c.paper,
            surfaceContainerHigh = c.paper, surfaceContainerHighest = c.empty,
            inverseSurface = c.ink, inverseOnSurface = c.paper, inversePrimary = c.accent,
            outline = c.muted, outlineVariant = c.line,
        )
    }
    CompositionLocalProvider(LocalFoto provides c) {
        MaterialTheme(colorScheme = scheme, typography = typography(), shapes = squareShapes, content = content)
    }
}

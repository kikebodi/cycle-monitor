package com.kikebodi.cyclemonitor.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kikebodi.cyclemonitor.domain.cycle.CyclePhase

// ---- Phase colours ------------------------------------------------------------------------

/** [fill] paints rings, strips and dots. [content] is readable text on the page background. */
@Immutable
data class PhaseStyle(val fill: Color, val tint: Color, val content: Color)

@Immutable
data class PhasePalette(
    val menstruation: PhaseStyle,
    val follicular: PhaseStyle,
    val fertile: PhaseStyle,
    val ovulation: PhaseStyle,
    val luteal: PhaseStyle,
    val overdue: PhaseStyle,
) {
    fun of(phase: CyclePhase): PhaseStyle = when (phase) {
        CyclePhase.MENSTRUATION -> menstruation
        CyclePhase.FOLLICULAR -> follicular
        CyclePhase.FERTILE -> fertile
        CyclePhase.OVULATION -> ovulation
        CyclePhase.LUTEAL -> luteal
        CyclePhase.OVERDUE -> overdue
    }
}

private val Coral = Color(0xFFF2998D)
private val Lavender = Color(0xFFC6B8EC)
private val SoftGreen = Color(0xFFAEDDBB)
private val StrongGreen = Color(0xFF3BA36A)
private val Amber = Color(0xFFF3C278)
private val Stone = Color(0xFFCBC3BD)

private val LightPhases = PhasePalette(
    menstruation = PhaseStyle(Coral, Color(0xFFFCE7E3), Color(0xFFB04A3E)),
    follicular = PhaseStyle(Lavender, Color(0xFFEFEAFB), Color(0xFF6650A8)),
    fertile = PhaseStyle(SoftGreen, Color(0xFFE5F4E9), Color(0xFF2D7A4C)),
    ovulation = PhaseStyle(StrongGreen, Color(0xFFD6EFDF), Color(0xFF1E6B40)),
    luteal = PhaseStyle(Amber, Color(0xFFFCF0DC), Color(0xFF94620F)),
    overdue = PhaseStyle(Stone, Color(0xFFF0ECE9), Color(0xFF6F6761)),
)

private val DarkPhases = PhasePalette(
    menstruation = PhaseStyle(Coral, Color(0xFF3D2522), Color(0xFFF7B3A9)),
    follicular = PhaseStyle(Lavender, Color(0xFF2D2840), Color(0xFFD5CAF5)),
    fertile = PhaseStyle(SoftGreen, Color(0xFF1F3327), Color(0xFFBDE6C8)),
    ovulation = PhaseStyle(StrongGreen, Color(0xFF173A26), Color(0xFF7BD3A0)),
    luteal = PhaseStyle(Amber, Color(0xFF3A2E1A), Color(0xFFF6D29A)),
    overdue = PhaseStyle(Color(0xFF8E8680), Color(0xFF2E2B29), Color(0xFFCFC7C1)),
)

val LocalPhasePalette = staticCompositionLocalOf { LightPhases }

// ---- Material scheme ------------------------------------------------------------------------

private val LightScheme = lightColorScheme(
    primary = Color(0xFF2E2730),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF1ECEF),
    onPrimaryContainer = Color(0xFF2E2730),
    secondary = Color(0xFF8A7F86),
    background = Color(0xFFF7F4F1),
    onBackground = Color(0xFF231F1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF231F1F),
    surfaceVariant = Color(0xFFF1EDE9),
    onSurfaceVariant = Color(0xFF7D746F),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    outline = Color(0xFFD9D2CC),
    outlineVariant = Color(0xFFEAE5E0),
    error = Color(0xFFB3261E),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFF3ECF0),
    onPrimary = Color(0xFF231E24),
    primaryContainer = Color(0xFF3A333B),
    onPrimaryContainer = Color(0xFFF3ECF0),
    secondary = Color(0xFFB3A9AF),
    background = Color(0xFF141213),
    onBackground = Color(0xFFEDE7E3),
    surface = Color(0xFF1E1B1D),
    onSurface = Color(0xFFEDE7E3),
    surfaceVariant = Color(0xFF2A2628),
    onSurfaceVariant = Color(0xFFA9A09B),
    surfaceContainerHigh = Color(0xFF262224),
    surfaceContainerHighest = Color(0xFF2C282A),
    outline = Color(0xFF4A4446),
    outlineVariant = Color(0xFF332F31),
)

// ---- Type -------------------------------------------------------------------------------

private val Editorial = FontFamily.Serif

private val AppTypography = Typography().run {
    copy(
        displayMedium = displayMedium.copy(fontFamily = Editorial, fontSize = 44.sp, lineHeight = 50.sp),
        headlineLarge = headlineLarge.copy(fontFamily = Editorial, fontSize = 34.sp, lineHeight = 40.sp),
        headlineMedium = headlineMedium.copy(fontFamily = Editorial, fontSize = 28.sp),
        headlineSmall = headlineSmall.copy(fontFamily = Editorial),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.2.sp,
        ),
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CycleMonitorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalPhasePalette provides if (darkTheme) DarkPhases else LightPhases) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

package com.kikebodi.cyclemonitor.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kikebodi.cyclemonitor.domain.cycle.CyclePhase
import com.kikebodi.cyclemonitor.domain.cycle.CycleTimeline
import com.kikebodi.cyclemonitor.presentation.theme.LocalPhasePalette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The cycle as a ring of day segments, coloured by phase. Days already lived are solid,
 * days ahead are faded, and today carries a marker. [dayOfCycle] null draws an empty ring.
 */
@Composable
fun CycleRing(
    cycleLength: Int,
    dayOfCycle: Int?,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 26.dp,
    showMarker: Boolean = true,
    center: @Composable () -> Unit = {},
) {
    val palette = LocalPhasePalette.current
    val timeline = remember(cycleLength) { CycleTimeline(cycleLength) }
    val emptyColor = MaterialTheme.colorScheme.outlineVariant
    val markerFill = MaterialTheme.colorScheme.surface
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(cycleLength, dayOfCycle) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = strokeWidth.toPx()
            val diameter = min(size.width, size.height) - stroke * 1.6f
            val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
            val arcSize = Size(diameter, diameter)
            val perDay = 360f / cycleLength
            val gap = min(1.6f, perDay * 0.18f)
            val visibleDays = (reveal.value * cycleLength).toInt().coerceAtLeast(if (reveal.value > 0f) 1 else 0)

            for (day in 1..cycleLength) {
                val color = when {
                    dayOfCycle == null -> emptyColor
                    day > visibleDays -> palette.of(timeline.phaseOf(day)).fill.copy(alpha = 0.18f)
                    day <= dayOfCycle -> palette.of(timeline.phaseOf(day)).fill
                    else -> palette.of(timeline.phaseOf(day)).fill.copy(alpha = 0.38f)
                }
                drawArc(
                    color = color,
                    startAngle = -90f + (day - 1) * perDay + gap / 2,
                    sweepAngle = perDay - gap,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
            }

            if (showMarker && dayOfCycle != null && reveal.value > 0.98f) {
                val markerDay = dayOfCycle.coerceAtMost(cycleLength)
                val angle = Math.toRadians((-90f + (markerDay - 0.5f) * perDay).toDouble())
                val radius = diameter / 2
                val c = Offset(
                    x = size.width / 2 + (radius * cos(angle)).toFloat(),
                    y = size.height / 2 + (radius * sin(angle)).toFloat(),
                )
                val phaseColor = palette.of(timeline.phaseOf(dayOfCycle)).fill
                drawCircle(Color.Black.copy(alpha = 0.10f), radius = stroke * 0.78f, center = c + Offset(0f, 3f))
                drawCircle(markerFill, radius = stroke * 0.74f, center = c)
                drawCircle(phaseColor, radius = stroke * 0.44f, center = c)
            }
        }
        center()
    }
}

/** Compact horizontal version of the cycle for dashboard cards. */
@Composable
fun CycleStrip(
    cycleLength: Int,
    dayOfCycle: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhasePalette.current
    val runs = remember(cycleLength) { CycleTimeline(cycleLength).phaseRuns() }
    val timeline = remember(cycleLength) { CycleTimeline(cycleLength) }
    val markerFill = MaterialTheme.colorScheme.surface

    Canvas(modifier.fillMaxWidth().height(16.dp)) {
        val barHeight = 7.dp.toPx()
        val gap = 3.dp.toPx()
        val top = (size.height - barHeight) / 2
        val usable = size.width - gap * (runs.size - 1)
        var x = 0f
        runs.forEach { (phase, days) ->
            val width = usable * days.count() / cycleLength
            val lived = days.first <= dayOfCycle
            drawRoundRect(
                color = palette.of(phase).fill.copy(alpha = if (lived) 1f else 0.4f),
                topLeft = Offset(x, top),
                size = Size(width, barHeight),
                cornerRadius = CornerRadius(barHeight / 2),
            )
            x += width + gap
        }

        val fraction = ((dayOfCycle.coerceAtMost(cycleLength) - 0.5f) / cycleLength)
        val markerX = (size.width * fraction).coerceIn(size.height / 2, size.width - size.height / 2)
        val c = Offset(markerX, size.height / 2)
        drawCircle(Color.Black.copy(alpha = 0.12f), radius = size.height / 2, center = c + Offset(0f, 1.5f))
        drawCircle(markerFill, radius = size.height / 2, center = c)
        drawCircle(palette.of(timeline.phaseOf(dayOfCycle)).fill, radius = size.height / 2 - 3.dp.toPx(), center = c)
    }
}

@Composable
fun PhaseDot(phase: CyclePhase, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(LocalPhasePalette.current.of(phase).fill),
    )
}

/** Pill with a coloured dot and the phase name. */
@Composable
fun PhaseChip(phase: CyclePhase, modifier: Modifier = Modifier, text: String? = null) {
    val style = LocalPhasePalette.current.of(phase)
    Row(
        modifier
            .clip(CircleShape)
            .background(style.tint)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PhaseDot(phase, size = 7.dp)
        Text(
            text = text ?: stringResource(phase.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.content,
        )
    }
}

/** Small key of the phase colours. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhaseLegend(modifier: Modifier = Modifier) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(
            CyclePhase.MENSTRUATION,
            CyclePhase.FOLLICULAR,
            CyclePhase.FERTILE,
            CyclePhase.OVULATION,
            CyclePhase.LUTEAL,
        ).forEach { phase ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                PhaseDot(phase, size = 7.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    stringResource(phase.labelRes()),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = MaterialTheme.typography.labelMedium.letterSpacing),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

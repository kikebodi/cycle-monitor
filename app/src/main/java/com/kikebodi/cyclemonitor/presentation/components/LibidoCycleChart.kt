package com.kikebodi.cyclemonitor.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kikebodi.cyclemonitor.R
import com.kikebodi.cyclemonitor.domain.cycle.CycleIndicators
import com.kikebodi.cyclemonitor.domain.cycle.CycleTimeline
import com.kikebodi.cyclemonitor.presentation.theme.LocalPhasePalette
import com.kikebodi.cyclemonitor.presentation.theme.ScoreColors

/**
 * The cycle drawn left to right: the hormonal libido index (0–100) as a curve, over a strip
 * of phase colours on the same day scale. Days lived are solid, days ahead faded, and today
 * is marked on both. [detailed] adds today's value and day labels.
 */
@Composable
fun LibidoCycleChart(
    cycleLength: Int,
    dayOfCycle: Int,
    modifier: Modifier = Modifier,
    curveHeight: Dp = 28.dp,
    detailed: Boolean = false,
) {
    val palette = LocalPhasePalette.current
    val timeline = remember(cycleLength) { CycleTimeline(cycleLength) }
    val runs = remember(cycleLength) { timeline.phaseRuns() }
    val scores = remember(cycleLength) { (1..cycleLength).map { CycleIndicators.libidoIndex(timeline, it) } }
    val today = dayOfCycle.coerceIn(1, cycleLength)

    val markerFill = MaterialTheme.colorScheme.surface
    val guide = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = guide, letterSpacing = 0.sp)
    val valueStyle = MaterialTheme.typography.labelLarge.copy(color = ScoreColors.Libido, fontWeight = FontWeight.SemiBold)
    val ovulationLabel = stringResource(R.string.chart_ovulation_day, timeline.ovulationDay)
    val description = stringResource(
        R.string.libido_chart_description,
        scores[today - 1],
        scores.indexOf(scores.max()) + 1,
    )

    val reveal = remember { Animatable(0f) }
    LaunchedEffect(cycleLength, today) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing))
    }

    val headroom = if (detailed) 30.dp else 6.dp
    val stripBlock = 16.dp
    val labelBlock = if (detailed) 20.dp else 0.dp

    Canvas(
        modifier
            .fillMaxWidth()
            .height(headroom + curveHeight + 6.dp + stripBlock + labelBlock)
            .semantics { contentDescription = description },
    ) {
        val width = size.width
        val dayWidth = width / cycleLength
        fun xOf(day: Int) = (day - 0.5f) * dayWidth
        val curveTop = headroom.toPx()
        val baseY = curveTop + curveHeight.toPx()
        fun yOf(level: Double) = baseY - curveHeight.toPx() * (level / 100.0).toFloat()
        fun yOf(score: Int) = yOf(score.toDouble())

        // Curve: the continuous model sampled across the full width, so it has no steps.
        val samples = (width / 2.dp.toPx()).toInt().coerceAtLeast(cycleLength * 4)
        val line = Path().apply {
            for (i in 0..samples) {
                val x = width * i / samples
                val y = yOf(CycleIndicators.libidoLevel(timeline, (x / dayWidth + 0.5f).toDouble()))
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(width, baseY)
            lineTo(0f, baseY)
            close()
        }
        val libido = ScoreColors.Libido
        val todayX = xOf(today)
        val livedRight = todayX * reveal.value

        drawPath(area, Brush.verticalGradient(listOf(libido.copy(alpha = 0.10f), Color.Transparent), curveTop, baseY))
        drawPath(line, libido.copy(alpha = 0.35f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
        clipRect(right = livedRight) {
            drawPath(area, Brush.verticalGradient(listOf(libido.copy(alpha = 0.38f), libido.copy(alpha = 0.02f)), curveTop, baseY))
            drawPath(line, libido, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        }

        // Phase strip on the same day scale as the curve.
        val stripTop = baseY + 6.dp.toPx()
        val barHeight = 7.dp.toPx()
        val barY = stripTop + (stripBlock.toPx() - barHeight) / 2
        val gap = 3.dp.toPx()
        runs.forEach { (phase, days) ->
            val left = (days.first - 1) * dayWidth + gap / 2
            val right = days.last * dayWidth - gap / 2
            drawRoundRect(
                color = palette.of(phase).fill.copy(alpha = if (days.first <= today) 1f else 0.4f),
                topLeft = Offset(left, barY),
                size = Size((right - left).coerceAtLeast(barHeight), barHeight),
                cornerRadius = CornerRadius(barHeight / 2),
            )
        }

        if (reveal.value < 0.98f) return@Canvas

        // Today: dashed guide from the curve to the strip, a dot on each.
        val todayY = yOf(scores[today - 1])
        val markerRadius = stripBlock.toPx() / 2
        val stripMarker = Offset(todayX.coerceIn(markerRadius, width - markerRadius), stripTop + markerRadius)
        drawLine(
            color = guide.copy(alpha = 0.35f),
            start = Offset(todayX, todayY),
            end = Offset(todayX, stripMarker.y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
        )
        drawCircle(Color.Black.copy(alpha = 0.12f), markerRadius, stripMarker + Offset(0f, 1.5f))
        drawCircle(markerFill, markerRadius, stripMarker)
        drawCircle(palette.of(timeline.phaseOf(today)).fill, markerRadius - 3.dp.toPx(), stripMarker)
        drawCircle(markerFill, 5.dp.toPx(), Offset(todayX, todayY))
        drawCircle(libido, 3.5.dp.toPx(), Offset(todayX, todayY))

        if (detailed) {
            val value = textMeasurer.measure(scores[today - 1].toString(), valueStyle)
            drawText(
                value,
                topLeft = Offset(
                    (todayX - value.size.width / 2).coerceIn(0f, width - value.size.width),
                    todayY - 8.dp.toPx() - value.size.height,
                ),
            )
            val labelsTop = stripTop + stripBlock.toPx() + 3.dp.toPx()
            drawDayLabel("1", xOf(1), labelsTop, labelStyle, textMeasurer, width, alignStart = true)
            drawDayLabel(ovulationLabel, xOf(timeline.ovulationDay), labelsTop, labelStyle, textMeasurer, width)
            drawDayLabel(cycleLength.toString(), xOf(cycleLength), labelsTop, labelStyle, textMeasurer, width, alignEnd = true)
        }
    }
}

private fun DrawScope.drawDayLabel(
    text: String,
    centerX: Float,
    top: Float,
    style: TextStyle,
    measurer: androidx.compose.ui.text.TextMeasurer,
    width: Float,
    alignStart: Boolean = false,
    alignEnd: Boolean = false,
) {
    val layout = measurer.measure(text, style)
    val x = when {
        alignStart -> 0f
        alignEnd -> width - layout.size.width
        else -> (centerX - layout.size.width / 2).coerceIn(0f, width - layout.size.width)
    }
    drawText(layout, topLeft = Offset(x, top))
}

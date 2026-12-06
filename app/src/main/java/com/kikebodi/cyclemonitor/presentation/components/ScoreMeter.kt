package com.kikebodi.cyclemonitor.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kikebodi.cyclemonitor.R
import com.kikebodi.cyclemonitor.domain.cycle.CycleEstimate
import kotlin.math.roundToInt

/** A 0–100 score: label, number and a thin bar. */
@Composable
fun ScoreMeter(
    label: String,
    score: Int,
    color: Color,
    modifier: Modifier = Modifier,
    caption: String? = null,
    large: Boolean = false,
) {
    val fraction by animateFloatAsState(score / 100f, tween(700), label = "score")
    Column(modifier) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
            Text(
                score.toString(),
                style = if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
                fontWeight = if (large) FontWeight.Normal else FontWeight.SemiBold,
            )
            Text(
                stringResource(R.string.score_out_of),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, bottom = if (large) 4.dp else 1.dp),
            )
        }
        Box(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(if (large) 8.dp else 5.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color),
            )
        }
        if (caption != null) {
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
fun scoreLevel(score: Int): String = stringResource(
    when {
        score >= 70 -> R.string.level_high
        score >= 40 -> R.string.level_moderate
        else -> R.string.level_low
    },
)

/** Why the confidence is what it is, e.g. "3 recorded cycles · varies ±2 days". */
@Composable
fun confidenceReasons(estimate: CycleEstimate): String {
    val length = estimate.cycleLength
    val parts = mutableListOf(
        if (length.measuredCycles == 0) {
            stringResource(R.string.confidence_one_date)
        } else {
            pluralStringResource(R.plurals.confidence_cycles, length.measuredCycles, length.measuredCycles)
        },
    )
    val spread = length.variabilityDays.roundToInt()
    if (spread >= 2) parts += pluralStringResource(R.plurals.confidence_variability, spread, spread)
    if (estimate.isProjected) {
        parts += pluralStringResource(R.plurals.confidence_projected, estimate.projectedCycles, estimate.projectedCycles)
    }
    return parts.joinToString(" · ")
}

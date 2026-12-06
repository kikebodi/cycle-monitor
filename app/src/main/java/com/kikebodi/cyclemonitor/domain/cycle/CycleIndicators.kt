package com.kikebodi.cyclemonitor.domain.cycle

import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Two 0–100 scores derived only from the calendar. They describe typical patterns,
 * not measurements of the individual patient.
 */
object CycleIndicators {

    private const val LIBIDO_FLOOR = 30.0
    private const val LIBIDO_PEAK_GAIN = 65.0
    private const val LIBIDO_SPREAD_DAYS = 3.5

    /**
     * Hormonal Libido Index: the typical hormone-driven rise in desire across the cycle.
     * Lowest during menstruation and the late luteal phase, rising through the fertile window
     * and peaking the day before estimated ovulation (the oestrogen peak).
     */
    fun libidoIndex(timeline: CycleTimeline, dayOfCycle: Int): Int =
        libidoLevel(timeline, dayOfCycle.toDouble()).roundToInt().coerceIn(0, 100)

    /** Unrounded curve behind [libidoIndex], defined for fractional days so it can be drawn smoothly. */
    fun libidoLevel(timeline: CycleTimeline, day: Double): Double {
        val fromPeak = day - (timeline.ovulationDay - 1)
        val bump = exp(-(fromPeak * fromPeak) / (2 * LIBIDO_SPREAD_DAYS * LIBIDO_SPREAD_DAYS))
        return LIBIDO_FLOOR + LIBIDO_PEAK_GAIN * bump
    }

    /**
     * Prediction confidence: how much the estimated dates can be trusted.
     * More recorded cycles raise it; irregular cycles and projecting past unrecorded
     * cycles lower it.
     */
    fun predictionConfidence(length: CycleLength, projectedCycles: Int): Int {
        val fromData = when (length.measuredCycles) {
            0 -> 40
            1 -> 55
            2 -> 65
            3 -> 75
            4 -> 80
            5 -> 85
            else -> 90
        }
        val irregularity = (length.variabilityDays * 4).roundToInt().coerceAtMost(30)
        val projection = (projectedCycles * 10).coerceAtMost(50)
        return (fromData - irregularity - projection).coerceIn(5, 100)
    }
}

package com.kikebodi.cyclemonitor.domain.cycle

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class CyclePhase { MENSTRUATION, FOLLICULAR, FERTILE, OVULATION, LUTEAL }

enum class CycleLengthSource {
    /** Fewer than two recorded starts: the standard 28 days is assumed. */
    DEFAULT,

    /** Two starts: the one measured interval. */
    MEASURED,

    /** Three or more starts: the average of the measured intervals. */
    AVERAGE,
}

data class CycleLength(
    val days: Int,
    val source: CycleLengthSource,
    val measuredCycles: Int,
    /** Standard deviation of the measured cycle lengths, in days (0 with fewer than two). */
    val variabilityDays: Double = 0.0,
)

/**
 * Day-number layout of one cycle (day 1 = first day of menstruation).
 *
 * Ovulation is placed a fixed luteal phase (14 days) before the next period,
 * so it moves with the cycle length instead of sitting on day 14.
 */
class CycleTimeline(val length: Int) {
    val ovulationDay: Int = (length - CycleCalculator.LUTEAL_DAYS).coerceAtLeast(1)
    val fertileStartDay: Int =
        (ovulationDay - CycleCalculator.FERTILE_DAYS_BEFORE_OVULATION).coerceAtLeast(1)

    fun isFertile(day: Int): Boolean = day in fertileStartDay..ovulationDay

    /** Phase used for display. Where phases overlap in short cycles, ovulation wins, then menstruation. */
    fun phaseOf(day: Int): CyclePhase = when {
        day == ovulationDay -> CyclePhase.OVULATION
        day <= CycleCalculator.MENSTRUATION_DAYS -> CyclePhase.MENSTRUATION
        isFertile(day) -> CyclePhase.FERTILE
        day < fertileStartDay -> CyclePhase.FOLLICULAR
        else -> CyclePhase.LUTEAL
    }

    /** Consecutive days grouped by display phase, in order. */
    fun phaseRuns(): List<Pair<CyclePhase, IntRange>> {
        val runs = mutableListOf<Pair<CyclePhase, IntRange>>()
        var runStart = 1
        for (day in 2..length + 1) {
            if (day > length || phaseOf(day) != phaseOf(runStart)) {
                runs += phaseOf(runStart) to (runStart until day)
                runStart = day
            }
        }
        return runs
    }
}

data class CycleEstimate(
    /** Start of the cycle containing today: recorded, or projected from the last recorded start. */
    val cycleStart: LocalDate,
    val lastRecordedStart: LocalDate,
    /** Whole cycles assumed to have passed since [lastRecordedStart]; 0 when the cycle start is recorded. */
    val projectedCycles: Int,
    val cycleLength: CycleLength,
    val dayOfCycle: Int,
    val phase: CyclePhase,
    val isInFertileWindow: Boolean,
    val nextMenstruation: LocalDate,
    val ovulation: LocalDate,
    val fertileWindowStart: LocalDate,
    val fertileWindowEnd: LocalDate,
    /** 0–100, see [CycleIndicators.libidoIndex]. */
    val libidoIndex: Int,
    /** 0–100, see [CycleIndicators.predictionConfidence]. */
    val predictionConfidence: Int,
) {
    val timeline: CycleTimeline get() = CycleTimeline(cycleLength.days)
    val isProjected: Boolean get() = projectedCycles > 0
}

/** Calendar-based estimates only: they are not clinical confirmation of ovulation or fertility. */
object CycleCalculator {
    const val DEFAULT_CYCLE_LENGTH = 28
    const val MENSTRUATION_DAYS = 5
    const val LUTEAL_DAYS = 14
    const val FERTILE_DAYS_BEFORE_OVULATION = 5

    /**
     * Gaps between recorded starts outside this range are not real cycles: shorter ones are
     * entry mistakes, longer ones contain periods that were never recorded.
     */
    const val MIN_CYCLE_DAYS = 15
    const val MAX_CYCLE_DAYS = 45

    fun isMeasurableCycle(days: Int): Boolean = days in MIN_CYCLE_DAYS..MAX_CYCLE_DAYS

    fun cycleLength(starts: Collection<LocalDate>): CycleLength {
        val intervals = starts.distinct().sorted()
            .zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
            .filter(::isMeasurableCycle)
        if (intervals.isEmpty()) {
            return CycleLength(DEFAULT_CYCLE_LENGTH, CycleLengthSource.DEFAULT, measuredCycles = 0)
        }
        val mean = intervals.average()
        return CycleLength(
            days = mean.roundToInt(),
            source = if (intervals.size == 1) CycleLengthSource.MEASURED else CycleLengthSource.AVERAGE,
            measuredCycles = intervals.size,
            variabilityDays = sqrt(intervals.sumOf { (it - mean) * (it - mean) } / intervals.size),
        )
    }

    /**
     * Estimate for the cycle that contains [today]. Returns null when nothing has been recorded yet.
     *
     * No pregnancy or delay is assumed: when no period has been recorded for longer than one cycle,
     * cycles are assumed to have kept repeating at the estimated length since the last recorded start.
     */
    fun estimate(starts: Collection<LocalDate>, today: LocalDate): CycleEstimate? {
        val sorted = starts.distinct().sorted()
        val lastRecorded = sorted.lastOrNull { !it.isAfter(today) } ?: return null
        val length = cycleLength(sorted)
        val timeline = CycleTimeline(length.days)
        val elapsed = ChronoUnit.DAYS.between(lastRecorded, today).toInt()
        val projectedCycles = elapsed / length.days
        val cycleStart = lastRecorded.plusDays(projectedCycles.toLong() * length.days)
        val day = elapsed - projectedCycles * length.days + 1

        return CycleEstimate(
            cycleStart = cycleStart,
            lastRecordedStart = lastRecorded,
            projectedCycles = projectedCycles,
            cycleLength = length,
            dayOfCycle = day,
            phase = timeline.phaseOf(day),
            isInFertileWindow = timeline.isFertile(day),
            nextMenstruation = cycleStart.plusDays(length.days.toLong()),
            ovulation = cycleStart.plusDays(timeline.ovulationDay - 1L),
            fertileWindowStart = cycleStart.plusDays(timeline.fertileStartDay - 1L),
            fertileWindowEnd = cycleStart.plusDays(timeline.ovulationDay - 1L),
            libidoIndex = CycleIndicators.libidoIndex(timeline, day),
            predictionConfidence = CycleIndicators.predictionConfidence(length, projectedCycles),
        )
    }
}

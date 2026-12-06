package com.kikebodi.cyclemonitor.domain.cycle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleCalculatorTest {

    private fun d(text: String) = LocalDate.parse(text)

    // --- Cycle length ---------------------------------------------------------------------

    @Test
    fun `no recorded start gives no estimate`() {
        assertNull(CycleCalculator.estimate(emptyList(), d("2026-12-06")))
    }

    @Test
    fun `one start assumes a standard 28 day cycle`() {
        val length = CycleCalculator.cycleLength(listOf(d("2026-11-20")))
        assertEquals(28, length.days)
        assertEquals(CycleLengthSource.DEFAULT, length.source)
        assertEquals(0, length.measuredCycles)
    }

    @Test
    fun `two starts use the actual interval`() {
        val length = CycleCalculator.cycleLength(listOf(d("2026-10-01"), d("2026-11-02")))
        assertEquals(32, length.days)
        assertEquals(CycleLengthSource.MEASURED, length.source)
        assertEquals(1, length.measuredCycles)
    }

    @Test
    fun `three or more starts use the average interval`() {
        // Intervals 30, 26, 31 -> average 29
        val starts = listOf(d("2026-08-01"), d("2026-08-31"), d("2026-09-26"), d("2026-10-27"))
        val length = CycleCalculator.cycleLength(starts)
        assertEquals(29, length.days)
        assertEquals(CycleLengthSource.AVERAGE, length.source)
        assertEquals(3, length.measuredCycles)
    }

    @Test
    fun `average is rounded to the nearest day`() {
        // Intervals 28 and 31 -> 29.5 -> 30
        val starts = listOf(d("2026-01-01"), d("2026-01-29"), d("2026-03-01"))
        assertEquals(30, CycleCalculator.cycleLength(starts).days)
    }

    @Test
    fun `starts entered out of order are sorted before measuring`() {
        val inOrder = listOf(d("2026-08-01"), d("2026-08-31"), d("2026-09-26"))
        val shuffled = listOf(d("2026-09-26"), d("2026-08-01"), d("2026-08-31"))
        assertEquals(CycleCalculator.cycleLength(inOrder), CycleCalculator.cycleLength(shuffled))
    }

    @Test
    fun `duplicate dates are ignored`() {
        val starts = listOf(d("2026-10-01"), d("2026-10-01"), d("2026-10-31"))
        val length = CycleCalculator.cycleLength(starts)
        assertEquals(30, length.days)
        assertEquals(1, length.measuredCycles)
    }

    @Test
    fun `intervals across a leap day count calendar days`() {
        val length = CycleCalculator.cycleLength(listOf(d("2028-02-10"), d("2028-03-10")))
        assertEquals(29, length.days)
    }

    // --- Phases ----------------------------------------------------------------------------

    @Test
    fun `28 day cycle places ovulation on day 14`() {
        val t = CycleTimeline(28)
        assertEquals(14, t.ovulationDay)
        assertEquals(9, t.fertileStartDay)
        assertEquals(CyclePhase.MENSTRUATION, t.phaseOf(1))
        assertEquals(CyclePhase.MENSTRUATION, t.phaseOf(5))
        assertEquals(CyclePhase.FOLLICULAR, t.phaseOf(6))
        assertEquals(CyclePhase.FOLLICULAR, t.phaseOf(8))
        assertEquals(CyclePhase.FERTILE, t.phaseOf(9))
        assertEquals(CyclePhase.FERTILE, t.phaseOf(13))
        assertEquals(CyclePhase.OVULATION, t.phaseOf(14))
        assertEquals(CyclePhase.LUTEAL, t.phaseOf(15))
        assertEquals(CyclePhase.LUTEAL, t.phaseOf(28))
    }

    @Test
    fun `ovulation moves with cycle length instead of staying on day 14`() {
        assertEquals(21, CycleTimeline(35).ovulationDay)
        assertEquals(26, CycleTimeline(40).ovulationDay)
        assertEquals(10, CycleTimeline(24).ovulationDay)
    }

    @Test
    fun `short cycle keeps menstruation and ovulation visible where phases overlap`() {
        val t = CycleTimeline(21) // ovulation day 7, fertile from day 2
        assertEquals(7, t.ovulationDay)
        assertEquals(2, t.fertileStartDay)
        assertEquals(CyclePhase.MENSTRUATION, t.phaseOf(3))
        assertTrue(t.isFertile(3))
        assertEquals(CyclePhase.FERTILE, t.phaseOf(6))
        assertEquals(CyclePhase.OVULATION, t.phaseOf(7))
    }

    @Test
    fun `phase runs cover every day exactly once`() {
        for (length in listOf(21, 28, 35, 45)) {
            val runs = CycleTimeline(length).phaseRuns()
            assertEquals((1..length).toList(), runs.flatMap { it.second.toList() })
        }
    }

    // --- Estimates -------------------------------------------------------------------------

    @Test
    fun `estimate for a single start uses 28 days`() {
        val e = CycleCalculator.estimate(listOf(d("2026-12-01")), today = d("2026-12-06"))!!
        assertEquals(6, e.dayOfCycle)
        assertEquals(CyclePhase.FOLLICULAR, e.phase)
        assertFalse(e.isInFertileWindow)
        assertEquals(d("2026-12-29"), e.nextMenstruation)
        assertEquals(d("2026-12-14"), e.ovulation)
        assertEquals(d("2026-12-09"), e.fertileWindowStart)
        assertEquals(d("2026-12-14"), e.fertileWindowEnd)
    }

    @Test
    fun `first day of the period is day 1`() {
        val e = CycleCalculator.estimate(listOf(d("2026-12-06")), today = d("2026-12-06"))!!
        assertEquals(1, e.dayOfCycle)
        assertEquals(CyclePhase.MENSTRUATION, e.phase)
    }

    @Test
    fun `estimate for a long measured cycle shifts ovulation later`() {
        val starts = listOf(d("2026-10-01"), d("2026-11-05")) // 35 days
        val e = CycleCalculator.estimate(starts, today = d("2026-11-20"))!!
        assertEquals(d("2026-11-05"), e.cycleStart)
        assertEquals(16, e.dayOfCycle)
        assertEquals(d("2026-12-10"), e.nextMenstruation)
        assertEquals(d("2026-11-25"), e.ovulation) // day 21
        assertEquals(CyclePhase.FERTILE, e.phase)
        assertTrue(e.isInFertileWindow)
    }

    @Test
    fun `recording a new start updates the estimate`() {
        val today = d("2026-12-06")
        val before = CycleCalculator.estimate(listOf(d("2026-10-10")), today)!!
        assertEquals(d("2026-12-05"), before.cycleStart) // 57 days later: projected two cycles on
        assertEquals(2, before.projectedCycles)
        assertEquals(2, before.dayOfCycle)

        val after = CycleCalculator.estimate(listOf(d("2026-10-10"), d("2026-11-11")), today)!!
        assertEquals(32, after.cycleLength.days)
        assertEquals(d("2026-11-11"), after.cycleStart)
        assertEquals(26, after.dayOfCycle)
        assertEquals(CyclePhase.LUTEAL, after.phase)
        assertEquals(d("2026-12-13"), after.nextMenstruation)
        assertEquals(0, after.projectedCycles)
    }

    // --- Implausible intervals --------------------------------------------------------------

    @Test
    fun `a long gap with unrecorded periods is not used as a cycle length`() {
        // 11 Jul -> 6 Dec is 148 days: about five cycles that were never recorded.
        val e = CycleCalculator.estimate(listOf(d("2026-07-11"), d("2026-12-06")), d("2026-12-06"))!!
        assertEquals(28, e.cycleLength.days)
        assertEquals(CycleLengthSource.DEFAULT, e.cycleLength.source)
        assertEquals(1, e.dayOfCycle)
    }

    @Test
    fun `a long gap is skipped but real cycles still count`() {
        // 117-day gap, then a real 30-day cycle
        val starts = listOf(d("2026-06-01"), d("2026-09-26"), d("2026-10-26"))
        val length = CycleCalculator.cycleLength(starts)
        assertEquals(30, length.days)
        assertEquals(CycleLengthSource.MEASURED, length.source)
        assertEquals(1, length.measuredCycles)
    }

    @Test
    fun `intervals at the plausible limits are counted`() {
        assertEquals(15, CycleCalculator.cycleLength(listOf(d("2026-11-01"), d("2026-11-16"))).days)
        assertEquals(45, CycleCalculator.cycleLength(listOf(d("2026-10-01"), d("2026-11-15"))).days)
        assertEquals(CycleLengthSource.DEFAULT, CycleCalculator.cycleLength(listOf(d("2026-10-01"), d("2026-11-16"))).source)
    }

    @Test
    fun `starts a few days apart are not used as a cycle length`() {
        val length = CycleCalculator.cycleLength(listOf(d("2026-11-01"), d("2026-11-03")))
        assertEquals(28, length.days)
        assertEquals(CycleLengthSource.DEFAULT, length.source)
    }

    // --- Projection when no recent period is recorded -------------------------------------

    @Test
    fun `day after the expected period starts a projected new cycle`() {
        val e = CycleCalculator.estimate(listOf(d("2026-11-01")), today = d("2026-11-29"))!!
        assertEquals(1, e.projectedCycles)
        assertEquals(d("2026-11-29"), e.cycleStart)
        assertEquals(1, e.dayOfCycle)
        assertEquals(CyclePhase.MENSTRUATION, e.phase)
        assertEquals(d("2026-12-27"), e.nextMenstruation)
    }

    @Test
    fun `last day of a recorded cycle is not projected`() {
        val e = CycleCalculator.estimate(listOf(d("2026-11-01")), today = d("2026-11-28"))!!
        assertEquals(0, e.projectedCycles)
        assertFalse(e.isProjected)
        assertEquals(28, e.dayOfCycle)
        assertEquals(d("2026-11-29"), e.nextMenstruation)
    }

    @Test
    fun `a start months ago is projected forward instead of shown as late`() {
        // Last recorded 11 Jul 2026; 148 days later = 5 whole 28-day cycles + 8 days.
        val e = CycleCalculator.estimate(listOf(d("2026-07-11")), today = d("2026-12-06"))!!
        assertEquals(d("2026-07-11"), e.lastRecordedStart)
        assertEquals(5, e.projectedCycles)
        assertTrue(e.isProjected)
        assertEquals(d("2026-11-28"), e.cycleStart)
        assertEquals(9, e.dayOfCycle)
        assertEquals(CyclePhase.FERTILE, e.phase)
        assertEquals(d("2026-12-26"), e.nextMenstruation)
        assertEquals(d("2026-12-11"), e.ovulation)
    }

    @Test
    fun `projection uses the measured average length`() {
        // Two cycles of 32 days, last start 3 Sep; 94 days later = 2 cycles + 30 days -> day 31.
        val starts = listOf(d("2026-07-01"), d("2026-08-02"), d("2026-09-03"))
        val e = CycleCalculator.estimate(starts, today = d("2026-12-06"))!!
        assertEquals(32, e.cycleLength.days)
        assertEquals(2, e.projectedCycles)
        assertEquals(d("2026-11-06"), e.cycleStart)
        assertEquals(31, e.dayOfCycle)
        assertEquals(d("2026-12-08"), e.nextMenstruation)
    }

    @Test
    fun `correcting a wrong date recalculates the estimate`() {
        val today = d("2026-12-06")
        val wrong = CycleCalculator.estimate(listOf(d("2026-10-01"), d("2026-10-25")), today)!!
        assertEquals(24, wrong.cycleLength.days)

        val corrected = CycleCalculator.estimate(listOf(d("2026-10-01"), d("2026-11-01")), today)!!
        assertEquals(31, corrected.cycleLength.days)
        assertEquals(d("2026-12-02"), corrected.cycleStart)
        assertEquals(5, corrected.dayOfCycle)
    }

    @Test
    fun `a start after today is not used as the current cycle`() {
        val e = CycleCalculator.estimate(listOf(d("2026-11-20"), d("2026-12-20")), d("2026-12-06"))!!
        assertEquals(d("2026-11-20"), e.cycleStart)
        assertEquals(17, e.dayOfCycle)
    }

    @Test
    fun `estimate stays consistent across a daylight saving change`() {
        // Europe switches to winter time on 25 Oct 2026; calendar math must not lose a day.
        val e = CycleCalculator.estimate(listOf(d("2026-10-20")), today = d("2026-10-30"))!!
        assertEquals(11, e.dayOfCycle)
    }
}

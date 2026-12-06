package com.kikebodi.cyclemonitor.domain.cycle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleIndicatorsTest {

    private fun d(text: String) = LocalDate.parse(text)

    // --- Hormonal libido index ------------------------------------------------------------

    @Test
    fun `libido index peaks the day before ovulation`() {
        val t = CycleTimeline(28) // ovulation day 14
        val scores = (1..28).associateWith { CycleIndicators.libidoIndex(t, it) }
        assertEquals(13, scores.maxBy { it.value }.key)
        assertEquals(95, scores[13])
        assertEquals(92, scores[14])
    }

    @Test
    fun `libido index is low during menstruation and late luteal phase`() {
        val t = CycleTimeline(28)
        assertEquals(30, CycleIndicators.libidoIndex(t, 1))
        assertEquals(30, CycleIndicators.libidoIndex(t, 28))
        assertEquals(64, CycleIndicators.libidoIndex(t, 9)) // first fertile day
        assertEquals(53, CycleIndicators.libidoIndex(t, 18)) // early luteal, falling
    }

    @Test
    fun `libido peak moves with cycle length`() {
        val long = CycleTimeline(35) // ovulation day 21
        assertEquals(95, CycleIndicators.libidoIndex(long, 20))
        assertEquals(39, CycleIndicators.libidoIndex(long, 13))
    }

    @Test
    fun `libido index stays within 0 and 100`() {
        for (length in listOf(21, 28, 35, 45)) {
            val t = CycleTimeline(length)
            for (day in 1..length) {
                assertTrue(CycleIndicators.libidoIndex(t, day) in 0..100)
            }
        }
    }

    // --- Prediction confidence ------------------------------------------------------------

    private fun confidence(vararg starts: String, today: String = "2026-12-06") =
        CycleCalculator.estimate(starts.map(::d), d(today))!!.predictionConfidence

    @Test
    fun `one recorded date gives low confidence`() {
        assertEquals(40, confidence("2026-11-20"))
    }

    @Test
    fun `confidence grows with more regular cycles`() {
        assertEquals(55, confidence("2026-10-23", "2026-11-20"))
        assertEquals(65, confidence("2026-09-25", "2026-10-23", "2026-11-20"))
        assertEquals(90, confidence(
            "2026-05-08", "2026-06-05", "2026-07-03", "2026-07-31",
            "2026-08-28", "2026-09-25", "2026-10-23", "2026-11-20",
        ))
    }

    @Test
    fun `irregular cycles lower confidence`() {
        // Intervals 30, 26, 31: three cycles (75) minus 4 x 2.16 days spread (9)
        val length = CycleCalculator.cycleLength(
            listOf(d("2026-08-01"), d("2026-08-31"), d("2026-09-26"), d("2026-10-27")),
        )
        assertEquals(2.16, length.variabilityDays, 0.01)
        assertEquals(66, confidence("2026-08-01", "2026-08-31", "2026-09-26", "2026-10-27", today = "2026-11-10"))
    }

    @Test
    fun `irregularity penalty is capped`() {
        // Intervals 21 and 40: spread 9.5 days -> penalty capped at 30
        assertEquals(35, confidence("2026-09-01", "2026-09-22", "2026-11-01", today = "2026-11-10"))
    }

    @Test
    fun `projecting past unrecorded cycles lowers confidence`() {
        // One measured cycle (55), last start 23 Oct; by 6 Dec one cycle has been projected (-10)
        assertEquals(45, confidence("2026-09-25", "2026-10-23", today = "2026-12-06"))
    }

    @Test
    fun `confidence never drops below 5`() {
        // One date in July, five cycles projected: 40 - 50 -> floor of 5
        assertEquals(5, confidence("2026-07-11"))
    }
}

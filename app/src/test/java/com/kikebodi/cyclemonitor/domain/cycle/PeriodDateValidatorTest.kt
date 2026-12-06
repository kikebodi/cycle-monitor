package com.kikebodi.cyclemonitor.domain.cycle

import com.kikebodi.cyclemonitor.domain.model.PeriodStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PeriodDateValidatorTest {

    private val today = LocalDate.parse("2026-12-06")
    private val existing = listOf(
        PeriodStart(id = 1, patientId = 7, startDate = LocalDate.parse("2026-10-01")),
        PeriodStart(id = 2, patientId = 7, startDate = LocalDate.parse("2026-11-01")),
    )

    @Test
    fun `accepts a new past date`() {
        assertNull(PeriodDateValidator.validate(LocalDate.parse("2026-12-01"), existing, today))
    }

    @Test
    fun `accepts today`() {
        assertNull(PeriodDateValidator.validate(today, existing, today))
    }

    @Test
    fun `rejects a future date`() {
        assertEquals(
            PeriodDateError.IN_FUTURE,
            PeriodDateValidator.validate(today.plusDays(1), existing, today),
        )
    }

    @Test
    fun `rejects a date already recorded`() {
        assertEquals(
            PeriodDateError.DUPLICATE,
            PeriodDateValidator.validate(LocalDate.parse("2026-11-01"), existing, today),
        )
    }

    @Test
    fun `correcting a record to its own date is allowed`() {
        assertNull(
            PeriodDateValidator.validate(LocalDate.parse("2026-11-01"), existing, today, editingId = 2),
        )
    }

    @Test
    fun `correcting a record onto another recorded date is rejected`() {
        assertEquals(
            PeriodDateError.DUPLICATE,
            PeriodDateValidator.validate(LocalDate.parse("2026-10-01"), existing, today, editingId = 2),
        )
    }

    @Test
    fun `rejects a date less than 15 days from another start`() {
        assertEquals(
            PeriodDateError.TOO_CLOSE,
            PeriodDateValidator.validate(LocalDate.parse("2026-11-10"), existing, today),
        )
        assertEquals(
            PeriodDateError.TOO_CLOSE,
            PeriodDateValidator.validate(LocalDate.parse("2026-10-20"), existing, today),
        )
    }

    @Test
    fun `accepts a date exactly 15 days from another start`() {
        assertNull(PeriodDateValidator.validate(LocalDate.parse("2026-11-16"), existing, today))
    }

    @Test
    fun `moving a record near its own old date is allowed`() {
        // Correcting 1 Nov to 3 Nov must not clash with the record being corrected.
        assertNull(
            PeriodDateValidator.validate(LocalDate.parse("2026-11-03"), existing, today, editingId = 2),
        )
    }
}

package com.kikebodi.cyclemonitor.domain.cycle

import com.kikebodi.cyclemonitor.domain.model.PeriodStart
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class PeriodDateError {
    IN_FUTURE,
    DUPLICATE,

    /** Less than [CycleCalculator.MIN_CYCLE_DAYS] from another recorded start. */
    TOO_CLOSE,
}

object PeriodDateValidator {
    /**
     * Checks a new or corrected start date. [editingId] is the record being corrected,
     * so it does not count as a duplicate of itself.
     */
    fun validate(
        date: LocalDate,
        existing: List<PeriodStart>,
        today: LocalDate,
        editingId: Long? = null,
    ): PeriodDateError? = when {
        date.isAfter(today) -> PeriodDateError.IN_FUTURE
        others(existing, editingId).any { it.startDate == date } -> PeriodDateError.DUPLICATE
        others(existing, editingId).any {
            abs(ChronoUnit.DAYS.between(it.startDate, date)) < CycleCalculator.MIN_CYCLE_DAYS
        } -> PeriodDateError.TOO_CLOSE
        else -> null
    }

    private fun others(existing: List<PeriodStart>, editingId: Long?) = existing.filter { it.id != editingId }
}

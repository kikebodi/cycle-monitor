package com.kikebodi.cyclemonitor.domain.cycle

import com.kikebodi.cyclemonitor.domain.model.PeriodStart
import java.time.LocalDate

enum class PeriodDateError { IN_FUTURE, DUPLICATE }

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
        existing.any { it.id != editingId && it.startDate == date } -> PeriodDateError.DUPLICATE
        else -> null
    }
}

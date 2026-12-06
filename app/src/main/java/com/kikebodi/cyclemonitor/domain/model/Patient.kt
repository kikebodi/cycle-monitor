package com.kikebodi.cyclemonitor.domain.model

import java.time.LocalDate

data class Patient(
    val id: Long,
    val name: String,
    val periodStarts: List<PeriodStart>,
)

data class PeriodStart(
    val id: Long,
    val patientId: Long,
    /** A calendar date with no time or zone, so it can never shift. */
    val startDate: LocalDate,
)

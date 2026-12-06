package com.kikebodi.cyclemonitor.domain.cycle

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/** Today's local calendar date. Refreshed when the app comes back to the foreground. */
class TodayProvider(private val now: () -> LocalDate = { LocalDate.now() }) {
    private val _today = MutableStateFlow(now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    fun refresh() {
        _today.value = now()
    }
}

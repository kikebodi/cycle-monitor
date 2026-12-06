package com.kikebodi.cyclemonitor.presentation.patient

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kikebodi.cyclemonitor.CycleMonitorApplication
import com.kikebodi.cyclemonitor.domain.cycle.CycleCalculator
import com.kikebodi.cyclemonitor.domain.cycle.CycleEstimate
import com.kikebodi.cyclemonitor.domain.cycle.PeriodDateError
import com.kikebodi.cyclemonitor.domain.cycle.PeriodDateValidator
import com.kikebodi.cyclemonitor.domain.cycle.TodayProvider
import com.kikebodi.cyclemonitor.domain.model.PeriodStart
import com.kikebodi.cyclemonitor.domain.repository.PatientRepository
import com.kikebodi.cyclemonitor.domain.repository.PeriodDataRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One recorded start, newest first. [lengthDays] is the gap to the next recorded start, if any. */
data class HistoryItem(
    val periodStart: PeriodStart,
    val lengthDays: Int?,
) {
    /** False when the gap is too long or short to be one cycle, so it is left out of the average. */
    val countsAsCycle: Boolean get() = lengthDays?.let(CycleCalculator::isMeasurableCycle) ?: false
}

data class PatientUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val name: String = "",
    val today: LocalDate = LocalDate.now(),
    val estimate: CycleEstimate? = null,
    val history: List<HistoryItem> = emptyList(),
)

sealed interface PatientMessage {
    data class InvalidDate(val error: PeriodDateError) : PatientMessage
    data class PeriodDeleted(val periodStart: PeriodStart) : PatientMessage
}

class PatientViewModel(
    private val patientId: Long,
    private val patientRepository: PatientRepository,
    private val periodDataRepository: PeriodDataRepository,
    private val todayProvider: TodayProvider,
) : ViewModel() {

    private val _messages = Channel<PatientMessage>(Channel.BUFFERED)
    val messages: Flow<PatientMessage> = _messages.receiveAsFlow()

    val uiState: StateFlow<PatientUiState> = combine(
        patientRepository.observePatient(patientId),
        todayProvider.today,
    ) { patient, today ->
        if (patient == null) {
            PatientUiState(loading = false, missing = true, today = today)
        } else {
            val starts = patient.periodStarts.sortedBy { it.startDate }
            PatientUiState(
                loading = false,
                name = patient.name,
                today = today,
                estimate = CycleCalculator.estimate(starts.map { it.startDate }, today),
                history = starts.mapIndexed { i, start ->
                    HistoryItem(
                        periodStart = start,
                        lengthDays = starts.getOrNull(i + 1)
                            ?.let { ChronoUnit.DAYS.between(start.startDate, it.startDate).toInt() },
                    )
                }.reversed(),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PatientUiState())

    fun recordPeriodStart(date: LocalDate) = launchValidated(date, editingId = null) {
        periodDataRepository.addPeriodStart(patientId, date)
    }

    fun correctPeriodStart(id: Long, date: LocalDate) = launchValidated(date, editingId = id) {
        periodDataRepository.updatePeriodStart(id, date)
    }

    fun deletePeriodStart(periodStart: PeriodStart) {
        viewModelScope.launch {
            periodDataRepository.deletePeriodStart(periodStart.id)
            _messages.send(PatientMessage.PeriodDeleted(periodStart))
        }
    }

    fun undoDelete(periodStart: PeriodStart) = recordPeriodStart(periodStart.startDate)

    fun rename(name: String) {
        viewModelScope.launch { patientRepository.renamePatient(patientId, name) }
    }

    fun deletePatient(onDeleted: () -> Unit) {
        viewModelScope.launch {
            patientRepository.deletePatient(patientId)
            onDeleted()
        }
    }

    private fun launchValidated(date: LocalDate, editingId: Long?, save: suspend () -> Unit) {
        viewModelScope.launch {
            val existing = patientRepository.observePatient(patientId).first()?.periodStarts.orEmpty()
            val error = PeriodDateValidator.validate(date, existing, todayProvider.today.value, editingId)
            if (error != null) {
                _messages.send(PatientMessage.InvalidDate(error))
                return@launch
            }
            try {
                save()
            } catch (_: SQLiteConstraintException) {
                // Unique index backstop if two saves race.
                _messages.send(PatientMessage.InvalidDate(PeriodDateError.DUPLICATE))
            }
        }
    }

    companion object {
        fun factory(patientId: Long) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as CycleMonitorApplication).container
                PatientViewModel(
                    patientId = patientId,
                    patientRepository = container.patientRepository,
                    periodDataRepository = container.periodDataRepository,
                    todayProvider = container.todayProvider,
                )
            }
        }
    }
}

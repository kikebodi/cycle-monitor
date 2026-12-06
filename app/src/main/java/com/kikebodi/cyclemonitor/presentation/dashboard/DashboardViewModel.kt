package com.kikebodi.cyclemonitor.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kikebodi.cyclemonitor.CycleMonitorApplication
import com.kikebodi.cyclemonitor.domain.cycle.CycleCalculator
import com.kikebodi.cyclemonitor.domain.cycle.CycleEstimate
import com.kikebodi.cyclemonitor.domain.cycle.TodayProvider
import com.kikebodi.cyclemonitor.domain.repository.PatientRepository
import com.kikebodi.cyclemonitor.presentation.components.searchKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.time.LocalDate

data class PatientCard(
    val id: Long,
    val name: String,
    val estimate: CycleEstimate?,
)

data class DashboardUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val hasPatients: Boolean = false,
    val cards: List<PatientCard> = emptyList(),
)

class DashboardViewModel(
    private val patientRepository: PatientRepository,
    todayProvider: TodayProvider,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }

    val uiState: StateFlow<DashboardUiState> = combine(
        patientRepository.observePatients(),
        _query,
        todayProvider.today,
    ) { patients, query, today ->
        val key = query.searchKey()
        DashboardUiState(
            loading = false,
            today = today,
            hasPatients = patients.isNotEmpty(),
            cards = patients
                .filter { key.isEmpty() || it.name.searchKey().contains(key) }
                .sortedWith(compareBy(collator) { it.name })
                .map { patient ->
                    PatientCard(
                        id = patient.id,
                        name = patient.name,
                        estimate = CycleCalculator.estimate(patient.periodStarts.map { it.startDate }, today),
                    )
                },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun addPatient(name: String, onAdded: (Long) -> Unit) {
        viewModelScope.launch {
            val id = patientRepository.addPatient(name)
            _query.value = ""
            onAdded(id)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as CycleMonitorApplication).container
                DashboardViewModel(container.patientRepository, container.todayProvider)
            }
        }
    }
}

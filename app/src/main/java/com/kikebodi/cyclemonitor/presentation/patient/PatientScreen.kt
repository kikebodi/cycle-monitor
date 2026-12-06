package com.kikebodi.cyclemonitor.presentation.patient

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kikebodi.cyclemonitor.R
import com.kikebodi.cyclemonitor.domain.cycle.CycleCalculator
import com.kikebodi.cyclemonitor.domain.cycle.CycleEstimate
import com.kikebodi.cyclemonitor.domain.cycle.CyclePhase
import com.kikebodi.cyclemonitor.domain.cycle.PeriodDateError
import com.kikebodi.cyclemonitor.presentation.components.ConfirmDeleteDialog
import com.kikebodi.cyclemonitor.presentation.components.CycleRing
import com.kikebodi.cyclemonitor.presentation.components.DateText
import com.kikebodi.cyclemonitor.presentation.components.Figure
import com.kikebodi.cyclemonitor.presentation.components.LibidoCycleChart
import com.kikebodi.cyclemonitor.presentation.components.NameDialog
import com.kikebodi.cyclemonitor.presentation.components.PeriodDatePickerDialog
import com.kikebodi.cyclemonitor.presentation.components.PhaseDot
import com.kikebodi.cyclemonitor.presentation.components.PhaseLegend
import com.kikebodi.cyclemonitor.presentation.components.ScoreMeter
import com.kikebodi.cyclemonitor.presentation.components.SoftCard
import com.kikebodi.cyclemonitor.presentation.components.confidenceReasons
import com.kikebodi.cyclemonitor.presentation.components.scoreLevel
import com.kikebodi.cyclemonitor.presentation.components.cycleLengthSourceText
import com.kikebodi.cyclemonitor.presentation.components.relativeDays
import com.kikebodi.cyclemonitor.presentation.dashboard.PhaseRow
import com.kikebodi.cyclemonitor.presentation.dashboard.ProjectedNote
import com.kikebodi.cyclemonitor.presentation.theme.LocalPhasePalette
import com.kikebodi.cyclemonitor.presentation.theme.ScoreColors
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientScreen(
    viewModel: PatientViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current

    var showRecordPicker by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.missing) { if (state.missing) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            when (message) {
                is PatientMessage.InvalidDate -> snackbar.showSnackbar(
                    resources.getString(
                        when (message.error) {
                            PeriodDateError.IN_FUTURE -> R.string.error_future
                            PeriodDateError.DUPLICATE -> R.string.error_duplicate
                            PeriodDateError.TOO_CLOSE -> R.string.error_too_close
                        },
                    ),
                )
                is PatientMessage.PeriodDeleted -> {
                    val result = snackbar.showSnackbar(
                        message = resources.getString(R.string.period_deleted),
                        actionLabel = resources.getString(R.string.undo),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(message.periodStart)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options))
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.rename)) },
                            onClick = { showMenu = false; showRename = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_patient), color = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; showDelete = true },
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = { showRecordPicker = true },
                    enabled = !state.loading,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.record_period), style = MaterialTheme.typography.titleMedium)
                }
            }
        },
    ) { padding ->
        if (state.loading || state.missing) return@Scaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "title") { Header(state) }
            item(key = "ring") { RingCard(state.estimate) }
            state.estimate?.let { estimate ->
                item(key = "figures") { FiguresCard(estimate, state.today) }
                item(key = "scores") { ScoresCard(estimate) }
            }
            if (state.history.isNotEmpty()) {
                item(key = "history") {
                    HistoryCard(
                        history = state.history,
                        latestIsCurrent = state.estimate?.isProjected != true,
                        onEdit = { editingId = it.periodStart.id },
                        onDelete = { viewModel.deletePeriodStart(it.periodStart) },
                    )
                }
            }
            item(key = "disclaimer") {
                Text(
                    stringResource(R.string.disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }

    if (showRecordPicker) {
        PeriodDatePickerDialog(
            title = stringResource(R.string.picker_record_title),
            initialDate = state.today,
            today = state.today,
            onConfirm = { showRecordPicker = false; viewModel.recordPeriodStart(it) },
            onDismiss = { showRecordPicker = false },
        )
    }

    val editingItem = editingId?.let { id -> state.history.firstOrNull { it.periodStart.id == id } }
    if (editingItem != null) {
        PeriodDatePickerDialog(
            title = stringResource(R.string.picker_edit_title),
            initialDate = editingItem.periodStart.startDate,
            today = state.today,
            onConfirm = { editingId = null; viewModel.correctPeriodStart(editingItem.periodStart.id, it) },
            onDismiss = { editingId = null },
        )
    }

    if (showRename) {
        NameDialog(
            title = stringResource(R.string.rename),
            confirmLabel = stringResource(R.string.save),
            initialName = state.name,
            onConfirm = { showRename = false; viewModel.rename(it) },
            onDismiss = { showRename = false },
        )
    }

    if (showDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_patient_title, state.name),
            body = stringResource(R.string.delete_patient_body),
            onConfirm = { showDelete = false; viewModel.deletePatient(onBack) },
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun Header(state: PatientUiState) {
    Column(Modifier.padding(start = 4.dp, bottom = 4.dp)) {
        Text(state.name, style = MaterialTheme.typography.headlineLarge)
        state.estimate?.let { estimate ->
            Text(
                pluralStringResource(R.plurals.day_count, estimate.cycleLength.days, estimate.cycleLength.days) +
                    " · " + cycleLengthSourceText(estimate.cycleLength),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (estimate.isProjected) ProjectedNote(estimate, Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun RingCard(estimate: CycleEstimate?) {
    SoftCard(Modifier.fillMaxWidth(), contentPadding = 24.dp) {
        CycleRing(
            cycleLength = estimate?.cycleLength?.days ?: CycleCalculator.DEFAULT_CYCLE_LENGTH,
            dayOfCycle = estimate?.dayOfCycle,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 300.dp)
                .fillMaxWidth()
                .height(280.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (estimate == null) {
                    Text(
                        stringResource(R.string.empty_cycle_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 170.dp),
                    )
                } else {
                    Text(
                        stringResource(R.string.label_day),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        estimate.dayOfCycle.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = MaterialTheme.typography.displayMedium.fontSize * 1.35f),
                    )
                    Text(
                        stringResource(R.string.of_days, estimate.cycleLength.days),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    PhaseRow(estimate)
                }
            }
        }
        PhaseLegend(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 18.dp),
        )
    }
}

@Composable
private fun FiguresCard(estimate: CycleEstimate, today: LocalDate) {
    SoftCard(Modifier.fillMaxWidth(), contentPadding = 22.dp) {
        Row {
            Figure(
                label = stringResource(R.string.next_period),
                value = DateText.short(estimate.nextMenstruation),
                caption = relativeDays(estimate.nextMenstruation, today),
                large = true,
                modifier = Modifier.weight(1f),
            )
            Figure(
                label = stringResource(R.string.ovulation),
                value = DateText.short(estimate.ovulation),
                caption = relativeDays(estimate.ovulation, today),
                captionColor = LocalPhasePalette.current.ovulation.content,
                large = true,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 18.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row {
            Figure(
                label = stringResource(R.string.fertile_window),
                value = DateText.range(estimate.fertileWindowStart, estimate.fertileWindowEnd),
                caption = if (estimate.isInFertileWindow) stringResource(R.string.relative_today) else null,
                captionColor = LocalPhasePalette.current.fertile.content,
                large = true,
                modifier = Modifier.weight(1f),
            )
            Figure(
                label = stringResource(R.string.cycle_length),
                value = pluralStringResource(R.plurals.day_count, estimate.cycleLength.days, estimate.cycleLength.days),
                caption = cycleLengthSourceText(estimate.cycleLength),
                large = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ScoresCard(estimate: CycleEstimate) {
    SoftCard(Modifier.fillMaxWidth(), contentPadding = 22.dp) {
        Text(
            stringResource(R.string.libido_chart_title).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LibidoCycleChart(
            cycleLength = estimate.cycleLength.days,
            dayOfCycle = estimate.dayOfCycle,
            curveHeight = 96.dp,
            detailed = true,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            ScoreMeter(
                label = stringResource(R.string.libido_index),
                score = estimate.libidoIndex,
                color = ScoreColors.Libido,
                caption = stringResource(R.string.libido_caption, scoreLevel(estimate.libidoIndex)),
                large = true,
                modifier = Modifier.weight(1f),
            )
            ScoreMeter(
                label = stringResource(R.string.confidence),
                score = estimate.predictionConfidence,
                color = ScoreColors.Confidence,
                caption = scoreLevel(estimate.predictionConfidence) + " · " + confidenceReasons(estimate),
                large = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HistoryCard(
    history: List<HistoryItem>,
    latestIsCurrent: Boolean,
    onEdit: (HistoryItem) -> Unit,
    onDelete: (HistoryItem) -> Unit,
) {
    Column {
        Text(
            stringResource(R.string.recorded_periods),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
        Text(
            stringResource(R.string.history_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
        )
        SoftCard(Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            history.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onEdit(item) }
                        .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PhaseDot(CyclePhase.MENSTRUATION, size = 10.dp)
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 14.dp),
                    ) {
                        Text(
                            DateText.long(item.periodStart.startDate),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        val days = item.lengthDays
                        Text(
                            when {
                                days == null -> stringResource(if (latestIsCurrent) R.string.current_cycle else R.string.last_recorded)
                                item.countsAsCycle -> pluralStringResource(R.plurals.day_count, days, days)
                                else -> stringResource(R.string.gap_not_counted, pluralStringResource(R.plurals.day_count, days, days))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onDelete(item) }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.delete_date),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}

package com.kikebodi.cyclemonitor.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kikebodi.cyclemonitor.R
import com.kikebodi.cyclemonitor.domain.cycle.CycleCalculator
import com.kikebodi.cyclemonitor.domain.cycle.CycleEstimate
import com.kikebodi.cyclemonitor.domain.cycle.CyclePhase
import com.kikebodi.cyclemonitor.presentation.components.CycleRing
import com.kikebodi.cyclemonitor.presentation.components.LibidoCycleChart
import com.kikebodi.cyclemonitor.presentation.components.DateText
import com.kikebodi.cyclemonitor.presentation.components.Figure
import com.kikebodi.cyclemonitor.presentation.components.NameDialog
import com.kikebodi.cyclemonitor.presentation.components.PhaseChip
import com.kikebodi.cyclemonitor.presentation.components.PhaseLegend
import com.kikebodi.cyclemonitor.presentation.components.ScoreMeter
import com.kikebodi.cyclemonitor.presentation.components.SoftCard
import com.kikebodi.cyclemonitor.presentation.components.relativeDays
import com.kikebodi.cyclemonitor.presentation.theme.LocalPhasePalette
import com.kikebodi.cyclemonitor.presentation.theme.ScoreColors
import java.time.LocalDate

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenPatient: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Solid strip behind the status bar so cards don't scroll under the clock.
        topBar = {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_patient)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 24.dp,
                bottom = padding.calculateBottomPadding() + 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Column(Modifier.padding(start = 4.dp, bottom = 6.dp)) {
                    Text(
                        DateText.headline(state.today).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.dashboard_title),
                        style = MaterialTheme.typography.displayMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            if (state.hasPatients) {
                item(key = "search") {
                    SearchField(query = query, onQueryChange = viewModel::onQueryChange)
                }
                item(key = "legend") {
                    PhaseLegend(Modifier.fillMaxWidth().padding(vertical = 2.dp))
                }
                items(state.cards, key = { it.id }) { card ->
                    PatientCardView(
                        card = card,
                        today = state.today,
                        onClick = { onOpenPatient(card.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
                if (state.cards.isEmpty()) {
                    item(key = "no-results") {
                        Text(
                            stringResource(R.string.no_results, query.trim()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                        )
                    }
                }
            } else if (!state.loading) {
                item(key = "empty") { EmptyDashboard() }
            }
        }
    }

    if (showAddDialog) {
        NameDialog(
            title = stringResource(R.string.new_patient),
            confirmLabel = stringResource(R.string.add),
            onConfirm = { name ->
                showAddDialog = false
                viewModel.addPatient(name, onOpenPatient)
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear_search))
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedLeadingIconColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PatientCardView(
    card: PatientCard,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        val estimate = card.estimate
        Row(verticalAlignment = Alignment.CenterVertically) {
            DayBadge(estimate)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    card.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                if (estimate == null) {
                    Text(
                        stringResource(R.string.no_period_recorded),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    PhaseRow(estimate)
                }
            }
        }

        if (estimate == null) {
            Text(
                stringResource(R.string.tap_to_record),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, start = 68.dp),
            )
        } else {
            Spacer(Modifier.height(18.dp))
            LibidoCycleChart(cycleLength = estimate.cycleLength.days, dayOfCycle = estimate.dayOfCycle)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Figure(
                    label = stringResource(R.string.next_period),
                    value = DateText.short(estimate.nextMenstruation),
                    caption = relativeDays(estimate.nextMenstruation, today),
                    modifier = Modifier.weight(1f),
                )
                Figure(
                    label = stringResource(R.string.ovulation),
                    value = DateText.short(estimate.ovulation),
                    caption = relativeDays(estimate.ovulation, today),
                    modifier = Modifier.weight(1f),
                )
                Figure(
                    label = stringResource(R.string.fertile_window),
                    value = DateText.range(estimate.fertileWindowStart, estimate.fertileWindowEnd),
                    modifier = Modifier.weight(1.3f),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(top = 14.dp),
            ) {
                ScoreMeter(
                    label = stringResource(R.string.libido_index_short),
                    score = estimate.libidoIndex,
                    color = ScoreColors.Libido,
                    modifier = Modifier.weight(1f),
                )
                ScoreMeter(
                    label = stringResource(R.string.confidence_short),
                    score = estimate.predictionConfidence,
                    color = ScoreColors.Confidence,
                    modifier = Modifier.weight(1f),
                )
            }
            if (estimate.isProjected) ProjectedNote(estimate, Modifier.padding(top = 12.dp))
        }
    }
}

/** Says the current cycle is extrapolated, not recorded. */
@Composable
fun ProjectedNote(estimate: CycleEstimate, modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.projected_from, DateText.short(estimate.lastRecordedStart)),
        style = MaterialTheme.typography.bodySmall,
        fontStyle = FontStyle.Italic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Current phase chip, plus a fertile chip when the fertile window overlaps another phase. */
@Composable
fun PhaseRow(estimate: CycleEstimate, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PhaseChip(phase = estimate.phase)
        if (estimate.isInFertileWindow && estimate.phase !in setOf(CyclePhase.FERTILE, CyclePhase.OVULATION)) {
            PhaseChip(CyclePhase.FERTILE, text = stringResource(R.string.fertile_now))
        }
    }
}

@Composable
private fun DayBadge(estimate: CycleEstimate?) {
    val palette = LocalPhasePalette.current
    val base = Modifier.size(54.dp).clip(CircleShape)
    if (estimate == null) {
        Box(
            base.border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("–", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val style = palette.of(estimate.phase)
    Column(
        base.background(style.tint),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(R.string.label_day),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing * 0.6f),
            color = style.content.copy(alpha = 0.75f),
        )
        Text(
            estimate.dayOfCycle.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = style.content,
        )
    }
}

@Composable
private fun EmptyDashboard() {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CycleRing(
            cycleLength = CycleCalculator.DEFAULT_CYCLE_LENGTH,
            dayOfCycle = CycleCalculator.DEFAULT_CYCLE_LENGTH,
            strokeWidth = 14.dp,
            showMarker = false,
            modifier = Modifier.size(150.dp),
        )
        Text(
            stringResource(R.string.empty_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, start = 24.dp, end = 24.dp),
        )
    }
}

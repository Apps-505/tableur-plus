package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_edit_title
import com.leclaude.tableurplus.resources.entry_excess
import com.leclaude.tableurplus.resources.entry_mode_detail
import com.leclaude.tableurplus.resources.entry_mode_total
import com.leclaude.tableurplus.resources.entry_remaining
import com.leclaude.tableurplus.resources.entry_title
import com.leclaude.tableurplus.resources.entry_validate
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.SaveButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PapayooRoundEntryRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PapayooRoundEntryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(state.entry?.saved) {
        if (state.entry?.saved == true) onSaved()
    }
    PapayooRoundEntryScreen(
        state = state,
        actions = PapayooRoundEntryActions(
            onBack = onBack,
            onMode = viewModel::setMode,
            onTotal = viewModel::setTotal,
            onPapayooHolder = viewModel::setPapayooHolder,
            onPapayooGiver = viewModel::setPapayooGiver,
            onPayooOneHolder = viewModel::setPayooOneHolder,
            onBet = viewModel::setBet,
            onDetailPlayer = viewModel::selectDetailPlayer,
            onTogglePayoo = viewModel::togglePayoo,
            onToggleDetailPapayoo = viewModel::toggleDetailPapayoo,
            onSave = viewModel::save,
        ),
        modifier = modifier,
    )
}

/** Fin de manche : saisie rapide (totaux) ou détaillée (cartes), résultat et validation. */
@Composable
fun PapayooRoundEntryScreen(
    state: PapayooRoundEntryUiState,
    actions: PapayooRoundEntryActions,
    modifier: Modifier = Modifier,
) {
    val entry = state.entry
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (entry == null) return@Scaffold
        LazyColumn(
            // Marge de la barre d'état hors de la liste : le compteur reste collé juste en dessous.
            modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") { EntryHeader(entry, actions.onBack) }
            item(key = "mode") { ModeRow(entry.form.mode, actions.onMode) }
            if (entry.form.bets != null && entry.variants.bet != null) {
                item(key = "bets") { PapayooBetsCard(entry, actions.onBet) }
            }
            stickyHeader(key = "remaining") { RemainingLine(entry) }
            when (entry.form.mode) {
                PapayooEntryMode.TOTAL -> {
                    item(key = "totals") { PapayooTotalsCard(entry, actions.onTotal) }
                    if (entry.variants.revenge != null) {
                        item(key = "papayoo") { PapayooGiftCard(entry, actions) }
                    }
                    if (entry.variants.revenge == null || entry.variants.payooOneBonus) {
                        item(key = "holders") { PapayooHoldersCard(entry, actions) }
                    }
                }

                PapayooEntryMode.DETAIL -> {
                    item(key = "detail") { PapayooDetailCard(entry, actions) }
                    item(key = "results") { PapayooResultsCard(entry) }
                }
            }
            if (entry.evaluation.errors.isNotEmpty()) item(key = "error") { ErrorLine(entry) }
            item(key = "save") {
                SaveButton(
                    label = stringResource(Res.string.entry_validate),
                    onClick = actions.onSave,
                    enabled = entry.evaluation.score != null && !entry.saving,
                    failed = entry.saveFailed,
                )
            }
        }
    }
}

@Composable
private fun EntryHeader(entry: PapayooRoundEntryUi, onBack: () -> Unit) {
    ScreenHeader(
        title = stringResource(
            if (entry.editing) Res.string.entry_edit_title else Res.string.entry_title,
            entry.roundNumber,
        ),
        onBack = onBack,
    )
}

@Composable
private fun ModeRow(mode: PapayooEntryMode, onMode: (PapayooEntryMode) -> Unit) {
    ChoiceRow(
        options = listOf(
            PapayooEntryMode.TOTAL to stringResource(Res.string.entry_mode_total),
            PapayooEntryMode.DETAIL to stringResource(Res.string.entry_mode_detail),
        ),
        selected = mode,
        onSelect = onMode,
    )
}

/** Points restant à attribuer, de 250 à 0 ; reste visible au-dessus des cases quand l'écran défile. */
@Composable
private fun RemainingLine(entry: PapayooRoundEntryUi) {
    val remaining = entry.evaluation.remaining
    val ok = entry.evaluation.score != null
    val colors = MaterialTheme.colorScheme
    Text(
        text = if (remaining < 0) {
            pluralStringResource(Res.plurals.entry_excess, -remaining, -remaining)
        } else {
            stringResource(Res.string.entry_remaining, remaining) + if (ok) " ✓" else ""
        },
        style = MaterialTheme.typography.titleMedium,
        color = when {
            remaining < 0 -> colors.error
            ok -> colors.primary
            else -> colors.onSurface
        },
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(vertical = 8.dp),
    )
}

/** Première erreur à corriger, s'il y en a une. */
@Composable
private fun ErrorLine(entry: PapayooRoundEntryUi) {
    val names = entry.seats.associate { it.id to it.name }
    val message = entry.evaluation.errors.firstNotNullOfOrNull { papayooErrorMessage(it, names) } ?: return
    Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

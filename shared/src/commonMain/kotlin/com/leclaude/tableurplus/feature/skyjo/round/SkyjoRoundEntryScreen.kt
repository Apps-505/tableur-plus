package com.leclaude.tableurplus.feature.skyjo.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoAdjustment
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoClosing
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoPlayerRound
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.game.DeleteRoundButton
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_close_failed
import com.leclaude.tableurplus.resources.entry_closed
import com.leclaude.tableurplus.resources.entry_closer
import com.leclaude.tableurplus.resources.entry_closing_bonus
import com.leclaude.tableurplus.resources.entry_doubled
import com.leclaude.tableurplus.resources.entry_edit_title
import com.leclaude.tableurplus.resources.entry_eliminated
import com.leclaude.tableurplus.resources.entry_gets_kit
import com.leclaude.tableurplus.resources.entry_impossible
import com.leclaude.tableurplus.resources.entry_impossible_score
import com.leclaude.tableurplus.resources.entry_milestone
import com.leclaude.tableurplus.resources.entry_missing_closer
import com.leclaude.tableurplus.resources.entry_missing_score
import com.leclaude.tableurplus.resources.entry_rescued
import com.leclaude.tableurplus.resources.entry_scores
import com.leclaude.tableurplus.resources.entry_scores_hint
import com.leclaude.tableurplus.resources.entry_title
import com.leclaude.tableurplus.resources.entry_validate
import com.leclaude.tableurplus.ui.components.EntryIssue
import com.leclaude.tableurplus.ui.components.NumberFieldChain
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.SaveButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import com.leclaude.tableurplus.ui.format.enumeration
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.format.signed
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SkyjoRoundEntryRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SkyjoRoundEntryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(state.entry?.saved) {
        if (state.entry?.saved == true) onSaved()
    }
    SkyjoRoundEntryScreen(
        state = state,
        actions = SkyjoRoundEntryActions(
            onBack = onBack,
            onCloser = viewModel::setCloser,
            onScore = viewModel::setScore,
            onStep = viewModel::step,
            onSave = viewModel::save,
            onDeleteRound = viewModel::deleteRound,
        ),
        modifier = modifier,
    )
}

/** Saisie d'une manche : qui a fermé, le score de chacun, le résultat calculé et la validation. */
@Composable
fun SkyjoRoundEntryScreen(
    state: SkyjoRoundEntryUiState,
    actions: SkyjoRoundEntryActions,
    modifier: Modifier = Modifier,
) {
    val entry = state.entry
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (entry == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                val title = if (entry.correcting) Res.string.entry_edit_title else Res.string.entry_title
                ScreenHeader(stringResource(title, entry.roundNumber), onBack = actions.onBack)
            }
            item(key = "closer") { CloserCard(entry, actions.onCloser) }
            item(key = "scores") { ScoresCard(entry, actions) }
            item(key = "save") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Issues(entry)
                    SaveButton(
                        label = stringResource(Res.string.entry_validate),
                        onClick = actions.onSave,
                        enabled = entry.evaluation.input != null && !entry.saving,
                        failed = entry.saveFailed,
                    )
                    if (entry.correcting) DeleteRoundButton(entry.roundNumber, actions.onDeleteRound)
                }
            }
        }
    }
}

/** Ce qui empêche de valider la manche, dans l'ordre de l'écran ; rien si la saisie est valable. */
@Composable
private fun Issues(entry: SkyjoRoundEntryUi) {
    val evaluation = entry.evaluation

    fun names(players: Collection<PlayerId>) = entry.seats.filter { it.id in players }.map { it.name }
    if (evaluation.closerMissing) EntryIssue(stringResource(Res.string.entry_missing_closer), wrong = false)
    if (evaluation.missing.isNotEmpty()) {
        EntryIssue(
            text = stringResource(Res.string.entry_missing_score, enumeration(names(evaluation.missing))),
            wrong = false,
        )
    }
    if (evaluation.impossible.isNotEmpty()) {
        EntryIssue(
            text = stringResource(Res.string.entry_impossible_score, enumeration(names(evaluation.impossible))),
            wrong = true,
        )
    }
}

@Composable
private fun CloserCard(entry: SkyjoRoundEntryUi, onCloser: (PlayerId) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.entry_closer), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                entry.seats.forEach { seat ->
                    FilterChip(
                        selected = seat.id == entry.form.closer,
                        onClick = { onCloser(seat.id) },
                        label = { Text(seat.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoresCard(entry: SkyjoRoundEntryUi, actions: SkyjoRoundEntryActions) {
    val chain = rememberNumberFieldChain(entry.seats.map { it.id })
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(stringResource(Res.string.entry_scores), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(Res.string.entry_scores_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entry.seats.forEach { seat -> ScoreLine(chain, entry, seat, actions) }
        }
    }
}

@Composable
private fun ScoreLine(
    chain: NumberFieldChain,
    entry: SkyjoRoundEntryUi,
    seat: SkyjoSeatUi,
    actions: SkyjoRoundEntryActions,
) {
    val impossible = seat.id in entry.evaluation.impossible
    val preview = entry.evaluation.previews[seat.id]
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlayerAvatar(seat.name, seat.colorIndex)
        Column(modifier = Modifier.weight(1f)) {
            PlayerName(seat.name, MaterialTheme.typography.titleSmall)
            if (preview != null) ScoreResult(preview.result)
        }
        SkyjoScoreStepper(
            chain = chain,
            player = seat.id,
            name = seat.name,
            value = entry.form.scores[seat.id].orEmpty(),
            impossible = impossible,
            onValue = { actions.onScore(seat.id, it) },
            onStep = { actions.onStep(seat.id, it) },
        )
    }
    ScoreNotes(impossible, preview)
}

/** « +20 = 70 » : score retenu, puis total. */
@Composable
private fun ScoreResult(result: SkyjoPlayerRound) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = signed(result.score),
            style = ScoreTextStyle.copy(fontSize = 14.sp, lineHeight = 18.sp),
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = "= " + score(result.totalAfter),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/** Explications sous la ligne du joueur, sur toute la largeur : elles peuvent être longues. */
@Composable
private fun ScoreNotes(impossible: Boolean, preview: SkyjoPlayerPreview?) {
    val lines = when {
        impossible -> listOf(stringResource(Res.string.entry_impossible))
        preview != null -> notes(preview)
        else -> emptyList()
    }
    if (lines.isEmpty()) return
    Column(modifier = Modifier.padding(start = 40.dp, bottom = 6.dp)) {
        lines.forEach {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = if (impossible) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Ce qui arrive au joueur, une explication par ligne : fermeture, correction du total, élimination, kit. */
@Composable
private fun notes(preview: SkyjoPlayerPreview): List<String> {
    val result = preview.result
    val reached = result.totalBefore + result.score
    val computed = result.score != result.cards
    val cards = score(result.cards)
    return listOfNotNull(
        when (result.closing) {
            SkyjoClosing.NONE -> null

            SkyjoClosing.SUCCESS ->
                if (computed) {
                    stringResource(Res.string.entry_closing_bonus, cards)
                } else {
                    stringResource(Res.string.entry_closed)
                }

            SkyjoClosing.FAILURE ->
                if (computed) {
                    stringResource(Res.string.entry_doubled, cards)
                } else {
                    stringResource(Res.string.entry_close_failed)
                }
        },
        when (result.adjustment) {
            SkyjoAdjustment.NONE -> null

            SkyjoAdjustment.RESCUE -> stringResource(Res.string.entry_rescued, reached, result.totalAfter)

            SkyjoAdjustment.MILESTONE ->
                stringResource(Res.string.entry_milestone, reached, score(result.totalAfter - reached))
        },
        if (result.eliminated) stringResource(Res.string.entry_eliminated) else null,
        if (preview.getsKit) stringResource(Res.string.entry_gets_kit) else null,
    )
}

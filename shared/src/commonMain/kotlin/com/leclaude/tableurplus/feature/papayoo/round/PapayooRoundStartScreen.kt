package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.pass_cards
import com.leclaude.tableurplus.resources.start_continue
import com.leclaude.tableurplus.resources.start_next_pass
import com.leclaude.tableurplus.resources.start_no_pass
import com.leclaude.tableurplus.resources.start_papayoo
import com.leclaude.tableurplus.resources.start_papayoo_optional
import com.leclaude.tableurplus.resources.start_papayoo_value
import com.leclaude.tableurplus.resources.start_pass
import com.leclaude.tableurplus.resources.start_roll
import com.leclaude.tableurplus.resources.start_title
import com.leclaude.tableurplus.ui.components.DealerLine
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.components.WrongFields
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PapayooRoundStartRoute(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PapayooRoundStartViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    PapayooRoundStartScreen(
        state = state,
        actions = PapayooRoundStartActions(
            onBack = onBack,
            onSuit = viewModel::selectSuit,
            onRollDie = viewModel::rollDie,
            onBet = viewModel::setBet,
            onContinue = onContinue,
        ),
        modifier = modifier,
    )
}

/** Début de manche : donneur, écart, couleur du Papayoo, paris. */
@Composable
fun PapayooRoundStartScreen(
    state: PapayooRoundStartUiState,
    actions: PapayooRoundStartActions,
    modifier: Modifier = Modifier,
) {
    val round = state.round
    val wrongBets = remember { WrongFields() }
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (round == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") { StartHeader(round, actions.onBack) }
            item(key = "pass") { PassCard(round) }
            item(key = "papayoo") { PapayooCard(round.papayooSuit, actions.onSuit, actions.onRollDie) }
            if (round.betsEnabled) item(key = "bets") { PapayooStartBetsCard(round, wrongBets, actions.onBet) }
            item(key = "continue") {
                MainButton(
                    label = stringResource(Res.string.start_continue),
                    onClick = actions.onContinue,
                    enabled = wrongBets.isEmpty,
                )
            }
        }
    }
}

@Composable
private fun StartHeader(round: PapayooRoundStartUi, onBack: () -> Unit) {
    ScreenHeader(
        title = stringResource(Res.string.start_title, round.roundNumber),
        onBack = onBack,
        subtitle = { DealerLine(round.dealer) },
    )
}

@Composable
private fun PassCard(round: PapayooRoundStartUi) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(Res.string.start_pass), modifier = Modifier.weight(1f))
                if (round.direction != PapayooPassDirection.None) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = papayooDirectionLabel(round.direction) + " · " +
                                pluralStringResource(Res.plurals.pass_cards, round.cardsToPass, round.cardsToPass),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            if (round.passes.isEmpty()) {
                Text(stringResource(Res.string.start_no_pass), style = MaterialTheme.typography.bodyLarge)
            }
            round.passes.forEach { pass ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerAvatar(pass.from.name, pass.from.colorIndex, size = 32.dp)
                    PlayerName(pass.from.name, MaterialTheme.typography.bodyLarge, Modifier.weight(1f))
                    Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    PlayerName(pass.to.name, MaterialTheme.typography.bodyLarge, Modifier.weight(1f))
                    PlayerAvatar(pass.to.name, pass.to.colorIndex, size = 32.dp)
                }
            }
            Text(
                text = stringResource(Res.string.start_next_pass, papayooDirectionLabel(round.nextDirection)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PapayooCard(suit: PapayooSuit?, onSuit: (PapayooSuit) -> Unit, onRollDie: () -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(Res.string.start_papayoo), modifier = Modifier.weight(1f))
                SecondaryButton(stringResource(Res.string.start_roll), onClick = onRollDie)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PapayooSuit.entries.forEach { option ->
                    SuitButton(option, selected = option == suit, onClick = {
                        onSuit(option)
                    }, modifier = Modifier.weight(1f))
                }
            }
            Text(
                text = suit?.let { stringResource(Res.string.start_papayoo_value, papayooSuitName(it)) }
                    ?: stringResource(Res.string.start_papayoo_optional),
                style = MaterialTheme.typography.bodySmall,
                color = if (suit ==
                    null
                ) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.secondary
                },
            )
        }
    }
}

@Composable
private fun SuitButton(suit: PapayooSuit, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(SUIT_BUTTON_HEIGHT.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.secondaryContainer else colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.secondary else colors.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = papayooSuitSymbol(suit), fontSize = SUIT_SYMBOL_SIZE.sp, color = colors.onSurface)
        }
    }
}

private const val SUIT_BUTTON_HEIGHT = 60
private const val SUIT_SYMBOL_SIZE = 28

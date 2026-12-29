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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_close
import com.leclaude.tableurplus.resources.pass_cards
import com.leclaude.tableurplus.resources.start_bet_place
import com.leclaude.tableurplus.resources.start_bet_points
import com.leclaude.tableurplus.resources.start_bet_remove
import com.leclaude.tableurplus.resources.start_bets
import com.leclaude.tableurplus.resources.start_bets_hint
import com.leclaude.tableurplus.resources.start_continue
import com.leclaude.tableurplus.resources.start_next_pass
import com.leclaude.tableurplus.resources.start_no_pass
import com.leclaude.tableurplus.resources.start_papayoo
import com.leclaude.tableurplus.resources.start_papayoo_optional
import com.leclaude.tableurplus.resources.start_papayoo_value
import com.leclaude.tableurplus.resources.start_pass
import com.leclaude.tableurplus.resources.start_roll
import com.leclaude.tableurplus.resources.start_title
import com.leclaude.tableurplus.ui.components.ChainedNumberField
import com.leclaude.tableurplus.ui.components.DealerLine
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.NumberFieldChain
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.components.digitsOnly
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import org.jetbrains.compose.resources.painterResource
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
            if (round.betsEnabled) item(key = "bets") { BetsCard(round, actions.onBet) }
            item(key = "continue") {
                MainButton(stringResource(Res.string.start_continue), onClick = actions.onContinue)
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

@Composable
private fun BetsCard(round: PapayooRoundStartUi, onBet: (PlayerId, Int?) -> Unit) {
    // Seuls les joueurs qui parient ont une case.
    val chain = rememberNumberFieldChain(round.seats.map { it.id }.filter { round.bets[it] != null })
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(Res.string.start_bets))
            Text(
                text = stringResource(Res.string.start_bets_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            round.seats.forEach { seat -> BetRow(chain, seat, round.bets[seat.id], onBet) }
        }
    }
}

@Composable
private fun BetRow(chain: NumberFieldChain, seat: PapayooSeatUi, bet: Int?, onBet: (PlayerId, Int?) -> Unit) {
    Row(
        modifier = Modifier.heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PlayerAvatar(seat.name, seat.colorIndex, size = 36.dp)
        PlayerName(seat.name, MaterialTheme.typography.bodyLarge, Modifier.weight(1f))
        if (bet == null) {
            SecondaryButton(stringResource(Res.string.start_bet_place), onClick = { onBet(seat.id, 0) })
        } else {
            var text by rememberSaveable(seat.id.value) { mutableStateOf(bet.toString()) }
            ChainedNumberField(
                chain = chain,
                fieldKey = seat.id,
                value = text,
                onValue = { value ->
                    text = digitsOnly(value, PAPAYOO_MAX_POINT_DIGITS)
                    text.toIntOrNull()?.let { onBet(seat.id, it) }
                },
                label = { Text(stringResource(Res.string.start_bet_points)) },
                modifier = Modifier.width(BET_FIELD_WIDTH.dp),
            )
            IconButton(onClick = { onBet(seat.id, null) }) {
                Icon(
                    painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.start_bet_remove, seat.name),
                )
            }
        }
    }
}

private const val SUIT_BUTTON_HEIGHT = 60
private const val SUIT_SYMBOL_SIZE = 28
private const val BET_FIELD_WIDTH = 110

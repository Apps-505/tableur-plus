package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_close
import com.leclaude.tableurplus.resources.start_bet_place
import com.leclaude.tableurplus.resources.start_bet_points
import com.leclaude.tableurplus.resources.start_bet_remove
import com.leclaude.tableurplus.resources.start_bets
import com.leclaude.tableurplus.resources.start_bets_hint
import com.leclaude.tableurplus.ui.components.ChainedNumberField
import com.leclaude.tableurplus.ui.components.NumberFieldChain
import com.leclaude.tableurplus.ui.components.NumberRangeError
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.components.WrongFields
import com.leclaude.tableurplus.ui.components.digitsOnly
import com.leclaude.tableurplus.ui.components.numberIn
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Paris du début de manche. [wrongBets] : paris refusés, à corriger avant de continuer. */
@Composable
internal fun PapayooStartBetsCard(
    round: PapayooRoundStartUi,
    wrongBets: WrongFields,
    onBet: (PlayerId, Int?) -> Unit,
) {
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
            round.seats.forEach { seat ->
                val bet = round.bets[seat.id]
                if (bet == null) {
                    BetLine(seat) {
                        SecondaryButton(stringResource(Res.string.start_bet_place), onClick = { onBet(seat.id, 0) })
                    }
                } else {
                    BetField(chain, seat, bet, wrongBets, onBet)
                }
            }
        }
    }
}

/** Un joueur et ce qu'il peut faire : parier, ou modifier son pari. */
@Composable
private fun BetLine(seat: PapayooSeatUi, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PlayerAvatar(seat.name, seat.colorIndex, size = 36.dp)
        PlayerName(seat.name, MaterialTheme.typography.bodyLarge, Modifier.weight(1f))
        content()
    }
}

/** Pari d'un joueur ; hors limites ou vide, il est signalé et bloque la suite. */
@Composable
private fun BetField(
    chain: NumberFieldChain,
    seat: PapayooSeatUi,
    bet: Int,
    wrongBets: WrongFields,
    onBet: (PlayerId, Int?) -> Unit,
) {
    var text by rememberSaveable(seat.id.value) { mutableStateOf(bet.toString()) }
    val wrong = numberIn(RANGE, text) == null
    wrongBets.Track(seat.id, wrong)
    Column {
        BetLine(seat) {
            ChainedNumberField(
                chain = chain,
                fieldKey = seat.id,
                value = text,
                onValue = { value ->
                    text = digitsOnly(value, PAPAYOO_MAX_POINT_DIGITS)
                    numberIn(RANGE, text)?.let { onBet(seat.id, it) }
                },
                isError = wrong,
                label = { Text(stringResource(Res.string.start_bet_points)) },
                modifier = Modifier.width(FIELD_WIDTH.dp),
            )
            IconButton(onClick = { onBet(seat.id, null) }) {
                Icon(
                    painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.start_bet_remove, seat.name),
                )
            }
        }
        if (wrong) NumberRangeError(RANGE)
    }
}

private val RANGE = 0..PapayooDeck.ROUND_TOTAL
private const val FIELD_WIDTH = 110

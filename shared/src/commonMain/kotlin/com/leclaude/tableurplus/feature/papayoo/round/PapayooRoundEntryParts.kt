package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundError
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_bets_hint
import com.leclaude.tableurplus.resources.entry_bets_title
import com.leclaude.tableurplus.resources.entry_error_bet
import com.leclaude.tableurplus.resources.entry_error_holder
import com.leclaude.tableurplus.resources.entry_error_negative
import com.leclaude.tableurplus.resources.entry_error_papayoo_giver
import com.leclaude.tableurplus.resources.entry_error_papayoo_holder
import com.leclaude.tableurplus.resources.entry_error_payoo_one
import com.leclaude.tableurplus.resources.entry_papayoo
import com.leclaude.tableurplus.resources.entry_payoo_one
import com.leclaude.tableurplus.resources.entry_result_label
import com.leclaude.tableurplus.resources.entry_who_took
import com.leclaude.tableurplus.ui.components.ChainedNumberField
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import org.jetbrains.compose.resources.stringResource

/** Message d'une erreur de saisie, ou null si elle n'a pas à être montrée (le total l'indique déjà). */
@Composable
internal fun papayooErrorMessage(error: PapayooRoundError, names: Map<PlayerId, String>): String? = when (error) {
    PapayooRoundError.PayooOneHolderMissing -> stringResource(Res.string.entry_error_payoo_one)

    PapayooRoundError.PapayooGiverMissing -> stringResource(Res.string.entry_error_papayoo_giver)

    PapayooRoundError.PapayooHolderMissing -> stringResource(Res.string.entry_error_papayoo_holder)

    is PapayooRoundError.HolderWithoutPoints -> stringResource(
        Res.string.entry_error_holder,
        names[error.player].orEmpty(),
    )

    is PapayooRoundError.NegativePoints -> stringResource(Res.string.entry_error_negative)

    is PapayooRoundError.InvalidBet -> stringResource(Res.string.entry_error_bet, names[error.player].orEmpty())

    else -> null
}

/**
 * Qui a ramassé le Papayoo (facultatif) et le Payoo 1 (variante « Payoo 1 bonus »). Avec la variante « Vengeance »,
 * le Papayoo est demandé par [PapayooGiftCard].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PapayooHoldersCard(entry: PapayooRoundEntryUi, actions: PapayooRoundEntryActions) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.entry_who_took), style = MaterialTheme.typography.titleSmall)
            if (entry.variants.revenge == null) {
                val papayooLabel = stringResource(Res.string.entry_papayoo) +
                    (entry.papayooSuit?.let { " (7 ${papayooSuitSymbol(it)})" } ?: "")
                HolderChoice(papayooLabel, entry.seats, entry.form.papayooHolder, actions.onPapayooHolder)
            }
            if (entry.variants.payooOneBonus) {
                HolderChoice(
                    stringResource(Res.string.entry_payoo_one),
                    entry.seats,
                    entry.form.payooOneHolder,
                    actions.onPayooOneHolder,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HolderChoice(label: String, seats: List<PapayooSeatUi>, selected: PlayerId?, onSelect: (PlayerId) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            seats.forEach { seat ->
                FilterChip(selected = seat.id == selected, onClick = { onSelect(seat.id) }, label = { Text(seat.name) })
            }
        }
    }
}

/** Résultat de chaque joueur en saisie détaillée. */
@Composable
internal fun PapayooResultsCard(entry: PapayooRoundEntryUi) {
    if (entry.evaluation.score == null) return
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.entry_result_label), style = MaterialTheme.typography.titleSmall)
            entry.seats.forEach { seat ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlayerAvatar(seat.name, seat.colorIndex, size = 26.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        PlayerName(seat.name, MaterialTheme.typography.bodyLarge)
                        Text(
                            text = papayooPlayerNote(entry, seat.id),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PapayooResultText(entry, seat.id)
                }
            }
        }
    }
}

/** Correction des paris d'une manche enregistrée : un champ par joueur, vide = pas de pari. */
@Composable
internal fun PapayooBetsCard(entry: PapayooRoundEntryUi, onBet: (PlayerId, String) -> Unit) {
    val bets = entry.form.bets.orEmpty()
    val chain = rememberNumberFieldChain(entry.seats.map { it.id })
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(text = stringResource(Res.string.entry_bets_title), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(Res.string.entry_bets_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entry.seats.forEach { seat ->
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlayerAvatar(seat.name, seat.colorIndex)
                    PlayerName(seat.name, MaterialTheme.typography.titleSmall, Modifier.weight(1f))
                    ChainedNumberField(
                        chain = chain,
                        fieldKey = seat.id,
                        value = bets[seat.id].orEmpty(),
                        onValue = { onBet(seat.id, it) },
                        placeholder = { Text("–") },
                        modifier = Modifier
                            .width(FIELD_WIDTH.dp)
                            .semantics { contentDescription = seat.name },
                    )
                }
            }
        }
    }
}

private const val FIELD_WIDTH = 76

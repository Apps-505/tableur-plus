package com.leclaude.tableurplus.feature.skullking.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.cards_each
import com.leclaude.tableurplus.resources.entry_edit_title
import com.leclaude.tableurplus.resources.skull_king_bid_field
import com.leclaude.tableurplus.resources.skull_king_bids
import com.leclaude.tableurplus.resources.skull_king_bids_continue
import com.leclaude.tableurplus.resources.skull_king_bids_corrected
import com.leclaude.tableurplus.resources.skull_king_bids_total
import com.leclaude.tableurplus.resources.skull_king_impossible_bid
import com.leclaude.tableurplus.resources.skull_king_missing_bid
import com.leclaude.tableurplus.resources.skull_king_starts
import com.leclaude.tableurplus.resources.start_title
import com.leclaude.tableurplus.ui.components.DealerLine
import com.leclaude.tableurplus.ui.components.EntryIssue
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import com.leclaude.tableurplus.ui.format.enumeration
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Première page : cartes, donneur, premier joueur, et la mise de chacun. */
internal fun LazyListScope.skullKingBidsPage(entry: SkullKingRoundEntryUi, actions: SkullKingRoundEntryActions) {
    item(key = "bidsHeader") { BidsHeader(entry, actions.onBack) }
    item(key = "bids") { BidsCard(entry, actions) }
    item(key = "bidsContinue") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BidIssues(entry)
            MainButton(
                label = stringResource(
                    if (entry.correcting) {
                        Res.string.skull_king_bids_corrected
                    } else {
                        Res.string.skull_king_bids_continue
                    },
                ),
                onClick = { actions.onBidsConfirmed(true) },
                enabled = entry.evaluation.bidsReady,
            )
        }
    }
}

@Composable
private fun BidsHeader(entry: SkullKingRoundEntryUi, onBack: () -> Unit) {
    val round = entry.round
    ScreenHeader(
        title = stringResource(
            if (entry.correcting) Res.string.entry_edit_title else Res.string.start_title,
            round.number,
        ),
        onBack = onBack,
        subtitle = {
            HeaderInfo(
                pluralStringResource(Res.plurals.cards_each, round.cards, round.cards) + " · " +
                    stringResource(Res.string.skull_king_starts, entry.name(round.starter)),
            )
            DealerLine(entry.name(round.dealer))
        },
    )
}

@Composable
private fun BidsCard(entry: SkullKingRoundEntryUi, actions: SkullKingRoundEntryActions) {
    val chain = rememberNumberFieldChain(entry.seats.map { it.id })
    val cards = entry.round.cards
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(stringResource(Res.string.skull_king_bids), style = MaterialTheme.typography.titleSmall)
            entry.seats.forEach { seat ->
                Row(
                    modifier = Modifier.heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerAvatar(seat.name, seat.colorIndex)
                    PlayerName(seat.name, MaterialTheme.typography.titleSmall, Modifier.weight(1f))
                    SkullKingStepper(
                        chain = chain,
                        fieldKey = seat.id,
                        name = stringResource(Res.string.skull_king_bid_field, seat.name),
                        value = entry.form.bids[seat.id].orEmpty(),
                        rules = SkullKingStepperRules(cards),
                        onValue = { actions.onBid(seat.id, it) },
                    )
                }
            }
            if (entry.evaluation.bidsReady) {
                Text(
                    text = pluralStringResource(
                        Res.plurals.skull_king_bids_total,
                        cards,
                        entry.evaluation.totalBids,
                        cards,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Ce qui empêche de passer aux plis. */
@Composable
private fun BidIssues(entry: SkullKingRoundEntryUi) {
    val evaluation = entry.evaluation
    if (evaluation.missingBids.isNotEmpty()) {
        EntryIssue(
            text = stringResource(Res.string.skull_king_missing_bid, enumeration(entry.names(evaluation.missingBids))),
            wrong = false,
        )
    }
    if (evaluation.impossibleBids.isNotEmpty()) {
        EntryIssue(
            text = stringResource(
                Res.string.skull_king_impossible_bid,
                enumeration(entry.names(evaluation.impossibleBids)),
                entry.round.cards,
            ),
            wrong = true,
        )
    }
}

package com.leclaude.tableurplus.feature.skullking.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.feature.game.DeleteRoundButton
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_edit_title
import com.leclaude.tableurplus.resources.entry_title
import com.leclaude.tableurplus.resources.entry_validate
import com.leclaude.tableurplus.resources.skull_king_bid_missed
import com.leclaude.tableurplus.resources.skull_king_bid_short
import com.leclaude.tableurplus.resources.skull_king_bonus
import com.leclaude.tableurplus.resources.skull_king_bonus_field
import com.leclaude.tableurplus.resources.skull_king_edit_bids
import com.leclaude.tableurplus.resources.skull_king_ghost
import com.leclaude.tableurplus.resources.skull_king_loot_hint
import com.leclaude.tableurplus.resources.skull_king_tricks
import com.leclaude.tableurplus.resources.skull_king_tricks_field
import com.leclaude.tableurplus.resources.skull_king_tricks_total
import com.leclaude.tableurplus.resources.skull_king_zero_missed
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.NumberFieldChain
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.SaveButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.format.signed
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Seconde page : les plis remportés, et le bonus de ceux qui peuvent en avoir un. */
internal fun LazyListScope.skullKingTricksPage(entry: SkullKingRoundEntryUi, actions: SkullKingRoundEntryActions) {
    item(key = "tricksHeader") {
        val title = if (entry.correcting) Res.string.entry_edit_title else Res.string.entry_title
        ScreenHeader(
            title = stringResource(title, entry.round.number),
            onBack = actions.onBack,
            subtitle = { HeaderInfo(tricksTotal(entry)) },
        )
    }
    item(key = "tricks") { TricksCard(entry, actions) }
    if (entry.lostTrickVariants.isNotEmpty()) {
        item(key = "lostTricks") { SkullKingLostTricksCard(entry, actions.onLostTrick) }
    }
    item(key = "tricksSave") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(
                label = stringResource(Res.string.skull_king_edit_bids),
                onClick = { actions.onBidsConfirmed(false) },
                modifier = Modifier.fillMaxWidth(),
            )
            SkullKingTrickIssues(entry)
            SaveButton(
                label = stringResource(Res.string.entry_validate),
                onClick = actions.onSave,
                enabled = entry.canSave,
                failed = entry.saveFailed,
            )
            if (entry.correcting) DeleteRoundButton(entry.round.number, actions.onDeleteRound)
        }
    }
}

/** « 5 plis sur 6 ». */
@Composable
private fun tricksTotal(entry: SkullKingRoundEntryUi): String = pluralStringResource(
    Res.plurals.skull_king_tricks_total,
    entry.evaluation.totalTricks,
    entry.evaluation.totalTricks,
    entry.round.cards,
)

/** Clé de la case du bonus d'un joueur ; celle de ses plis est son identifiant. */
private data class BonusKey(val seat: SkullKingSeatUi)

@Composable
private fun TricksCard(entry: SkullKingRoundEntryUi, actions: SkullKingRoundEntryActions) {
    val seats = entry.evaluation.seats
    val chain = rememberNumberFieldChain(
        entry.seats.flatMap { seat ->
            listOfNotNull(seat.id, BonusKey(seat).takeIf { seats.getValue(seat.id).canHaveBonus })
        },
    )
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(stringResource(Res.string.skull_king_tricks), style = MaterialTheme.typography.titleSmall)
            if (entry.round.setup.variants.loot) Hint(stringResource(Res.string.skull_king_loot_hint, LOOT))
            entry.seats.forEach { seat ->
                key(seat.id.value) { SeatTricks(chain, entry, seat, seats.getValue(seat.id), actions) }
            }
            val ghost = entry.evaluation.ghostTricks
            if (ghost > 0) Hint(pluralStringResource(Res.plurals.skull_king_ghost, ghost, ghost))
        }
    }
}

@Composable
private fun SeatTricks(
    chain: NumberFieldChain,
    entry: SkullKingRoundEntryUi,
    seat: SkullKingSeatUi,
    evaluation: SkullKingSeatEvaluation,
    actions: SkullKingRoundEntryActions,
) {
    Row(
        modifier = Modifier.heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlayerAvatar(seat.name, seat.colorIndex)
        Column(modifier = Modifier.weight(1f)) {
            NameAndBid(seat.name, evaluation.bid)
            Result(evaluation)
        }
        SkullKingStepper(
            chain = chain,
            fieldKey = seat.id,
            name = stringResource(Res.string.skull_king_tricks_field, seat.name),
            value = entry.form.tricks[seat.id].orEmpty(),
            rules = SkullKingStepperRules(entry.round.cards),
            onValue = { actions.onTricks(seat.id, it) },
        )
    }
    evaluation.gap?.let { gap -> MissedBid(zeroBid = evaluation.bid == 0, gap) }
    if (evaluation.canHaveBonus) {
        Row(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(start = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.skull_king_bonus),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            SkullKingStepper(
                chain = chain,
                fieldKey = BonusKey(seat),
                name = stringResource(Res.string.skull_king_bonus_field, seat.name),
                value = entry.form.bonuses[seat.id].orEmpty(),
                rules = SkullKingStepperRules(evaluation.range.max, evaluation.range.step),
                onValue = { actions.onBonus(seat.id, it) },
                hint = "0",
            )
        }
    }
}

/** « Camille · mise 2 », sur deux lignes si le nom est long. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameAndBid(name: String, bid: Int?) = FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    PlayerName(name, MaterialTheme.typography.titleSmall)
    if (bid != null) {
        Text(
            text = stringResource(Res.string.skull_king_bid_short, bid),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

/** « +40 = 140 » : score de la manche, puis total. */
@Composable
private fun Result(evaluation: SkullKingSeatEvaluation) {
    if (evaluation.result == null || evaluation.totalAfter == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = signed(evaluation.result.score),
            style = ScoreTextStyle.copy(fontSize = 14.sp, lineHeight = 18.sp),
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = "= " + score(evaluation.totalAfter),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/** Une mise à zéro ratée coûte autant quel que soit l'écart : il n'est pas donné. */
@Composable
private fun MissedBid(zeroBid: Boolean, gap: Int) = Text(
    text = if (zeroBid) {
        stringResource(Res.string.skull_king_zero_missed)
    } else {
        stringResource(Res.string.skull_king_bid_missed, gap)
    },
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(start = 40.dp, bottom = 6.dp),
)

@Composable
private fun Hint(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

private const val LOOT = SkullKingGameLimits.LOOT_BONUS

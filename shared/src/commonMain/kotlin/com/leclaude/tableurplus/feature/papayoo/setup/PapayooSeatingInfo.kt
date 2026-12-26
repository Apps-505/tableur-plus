package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDealRules
import com.leclaude.tableurplus.feature.setup.PlayerCountText
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.cards_each
import com.leclaude.tableurplus.resources.papayoo_player_count
import com.leclaude.tableurplus.resources.pass_cards
import com.leclaude.tableurplus.resources.players_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Int

/** « 5 joueurs · 12 cartes chacun · écart de 4 cartes », ou le nombre de joueurs accepté s'il ne convient pas. */
@Composable
internal fun PapayooSeatingInfo(playerCount: Int) {
    val valid = PapayooDealRules.isValidPlayerCount(playerCount)
    PlayerCountText(
        text = if (valid) {
            listOf(
                pluralStringResource(Res.plurals.players_count, playerCount, playerCount),
                PapayooDealRules.cardsPerPlayer(playerCount).let {
                    pluralStringResource(Res.plurals.cards_each, it, it)
                },
                PapayooDealRules.cardsToPass(playerCount).let { pluralStringResource(Res.plurals.pass_cards, it, it) },
            ).joinToString(" · ")
        } else {
            stringResource(Res.string.papayoo_player_count)
        },
        valid = valid,
    )
}

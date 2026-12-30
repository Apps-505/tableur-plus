package com.leclaude.tableurplus.feature.skullking.setup

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.feature.setup.PlayerCountText
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.players_count
import com.leclaude.tableurplus.resources.skyjo_player_count
import org.jetbrains.compose.resources.pluralStringResource

/** « 4 joueurs », ou ce qu'il faut quand le nombre ne convient pas. */
@Composable
internal fun SkullKingSeatingInfo(playerCount: Int) {
    val valid = playerCount in SkullKingGameLimits.PLAYERS
    PlayerCountText(
        text = pluralStringResource(
            if (valid) Res.plurals.players_count else Res.plurals.skyjo_player_count,
            playerCount,
            playerCount,
        ),
        valid = valid,
    )
}

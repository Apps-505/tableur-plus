package com.leclaude.tableurplus.feature.skullking.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.setup.SeatAvatars
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_dealer_after_players
import com.leclaude.tableurplus.resources.new_game_dealer_tap
import com.leclaude.tableurplus.resources.new_game_dealer_title
import com.leclaude.tableurplus.resources.skull_king_dealing_hint
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource

/** Premier donneur, à toucher parmi les joueurs ; la distribution tourne toujours dans le sens horaire. */
@Composable
fun SkullKingDealingSection(seats: List<SeatedPlayer>, onDealer: (PlayerId) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(stringResource(Res.string.new_game_dealer_title))
        Hint(
            stringResource(
                if (seats.isEmpty()) Res.string.new_game_dealer_after_players else Res.string.new_game_dealer_tap,
            ),
        )
        if (seats.isNotEmpty()) SeatAvatars(seats, onDealer)
        Hint(stringResource(Res.string.skull_king_dealing_hint))
    }
}

@Composable
private fun Hint(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

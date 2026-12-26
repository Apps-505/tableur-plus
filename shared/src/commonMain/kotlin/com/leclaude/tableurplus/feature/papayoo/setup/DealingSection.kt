package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.DealerRotation
import com.leclaude.tableurplus.feature.setup.SeatAvatars
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_dealer_after_players
import com.leclaude.tableurplus.resources.new_game_dealer_tap
import com.leclaude.tableurplus.resources.new_game_dealer_title
import com.leclaude.tableurplus.resources.rotation_clockwise
import com.leclaude.tableurplus.resources.rotation_counterclockwise
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource

/** Premier donneur, à toucher parmi les joueurs, et sens de rotation de la distribution. */
@Composable
fun DealingSection(
    seats: List<SeatedPlayer>,
    rotation: DealerRotation,
    onDealer: (PlayerId) -> Unit,
    onRotation: (DealerRotation) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle(stringResource(Res.string.new_game_dealer_title))
        Text(
            text = stringResource(
                if (seats.isEmpty()) Res.string.new_game_dealer_after_players else Res.string.new_game_dealer_tap,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (seats.isNotEmpty()) SeatAvatars(seats, onDealer)
        RotationChoice(rotation, onRotation)
    }
}

/** Sens dans lequel tourne la distribution. */
@Composable
internal fun RotationChoice(rotation: DealerRotation, onRotation: (DealerRotation) -> Unit) {
    ChoiceRow(
        options = listOf(
            DealerRotation.CLOCKWISE to stringResource(Res.string.rotation_clockwise),
            DealerRotation.COUNTERCLOCKWISE to stringResource(Res.string.rotation_counterclockwise),
        ),
        selected = rotation,
        onSelect = onRotation,
    )
}

package com.leclaude.tableurplus.feature.papayoo.editgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.papayoo.setup.AvailablePlayers
import com.leclaude.tableurplus.feature.papayoo.setup.RotationChoice
import com.leclaude.tableurplus.feature.papayoo.setup.SeatActions
import com.leclaude.tableurplus.feature.papayoo.setup.SeatCard
import com.leclaude.tableurplus.feature.papayoo.setup.SeatedPlayer
import com.leclaude.tableurplus.feature.papayoo.setup.SeatingInfo
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game_arrival
import com.leclaude.tableurplus.resources.edit_game_arrival_error
import com.leclaude.tableurplus.resources.edit_game_arrival_label
import com.leclaude.tableurplus.resources.edit_game_dealer_button
import com.leclaude.tableurplus.resources.edit_game_dealer_missing
import com.leclaude.tableurplus.resources.edit_game_dealer_next
import com.leclaude.tableurplus.resources.edit_game_players_hint
import com.leclaude.tableurplus.resources.edit_game_target_min
import com.leclaude.tableurplus.resources.new_game_dealer_title
import com.leclaude.tableurplus.resources.new_game_players_title
import com.leclaude.tableurplus.resources.new_game_target
import com.leclaude.tableurplus.resources.new_game_target_points
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.components.numberKeyboard
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableLazyListState

@Composable
internal fun PlayersIntro(defaultArrival: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(Res.string.new_game_players_title))
        Text(
            text = stringResource(Res.string.edit_game_players_hint, defaultArrival),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Joueurs présents ensuite, réordonnables par glisser-déposer. */
internal fun LazyListScope.seatItems(
    edit: EditGameUi,
    reorderState: ReorderableLazyListState,
    actions: EditGameActions,
) {
    itemsIndexed(edit.seats, key = { _, seat -> seat.player.id.value }) { index, seat ->
        SeatCard(
            seat = SeatedPlayer(seat.player, index, seat.colorIndex, isDealer = seat.player.id == edit.dealer?.id),
            reorderState = reorderState,
            dealerDescription = stringResource(Res.string.edit_game_dealer_button, seat.player.name),
            actions = SeatActions(actions.onDealer, actions.onUnseat, actions.onShiftSeat),
            extra = { if (seat.arriving) ArrivalField(seat, actions.onArrival) },
        )
    }
}

/** Score de départ d'un joueur qui arrive ou revient. */
@Composable
private fun ArrivalField(seat: EditSeatUi, onArrival: (PlayerId, String) -> Unit) {
    val description = stringResource(Res.string.edit_game_arrival_label, seat.player.name)
    OutlinedTextField(
        value = seat.arrivalText,
        onValueChange = { onArrival(seat.player.id, it) },
        label = { Text(stringResource(Res.string.edit_game_arrival)) },
        isError = !seat.arrivalValid,
        supportingText = if (seat.arrivalValid) {
            null
        } else {
            { Text(stringResource(Res.string.edit_game_arrival_error)) }
        },
        singleLine = true,
        keyboardOptions = numberKeyboard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .semantics { contentDescription = description },
    )
}

@Composable
internal fun PlayersFooter(edit: EditGameUi, actions: EditGameActions) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SeatingInfo(edit.seats.size)
        AvailablePlayers(edit.available, actions.onSeat, onNewPlayer = { actions.onShowNewPlayerDialog(true) })
    }
}

/** Donneur de la prochaine manche et sens de rotation. */
@Composable
internal fun DealingCard(edit: EditGameUi, actions: EditGameActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.new_game_dealer_title))
        val dealer = edit.dealer
        Text(
            text = if (dealer != null) {
                stringResource(Res.string.edit_game_dealer_next, dealer.name, edit.nextRound)
            } else {
                stringResource(Res.string.edit_game_dealer_missing, edit.nextRound)
            },
            style = MaterialTheme.typography.labelLarge,
            color = if (dealer == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        RotationChoice(edit.rotation, actions.onRotation)
    }
}

@Composable
internal fun TargetCard(edit: EditGameUi, onTarget: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.new_game_target))
        OutlinedTextField(
            value = edit.target,
            onValueChange = onTarget,
            label = { Text(stringResource(Res.string.new_game_target_points)) },
            isError = !edit.targetValid,
            supportingText = { Text(stringResource(Res.string.edit_game_target_min, edit.minimumTarget)) },
            singleLine = true,
            keyboardOptions = numberKeyboard,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

package com.leclaude.tableurplus.feature.papayoo.editgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooRotationChoice
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooSeatingInfo
import com.leclaude.tableurplus.feature.setup.ArrivalField
import com.leclaude.tableurplus.feature.setup.AvailablePlayers
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.feature.setup.SeatCard
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game_arrival_error
import com.leclaude.tableurplus.resources.edit_game_dealer_button
import com.leclaude.tableurplus.resources.edit_game_dealer_missing
import com.leclaude.tableurplus.resources.edit_game_dealer_next
import com.leclaude.tableurplus.resources.edit_game_target_min
import com.leclaude.tableurplus.resources.new_game_dealer_title
import com.leclaude.tableurplus.resources.new_game_target
import com.leclaude.tableurplus.resources.new_game_target_points
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.components.numberKeyboard
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableLazyListState
import kotlin.String
import kotlin.Unit

/** Joueurs présents ensuite, réordonnables par glisser-déposer. */
internal fun LazyListScope.papayooSeatItems(
    edit: PapayooEditGameUi,
    reorderState: ReorderableLazyListState,
    actions: PapayooEditGameActions,
) {
    itemsIndexed(edit.seats, key = { _, seat -> seat.player.id.value }) { index, seat ->
        SeatCard(
            seat = SeatedPlayer(seat.player, index, seat.colorIndex, isDealer = seat.player.id == edit.dealer?.id),
            reorderState = reorderState,
            dealerDescription = stringResource(Res.string.edit_game_dealer_button, seat.player.name),
            actions = SeatActions(actions.onDealer, actions.onUnseat, actions.onShiftSeat),
            extra = {
                if (seat.arriving) {
                    val error = stringResource(Res.string.edit_game_arrival_error).takeIf { !seat.arrivalValid }
                    ArrivalField(seat.player, seat.arrivalText, error, actions.onArrival)
                }
            },
        )
    }
}

@Composable
internal fun PapayooPlayersFooter(edit: PapayooEditGameUi, actions: PapayooEditGameActions) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PapayooSeatingInfo(edit.seats.size)
        AvailablePlayers(edit.available, actions.onSeat, onNewPlayer = { actions.onShowNewPlayerDialog(true) })
    }
}

/** Donneur de la prochaine manche et sens de rotation. */
@Composable
internal fun PapayooDealingCard(edit: PapayooEditGameUi, actions: PapayooEditGameActions) {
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
        PapayooRotationChoice(edit.rotation, actions.onRotation)
    }
}

@Composable
internal fun PapayooTargetCard(edit: PapayooEditGameUi, onTarget: (String) -> Unit) {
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

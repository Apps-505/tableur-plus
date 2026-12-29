package com.leclaude.tableurplus.feature.newgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.setup.AvailablePlayers
import com.leclaude.tableurplus.feature.setup.PlayersIntro
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.feature.setup.SeatCard
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.feature.setup.rememberSeatReorderState
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_done
import com.leclaude.tableurplus.resources.new_game_dealer_button
import com.leclaude.tableurplus.ui.components.ActionButton
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/**
 * Contenu d'un volet de réglage. Chaque changement est pris en compte aussitôt ; « Terminé » ne fait que fermer.
 *
 * @param canClose faux tant qu'un nombre est à corriger.
 */
@Composable
internal fun PanelFrame(onClose: () -> Unit, canClose: Boolean = true, content: @Composable (Modifier) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 20.dp)) {
        content(Modifier.weight(1f, fill = false))
        ActionButton(
            label = stringResource(Res.string.action_done),
            onClick = onClose,
            enabled = canClose,
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                .fillMaxWidth(),
        )
    }
}

/** Réglage plus haut que l'écran : il défile. */
@Composable
internal fun ScrollingPanel(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) { content() }
}

/** Gestes du volet « Joueurs ». */
data class PlayersPanelActions(
    val seats: SeatActions,
    val onSeat: (PlayerId) -> Unit,
    val onMoveSeat: (PlayerId, PlayerId) -> Unit,
    val onNewPlayer: () -> Unit,
)

/**
 * Joueurs à placer autour de la table : ajout, ordre et retrait.
 *
 * @param withDealer un bouton désigne le premier donneur.
 * @param info ligne sous les joueurs placés.
 */
@Composable
internal fun PlayersPanel(
    seats: List<SeatedPlayer>,
    available: List<Player>,
    hint: String,
    withDealer: Boolean,
    actions: PlayersPanelActions,
    modifier: Modifier,
    info: @Composable () -> Unit,
) {
    val listState = rememberLazyListState()
    val reorderState = rememberSeatReorderState(listState, actions.onMoveSeat)
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "title") { PlayersIntro(hint) }
        items(seats, key = { it.player.id.value }) { seat ->
            SeatCard(
                seat = seat,
                reorderState = reorderState,
                dealerDescription = if (withDealer) {
                    stringResource(Res.string.new_game_dealer_button, seat.player.name)
                } else {
                    null
                },
                actions = actions.seats,
            )
        }
        item(key = "info") { info() }
        item(key = "available") { AvailablePlayers(available, actions.onSeat, onNewPlayer = actions.onNewPlayer) }
    }
}

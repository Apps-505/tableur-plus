package com.leclaude.tableurplus.feature.newgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.papayoo.setup.AvailablePlayers
import com.leclaude.tableurplus.feature.papayoo.setup.DealingSection
import com.leclaude.tableurplus.feature.papayoo.setup.SeatCard
import com.leclaude.tableurplus.feature.papayoo.setup.SeatingInfo
import com.leclaude.tableurplus.feature.papayoo.setup.TargetSection
import com.leclaude.tableurplus.feature.papayoo.setup.VariantsSection
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_done
import com.leclaude.tableurplus.resources.new_game_dealer_button
import com.leclaude.tableurplus.resources.new_game_players_hint
import com.leclaude.tableurplus.resources.new_game_players_title
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Volet du bas d'un réglage. Chaque changement est pris en compte aussitôt ; « Terminé » ne fait que fermer. */
@Composable
internal fun NewGameSheet(state: NewGameUiState, panel: NewGamePanel, actions: NewGameActions) {
    FormSheet(onDismiss = actions.onClosePanel) { NewGamePanelContent(state, panel, actions) }
}

@Composable
fun NewGamePanelContent(state: NewGameUiState, panel: NewGamePanel, actions: NewGameActions) {
    Column(modifier = Modifier.padding(bottom = 20.dp)) {
        val content = Modifier.weight(1f, fill = false)
        if (panel == NewGamePanel.PLAYERS) {
            PlayersPanel(state, actions, content)
        } else {
            Column(
                modifier = content
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) { SettingPanel(state, panel, actions) }
        }
        Button(
            onClick = actions.onClosePanel,
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text(stringResource(Res.string.action_done), style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun SettingPanel(state: NewGameUiState, panel: NewGamePanel, actions: NewGameActions) = when (panel) {
    NewGamePanel.PLAYERS -> Unit

    NewGamePanel.DEALING ->
        DealingSection(state.seats, state.form.rotation, actions.seats.onDealer, actions.onRotation)

    NewGamePanel.TARGET -> TargetSection(state.form.target, actions.onTarget)

    NewGamePanel.VARIANTS -> VariantsSection(
        choice = state.form.variants,
        playerCount = state.seats.size,
        onEnabled = actions.onVariantsEnabled,
        onVariants = actions.onVariants,
    )
}

/** Joueurs à placer autour de la table : ajout, ordre, retrait et premier donneur. */
@Composable
private fun PlayersPanel(state: NewGameUiState, actions: NewGameActions, modifier: Modifier) {
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long
        val toId = to.key as? Long
        if (fromId != null && toId != null) actions.onMoveSeat(PlayerId(fromId), PlayerId(toId))
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionTitle(stringResource(Res.string.new_game_players_title))
                Text(
                    text = stringResource(Res.string.new_game_players_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(state.seats, key = { it.player.id.value }) { seat ->
            SeatCard(
                seat = seat,
                reorderState = reorderState,
                dealerDescription = stringResource(Res.string.new_game_dealer_button, seat.player.name),
                actions = actions.seats,
            )
        }
        item(key = "info") { SeatingInfo(state.seats.size) }
        item(key = "available") {
            AvailablePlayers(
                state.available,
                actions.onSeat,
                onNewPlayer = { actions.onShowNewPlayerDialog(true) },
            )
        }
    }
}

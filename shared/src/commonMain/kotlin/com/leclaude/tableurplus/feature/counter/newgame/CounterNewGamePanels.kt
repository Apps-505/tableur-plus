package com.leclaude.tableurplus.feature.counter.newgame

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.feature.counter.setup.CounterEndSection
import com.leclaude.tableurplus.feature.newgame.PanelFrame
import com.leclaude.tableurplus.feature.newgame.PlayersPanel
import com.leclaude.tableurplus.feature.newgame.PlayersPanelActions
import com.leclaude.tableurplus.feature.newgame.ScrollingPanel
import com.leclaude.tableurplus.feature.series.SeriesPanel
import com.leclaude.tableurplus.feature.setup.PlayerCountText
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.players_count
import com.leclaude.tableurplus.resources.skyjo_player_count
import com.leclaude.tableurplus.resources.skyjo_players_hint
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.games.ShownCounter
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Volet du bas d'un réglage. */
@Composable
internal fun CounterNewGameSheet(
    state: CounterNewGameUiState,
    panel: CounterNewGamePanel,
    actions: CounterNewGameActions,
) {
    FormSheet(onDismiss = actions.onClosePanel) { CounterPanelContent(state, panel, actions) }
}

@Composable
fun CounterPanelContent(state: CounterNewGameUiState, panel: CounterNewGamePanel, actions: CounterNewGameActions) {
    val counter = state.counter ?: return
    PanelFrame(onClose = actions.onClosePanel) { modifier ->
        when (panel) {
            CounterNewGamePanel.PLAYERS -> PlayersPanel(
                seats = state.seats,
                available = state.available,
                hint = stringResource(Res.string.skyjo_players_hint),
                withDealer = false,
                actions = PlayersPanelActions(
                    seats = actions.seats,
                    onSeat = actions.onSeat,
                    onMoveSeat = actions.onMoveSeat,
                    onNewPlayer = { actions.onShowNewPlayerDialog(true) },
                ),
                modifier = modifier,
            ) { CounterSeatingInfo(state.seats.size) }

            CounterNewGamePanel.END -> ScrollingPanel(modifier) {
                CounterEndSection(state.end ?: counter.end, onEnd = actions.onEnd)
            }

            CounterNewGamePanel.SERIES -> ScrollingPanel(modifier) {
                SeriesPanel(ShownCounter.of(counter), state.series, actions.series)
            }
        }
    }
}

/** « 4 joueurs », ou ce qu'il faut quand le nombre ne convient pas. */
@Composable
internal fun CounterSeatingInfo(playerCount: Int) {
    val valid = playerCount in CounterLimits.PLAYERS
    PlayerCountText(
        text = pluralStringResource(
            if (valid) Res.plurals.players_count else Res.plurals.skyjo_player_count,
            playerCount,
            playerCount,
        ),
        valid = valid,
    )
}

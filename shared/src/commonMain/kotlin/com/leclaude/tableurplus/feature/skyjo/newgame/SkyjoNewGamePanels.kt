package com.leclaude.tableurplus.feature.skyjo.newgame

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.feature.newgame.PanelFrame
import com.leclaude.tableurplus.feature.newgame.PlayersPanel
import com.leclaude.tableurplus.feature.newgame.PlayersPanelActions
import com.leclaude.tableurplus.feature.newgame.ScrollingPanel
import com.leclaude.tableurplus.feature.series.SeriesPanel
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoEndSection
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoSeatingInfo
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoVariantsSection
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.skyjo_players_hint
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource

/** Volet du bas d'un réglage. */
@Composable
internal fun SkyjoNewGameSheet(state: SkyjoNewGameUiState, panel: SkyjoNewGamePanel, actions: SkyjoNewGameActions) {
    FormSheet(onDismiss = actions.onClosePanel) { SkyjoPanelContent(state, panel, actions) }
}

@Composable
fun SkyjoPanelContent(state: SkyjoNewGameUiState, panel: SkyjoNewGamePanel, actions: SkyjoNewGameActions) {
    val settings = state.form.settings
    PanelFrame(onClose = actions.onClosePanel) { modifier ->
        when (panel) {
            SkyjoNewGamePanel.PLAYERS -> PlayersPanel(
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
            ) { SkyjoSeatingInfo(state.seats.size) }

            SkyjoNewGamePanel.END -> ScrollingPanel(modifier) {
                SkyjoEndSection(settings.end, onEnd = { actions.onSettings(settings.copy(end = it)) })
            }

            SkyjoNewGamePanel.VARIANTS -> ScrollingPanel(modifier) {
                SkyjoVariantsSection(settings, onVariants = { actions.onSettings(settings.copy(variants = it)) })
            }

            SkyjoNewGamePanel.SERIES -> ScrollingPanel(modifier) {
                SeriesPanel(PlayableGame.SKYJO, state.series, actions.series)
            }
        }
    }
}

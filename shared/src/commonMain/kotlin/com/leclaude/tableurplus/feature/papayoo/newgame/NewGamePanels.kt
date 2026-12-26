package com.leclaude.tableurplus.feature.papayoo.newgame

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.feature.newgame.PanelFrame
import com.leclaude.tableurplus.feature.newgame.PlayersPanel
import com.leclaude.tableurplus.feature.newgame.PlayersPanelActions
import com.leclaude.tableurplus.feature.newgame.ScrollingPanel
import com.leclaude.tableurplus.feature.papayoo.setup.DealingSection
import com.leclaude.tableurplus.feature.papayoo.setup.SeatingInfo
import com.leclaude.tableurplus.feature.papayoo.setup.TargetSection
import com.leclaude.tableurplus.feature.papayoo.setup.VariantsSection
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_players_hint
import com.leclaude.tableurplus.ui.components.FormSheet
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Volet du bas d'un réglage. */
@Composable
internal fun NewGameSheet(state: NewGameUiState, panel: NewGamePanel, actions: NewGameActions) {
    FormSheet(onDismiss = actions.onClosePanel) { NewGamePanelContent(state, panel, actions) }
}

@Composable
fun NewGamePanelContent(state: NewGameUiState, panel: NewGamePanel, actions: NewGameActions) {
    PanelFrame(onClose = actions.onClosePanel) { modifier ->
        if (panel == NewGamePanel.PLAYERS) {
            PlayersPanel(
                seats = state.seats,
                available = state.available,
                hint = stringResource(Res.string.new_game_players_hint),
                withDealer = true,
                actions = PlayersPanelActions(
                    seats = actions.seats,
                    onSeat = actions.onSeat,
                    onMoveSeat = actions.onMoveSeat,
                    onNewPlayer = { actions.onShowNewPlayerDialog(true) },
                ),
                modifier = modifier,
            ) { SeatingInfo(state.seats.size) }
        } else {
            ScrollingPanel(modifier) { SettingPanel(state, panel, actions) }
        }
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

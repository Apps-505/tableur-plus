package com.leclaude.tableurplus.feature.papayoo.newgame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.leclaude.tableurplus.feature.newgame.PanelFrame
import com.leclaude.tableurplus.feature.newgame.PlayersPanel
import com.leclaude.tableurplus.feature.newgame.PlayersPanelActions
import com.leclaude.tableurplus.feature.newgame.ScrollingPanel
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooDealingSection
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooSeatingInfo
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTargetSection
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooVariantsSection
import com.leclaude.tableurplus.feature.series.SeriesPanel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_players_hint
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.components.WrongFields
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource

/** Volet du bas d'un réglage. */
@Composable
internal fun PapayooNewGameSheet(
    state: PapayooNewGameUiState,
    panel: PapayooNewGamePanel,
    actions: PapayooNewGameActions,
) {
    FormSheet(onDismiss = actions.onClosePanel) { PapayooNewGamePanelContent(state, panel, actions) }
}

@Composable
fun PapayooNewGamePanelContent(
    state: PapayooNewGameUiState,
    panel: PapayooNewGamePanel,
    actions: PapayooNewGameActions,
) {
    val wrongPoints = remember(panel) { WrongFields() }
    PanelFrame(onClose = actions.onClosePanel, canClose = wrongPoints.isEmpty) { modifier ->
        if (panel == PapayooNewGamePanel.PLAYERS) {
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
            ) { PapayooSeatingInfo(state.seats.size) }
        } else {
            ScrollingPanel(modifier) { SettingPanel(state, panel, wrongPoints, actions) }
        }
    }
}

@Composable
private fun SettingPanel(
    state: PapayooNewGameUiState,
    panel: PapayooNewGamePanel,
    wrongPoints: WrongFields,
    actions: PapayooNewGameActions,
) = when (panel) {
    PapayooNewGamePanel.PLAYERS -> Unit

    PapayooNewGamePanel.DEALING ->
        PapayooDealingSection(state.seats, state.form.rotation, actions.seats.onDealer, actions.onRotation)

    PapayooNewGamePanel.TARGET -> PapayooTargetSection(state.form.target, actions.onTarget)

    PapayooNewGamePanel.VARIANTS -> PapayooVariantsSection(
        choice = state.form.variants,
        playerCount = state.seats.size,
        wrongPoints = wrongPoints,
        onEnabled = actions.onVariantsEnabled,
        onVariants = actions.onVariants,
    )

    PapayooNewGamePanel.SERIES -> SeriesPanel(PlayableGame.PAPAYOO, state.series, actions.series)
}

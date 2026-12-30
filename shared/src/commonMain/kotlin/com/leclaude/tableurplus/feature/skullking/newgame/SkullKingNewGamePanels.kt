package com.leclaude.tableurplus.feature.skullking.newgame

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.feature.newgame.PanelFrame
import com.leclaude.tableurplus.feature.newgame.PlayersPanel
import com.leclaude.tableurplus.feature.newgame.PlayersPanelActions
import com.leclaude.tableurplus.feature.newgame.ScrollingPanel
import com.leclaude.tableurplus.feature.series.SeriesPanel
import com.leclaude.tableurplus.feature.skullking.setup.SkullKingDealingSection
import com.leclaude.tableurplus.feature.skullking.setup.SkullKingSeatingInfo
import com.leclaude.tableurplus.feature.skullking.setup.SkullKingVariantsSection
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.skull_king_players_hint
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource

/** Volet du bas d'un réglage. */
@Composable
internal fun SkullKingNewGameSheet(
    state: SkullKingNewGameUiState,
    panel: SkullKingNewGamePanel,
    actions: SkullKingNewGameActions,
) {
    FormSheet(onDismiss = actions.onClosePanel) { SkullKingNewGamePanelContent(state, panel, actions) }
}

@Composable
fun SkullKingNewGamePanelContent(
    state: SkullKingNewGameUiState,
    panel: SkullKingNewGamePanel,
    actions: SkullKingNewGameActions,
) {
    PanelFrame(onClose = actions.onClosePanel) { modifier ->
        if (panel == SkullKingNewGamePanel.PLAYERS) {
            PlayersPanel(
                seats = state.seats,
                available = state.available,
                hint = stringResource(Res.string.skull_king_players_hint),
                withDealer = true,
                actions = PlayersPanelActions(
                    seats = actions.seats,
                    onSeat = actions.onSeat,
                    onMoveSeat = actions.onMoveSeat,
                    onNewPlayer = { actions.onShowNewPlayerDialog(true) },
                ),
                modifier = modifier,
            ) { SkullKingSeatingInfo(state.seats.size) }
        } else {
            ScrollingPanel(modifier) { SettingPanel(state, panel, actions) }
        }
    }
}

@Composable
private fun SettingPanel(
    state: SkullKingNewGameUiState,
    panel: SkullKingNewGamePanel,
    actions: SkullKingNewGameActions,
) = when (panel) {
    SkullKingNewGamePanel.PLAYERS -> Unit

    SkullKingNewGamePanel.DEALING -> SkullKingDealingSection(state.seats, actions.seats.onDealer)

    SkullKingNewGamePanel.VARIANTS ->
        SkullKingVariantsSection(state.form.variants, state.seats.size, actions.onVariants)

    SkullKingNewGamePanel.SERIES -> SeriesPanel(PlayableGame.SKULL_KING, state.series, actions.series)
}

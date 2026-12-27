package com.leclaude.tableurplus.feature.skyjo.newgame

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Actions de l'écran « Nouvelle partie » et de ses volets. */
data class SkyjoNewGameActions(
    val onBack: () -> Unit = {},
    val onGame: (PlayableGame) -> Unit = {},
    val onSource: (SettingsSource) -> Unit = {},
    val onOpenPanel: (SkyjoNewGamePanel) -> Unit = {},
    val onClosePanel: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val seats: SeatActions = SeatActions(),
    val onSettings: (SkyjoGameSettings) -> Unit = {},
    val series: SeriesPanelActions = SeriesPanelActions(),
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onStart: () -> Unit = {},
)

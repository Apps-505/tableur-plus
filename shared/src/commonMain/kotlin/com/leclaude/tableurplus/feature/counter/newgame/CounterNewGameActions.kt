package com.leclaude.tableurplus.feature.counter.newgame

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Actions de l'écran « Nouvelle partie » d'un compteur et de ses volets. */
data class CounterNewGameActions(
    val onBack: () -> Unit = {},
    val onGame: (PlayableGame) -> Unit = {},
    val onCounter: (Long) -> Unit = {},
    val onNewCounter: () -> Unit = {},
    val onEditCounter: (Long) -> Unit = {},
    val onSource: (SettingsSource) -> Unit = {},
    val onOpenPanel: (CounterNewGamePanel) -> Unit = {},
    val onClosePanel: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val seats: SeatActions = SeatActions(),
    val onEnd: (CounterEnd) -> Unit = {},
    val series: SeriesPanelActions = SeriesPanelActions(),
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onStart: () -> Unit = {},
)

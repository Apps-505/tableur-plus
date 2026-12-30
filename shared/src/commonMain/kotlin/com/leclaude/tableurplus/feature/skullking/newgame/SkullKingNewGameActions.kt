package com.leclaude.tableurplus.feature.skullking.newgame

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Actions de l'écran « Nouvelle partie » et de ses volets. */
data class SkullKingNewGameActions(
    val onBack: () -> Unit = {},
    val onGame: (PlayableGame) -> Unit = {},
    val onSource: (SettingsSource) -> Unit = {},
    val onOpenPanel: (SkullKingNewGamePanel) -> Unit = {},
    val onClosePanel: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val seats: SeatActions = SeatActions(),
    val onVariants: (SkullKingVariants) -> Unit = {},
    val series: SeriesPanelActions = SeriesPanelActions(),
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onStart: () -> Unit = {},
)

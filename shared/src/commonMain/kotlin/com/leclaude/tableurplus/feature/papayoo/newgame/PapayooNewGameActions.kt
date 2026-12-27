package com.leclaude.tableurplus.feature.papayoo.newgame

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.ui.games.PlayableGame

/** Actions de l'écran « Nouvelle partie » et de ses volets. */
data class PapayooNewGameActions(
    val onBack: () -> Unit = {},
    val onGame: (PlayableGame) -> Unit = {},
    val onSource: (SettingsSource) -> Unit = {},
    val onOpenPanel: (PapayooNewGamePanel) -> Unit = {},
    val onClosePanel: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val seats: SeatActions = SeatActions(),
    val onRotation: (PapayooDealerRotation) -> Unit = {},
    val onTarget: (Int) -> Unit = {},
    val onVariantsEnabled: (Boolean) -> Unit = {},
    val onVariants: (PapayooVariants) -> Unit = {},
    val series: SeriesPanelActions = SeriesPanelActions(),
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onStart: () -> Unit = {},
)

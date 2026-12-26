package com.leclaude.tableurplus.feature.papayoo.newgame

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.DealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.Variants
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.setup.SeatActions
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.Unit

/** Actions de l'écran « Nouvelle partie » et de ses volets. */
data class NewGameActions(
    val onBack: () -> Unit = {},
    val onGame: (PlayableGame) -> Unit = {},
    val onSource: (SettingsSource) -> Unit = {},
    val onOpenPanel: (NewGamePanel) -> Unit = {},
    val onClosePanel: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val seats: SeatActions = SeatActions(),
    val onRotation: (DealerRotation) -> Unit = {},
    val onTarget: (Int) -> Unit = {},
    val onVariantsEnabled: (Boolean) -> Unit = {},
    val onVariants: (Variants) -> Unit = {},
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onStart: () -> Unit = {},
)

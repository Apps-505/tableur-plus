package com.leclaude.tableurplus.feature.history

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Unit

/** Actions de l'historique. */
data class HistoryActions(
    val onQuery: (String) -> Unit = {},
    val onGame: (PlayableGame) -> Unit = {},
    val onStatus: (HistoryStatus) -> Unit = {},
    val onOpen: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onDuplicate: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onConfirmTarget: (Int) -> Unit = {},
    val onConfirmEnd: (SkyjoGameEnd) -> Unit = {},
    val onDismissCopy: () -> Unit = {},
)

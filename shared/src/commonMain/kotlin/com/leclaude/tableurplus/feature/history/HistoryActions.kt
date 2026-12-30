package com.leclaude.tableurplus.feature.history

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownGame

/** Actions de l'historique. */
data class HistoryActions(
    val onQuery: (String) -> Unit = {},
    val onGame: (PlayableGame) -> Unit = {},
    val onStatus: (HistoryStatus) -> Unit = {},
    val onOpen: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onReplay: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onNewGame: () -> Unit = {},
    val onDuplicate: (PlayableGame, Long) -> Unit = { _, _ -> },
    val onOpenSeries: (Long) -> Unit = {},
    val onEditSeries: (ShownGame, Long) -> Unit = { _, _ -> },
    val series: SeriesPanelActions = SeriesPanelActions(),
    val onCloseSeries: () -> Unit = {},
    val onConfirmTarget: (Int) -> Unit = {},
    val onConfirmEnd: (SkyjoGameEnd) -> Unit = {},
    val onConfirmCounterEnd: (CounterEnd) -> Unit = {},
    val onDismissCopy: () -> Unit = {},
)

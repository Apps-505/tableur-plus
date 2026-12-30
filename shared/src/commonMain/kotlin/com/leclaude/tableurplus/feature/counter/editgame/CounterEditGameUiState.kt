package com.leclaude.tableurplus.feature.counter.editgame

import androidx.compose.foundation.layout.size
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.setup.CounterEndChoices
import org.koin.core.component.get

/**
 * « Modifier la partie » : seule la fin change, les joueurs restent les mêmes.
 *
 * @property nextRound manche à partir de laquelle la nouvelle fin vaut.
 * @property minimum plus petite valeur acceptée, si [end] ne laisse aucune manche à jouer ; null si [end] convient.
 * @property roundStarted la prochaine manche est commencée ; sa saisie est gardée.
 */
data class CounterEditGameUi(
    val nextRound: Int,
    val order: ScoreOrder,
    val end: CounterEnd,
    val minimum: Int?,
    val roundStarted: Boolean,
) {
    val canSave: Boolean get() = minimum == null

    companion object {
        fun of(game: CounterSavedGame, end: CounterEnd) = CounterEditGameUi(
            nextRound = game.records.size + 1,
            order = game.counter.order,
            end = end,
            minimum = CounterEndChoices.minimum(end, game.progress),
            roundStarted = game.draft != CounterRoundDraft.EMPTY,
        )
    }
}

data class CounterEditGameUiState(
    val loading: Boolean = true,
    val edit: CounterEditGameUi? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
) {
    /** Partie introuvable, ou terminée : l'écran se ferme. */
    val closed: Boolean get() = !loading && edit == null
}

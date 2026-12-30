package com.leclaude.tableurplus.feature.counter.round

import com.leclaude.tableurplus.domain.model.PlayerId

/** Un joueur : sa case ([text]) et son total avant la manche. */
data class CounterSeatUi(
    val id: PlayerId,
    val name: String,
    val colorIndex: Int,
    val totalBefore: Int,
    val text: String,
) {
    /** Score lu dans la case ; null si elle ne contient pas de nombre. */
    val score: Int? get() = text.toIntOrNull()
}

/**
 * Saisie d'une manche.
 *
 * @property correcting vrai pour corriger la dernière manche enregistrée.
 * @property saved vrai une fois la manche enregistrée : l'écran se ferme.
 */
data class CounterRoundEntryUi(
    val roundNumber: Int,
    val correcting: Boolean,
    val seats: List<CounterSeatUi>,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
) {
    /** Joueurs sans score : la manche ne peut pas être validée. */
    val missing: List<String> get() = seats.filter { it.score == null }.map { it.name }

    val canSave: Boolean get() = missing.isEmpty() && !saving
}

data class CounterRoundEntryUiState(val loading: Boolean = true, val entry: CounterRoundEntryUi? = null) {
    /** Partie introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && entry == null
}

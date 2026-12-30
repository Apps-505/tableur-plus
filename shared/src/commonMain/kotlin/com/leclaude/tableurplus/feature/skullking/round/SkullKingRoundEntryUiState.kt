package com.leclaude.tableurplus.feature.skullking.round

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundScorer

data class SkullKingSeatUi(val id: PlayerId, val name: String, val colorIndex: Int)

/**
 * Saisie d'une manche : les mises, puis les plis et les bonus.
 *
 * @property seats joueurs dans l'ordre de la table.
 * @property correcting vrai pour corriger la dernière manche enregistrée.
 * @property saved vrai une fois la manche enregistrée : l'écran se ferme.
 */
data class SkullKingRoundEntryUi(
    val round: SkullKingEntryRound,
    val correcting: Boolean,
    val seats: List<SkullKingSeatUi>,
    val form: SkullKingEntryForm,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val evaluation: SkullKingEntryEvaluation = SkullKingRoundEntryLogic.evaluate(form, round)

    /** Cartes qui ont pu faire perdre un pli. */
    val lostTrickVariants: List<SkullKingVariant> = SkullKingRoundScorer.lostTrickVariants(round.setup)

    val canSave: Boolean get() = evaluation.input != null && !saving

    fun name(player: PlayerId): String = seats.firstOrNull { it.id == player }?.name.orEmpty()

    fun names(players: Set<PlayerId>): List<String> = seats.filter { it.id in players }.map { it.name }
}

data class SkullKingRoundEntryUiState(val loading: Boolean = true, val entry: SkullKingRoundEntryUi? = null) {
    /** Partie introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && entry == null
}

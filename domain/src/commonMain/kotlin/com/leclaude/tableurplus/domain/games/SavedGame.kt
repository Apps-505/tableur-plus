package com.leclaude.tableurplus.domain.games

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame

/**
 * Une partie enregistrée, quel que soit son jeu : ce que tous les jeux ont en commun, sans aucune règle. Le reste se
 * lit dans la partie du jeu, avec un `when` sans `else` : un jeu ajouté ici ne compile qu'une fois traité partout.
 */
sealed interface SavedGame {
    val type: GameType
    val id: Long
    val createdAt: Long
    val lastActivityAt: Long

    /** Date de fin, null si la partie est en cours. */
    val finishedAt: Long?

    /** Places autour de la table à la création. */
    val firstSeats: List<PlayerId>

    /** Tous les joueurs ayant pris part à la partie, même partis en cours. */
    val allPlayers: List<PlayerId>

    /** Dernier changement, fin comprise. */
    val changedAt: Long get() = maxOf(lastActivityAt, finishedAt ?: 0)

    data class Papayoo(val game: PapayooSavedGame) : SavedGame {
        override val type get() = GameType.PAPAYOO
        override val id get() = game.id
        override val createdAt get() = game.createdAt
        override val lastActivityAt get() = game.lastActivityAt
        override val finishedAt get() = game.finish?.at
        override val firstSeats get() = game.setup.players
        override val allPlayers get() = game.progress.allPlayers
    }

    data class Skyjo(val game: SkyjoSavedGame) : SavedGame {
        override val type get() = GameType.SKYJO
        override val id get() = game.id
        override val createdAt get() = game.createdAt
        override val lastActivityAt get() = game.lastActivityAt
        override val finishedAt get() = game.finish?.at
        override val firstSeats get() = game.setup.players
        override val allPlayers get() = game.progress.allPlayers
    }
}

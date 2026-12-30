package com.leclaude.tableurplus.domain.games

import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRanking
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRanking
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRanking
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame

/**
 * Une partie enregistrée, quel que soit son jeu : ce que tous les jeux ont en commun, sans aucune règle. Le reste se
 * lit dans la partie du jeu, avec un `when` sans `else` : un jeu ajouté ici ne compile qu'une fois traité partout.
 */
sealed interface SavedGame {
    val type: GameType

    /** Jeu auquel elle se compare. */
    val played: PlayedGame get() = PlayedGame(type)
    val id: Long
    val createdAt: Long
    val lastActivityAt: Long

    /** Date de fin, null si la partie est en cours. */
    val finishedAt: Long?

    /** Partie d'origine, encore enregistrée, si celle-ci en est une copie. */
    val sourceGameId: Long?

    /** Places autour de la table à la création. */
    val firstSeats: List<PlayerId>

    /** Tous les joueurs ayant pris part à la partie, même partis en cours. */
    val allPlayers: List<PlayerId>

    /** Place de chaque joueur encore présent, ex æquo compris ; provisoire si la partie est en cours. */
    val places: Map<PlayerId, Int>

    /** Sens du score de cette partie. */
    val scoreOrder: ScoreOrder

    /** Dernier changement, fin comprise. */
    val changedAt: Long get() = maxOf(lastActivityAt, finishedAt ?: 0)

    data class Papayoo(val game: PapayooSavedGame) : SavedGame {
        override val type get() = GameType.PAPAYOO
        override val scoreOrder get() = PapayooRanking.ORDER
        override val id get() = game.id
        override val createdAt get() = game.createdAt
        override val lastActivityAt get() = game.lastActivityAt
        override val finishedAt get() = game.finish?.at
        override val sourceGameId get() = game.sourceGameId
        override val firstSeats get() = game.setup.players
        override val allPlayers get() = game.progress.allPlayers
        override val places get() = game.progress.ranking.associate { it.player to it.place }
    }

    data class Skyjo(val game: SkyjoSavedGame) : SavedGame {
        override val type get() = GameType.SKYJO
        override val scoreOrder get() = SkyjoRanking.ORDER
        override val id get() = game.id
        override val createdAt get() = game.createdAt
        override val lastActivityAt get() = game.lastActivityAt
        override val finishedAt get() = game.finish?.at
        override val sourceGameId get() = game.sourceGameId
        override val firstSeats get() = game.setup.players
        override val allPlayers get() = game.progress.allPlayers
        override val places get() = game.progress.ranking.associate { it.player to it.place }
    }

    data class Counter(val game: CounterSavedGame) : SavedGame {
        override val type get() = GameType.COUNTER
        override val played get() = PlayedGame(type, game.counter.id)
        override val scoreOrder get() = game.counter.order
        override val id get() = game.id
        override val createdAt get() = game.createdAt
        override val lastActivityAt get() = game.lastActivityAt
        override val finishedAt get() = game.finish?.at
        override val sourceGameId get() = game.sourceGameId
        override val firstSeats get() = game.players
        override val allPlayers get() = game.players
        override val places get() = game.progress.ranking.associate { it.player to it.place }
    }

    data class SkullKing(val game: SkullKingSavedGame) : SavedGame {
        override val type get() = GameType.SKULL_KING
        override val scoreOrder get() = SkullKingRanking.ORDER
        override val id get() = game.id
        override val createdAt get() = game.createdAt
        override val lastActivityAt get() = game.lastActivityAt
        override val finishedAt get() = game.finish?.at
        override val sourceGameId get() = game.sourceGameId
        override val firstSeats get() = game.setup.players
        override val allPlayers get() = game.setup.players
        override val places get() = game.progress.ranking.associate { it.player to it.place }
    }
}

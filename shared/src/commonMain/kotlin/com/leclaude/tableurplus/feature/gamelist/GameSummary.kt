package com.leclaude.tableurplus.feature.gamelist

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRanking
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRanking
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRanking
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.skyjo.game.skyjoLimitProgress
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownCounter
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map

/**
 * Ce que l'accueil et l'historique lisent d'une partie, quel que soit le jeu.
 *
 * @property everyone tous les joueurs ayant pris part à la partie ; leur place donne leur couleur.
 * @property playerCount joueurs présents à la dernière manche ou pour la prochaine.
 * @property winners gagnants, ou joueurs en tête si la partie n'est pas terminée.
 */
data class GameSummary(
    val game: ShownGame,
    val id: Long,
    val createdAt: Long,
    val lastActivityAt: Long,
    val finished: Boolean,
    val everyone: List<PlayerId>,
    val playerCount: Int,
    val roundsPlayed: Int,
    val ranking: List<RankedPlayer>,
    val winners: Collection<PlayerId>,
    val scoreOrder: ScoreOrder,
    val settings: GameSettingsUi,
) {
    fun toListItem(names: Map<PlayerId, String>) = GameListItem(
        game = game,
        gameId = id,
        leaders = winners
            .takeIf { roundsPlayed > 0 }
            .orEmpty()
            .map { LeaderUi(names[it].orEmpty(), everyone.indexOf(it)) }
            .sortedBy { PlayerNames.sortKey(it.name) },
        finished = finished,
        playerCount = playerCount,
        roundsPlayed = roundsPlayed,
        savedAt = lastActivityAt,
    )
}

/** [progress] : part de la cible ou de la limite déjà atteinte, entre 0 et 1 ; null dans une partie sans limite. */
data class RankedPlayer(val player: PlayerId, val total: Int, val place: Int, val progress: Float?)

object GameSummaries {
    /** Les parties de tous les jeux, de la dernière utilisée à la plus ancienne. */
    fun of(games: List<SavedGame>): List<GameSummary> = games
        .map(::summary)
        .sortedWith(compareByDescending<GameSummary> { it.lastActivityAt }.thenByDescending { it.createdAt })

    private fun summary(saved: SavedGame): GameSummary = when (saved) {
        is SavedGame.Papayoo -> summary(saved.game)
        is SavedGame.Skyjo -> summary(saved.game)
        is SavedGame.Counter -> summary(saved.game)
        is SavedGame.SkullKing -> summary(saved.game)
    }

    private fun summary(game: PapayooSavedGame) = GameSummary(
        game = PlayableGame.PAPAYOO,
        id = game.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finished = game.isFinished,
        everyone = game.progress.allPlayers,
        playerCount = game.progress.setup.players.size,
        roundsPlayed = game.progress.rounds.size,
        ranking = game.progress.ranking.map {
            RankedPlayer(it.player, it.total, it.place, (it.total.toFloat() / game.target).coerceIn(0f, 1f))
        },
        winners = game.progress.winners,
        scoreOrder = PapayooRanking.ORDER,
        settings = GameSettingsUi.Papayoo(game.target, PapayooVariant.active(game.progress.setup.variants)),
    )

    private fun summary(game: SkyjoSavedGame): GameSummary {
        val settings = game.progress.setup.settings
        return GameSummary(
            game = PlayableGame.SKYJO,
            id = game.id,
            createdAt = game.createdAt,
            lastActivityAt = game.lastActivityAt,
            finished = game.isFinished,
            everyone = game.progress.allPlayers,
            playerCount = game.progress.setup.players.size,
            roundsPlayed = game.progress.rounds.size,
            ranking = game.progress.ranking.map { ranked ->
                RankedPlayer(
                    ranked.player,
                    ranked.total,
                    ranked.place,
                    settings.pointLimit?.let { skyjoLimitProgress(ranked.total, it) },
                )
            },
            winners = game.progress.winners,
            scoreOrder = SkyjoRanking.ORDER,
            settings = GameSettingsUi.Skyjo(settings),
        )
    }

    private fun summary(game: CounterSavedGame): GameSummary {
        val end = game.progress.setup.end
        return GameSummary(
            game = ShownCounter.of(game.counter),
            id = game.id,
            createdAt = game.createdAt,
            lastActivityAt = game.lastActivityAt,
            finished = game.isFinished,
            everyone = game.players,
            playerCount = game.players.size,
            roundsPlayed = game.progress.rounds.size,
            ranking = game.progress.ranking.map { ranked ->
                val progress = (end as? CounterEnd.Target)?.let { ranked.total.toFloat() / it.score }
                RankedPlayer(ranked.player, ranked.total, ranked.place, progress?.coerceIn(0f, 1f))
            },
            winners = game.progress.winners,
            scoreOrder = game.counter.order,
            settings = GameSettingsUi.Counter(end, game.counter.order),
        )
    }

    private fun summary(game: SkullKingSavedGame) = GameSummary(
        game = PlayableGame.SKULL_KING,
        id = game.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finished = game.isFinished,
        everyone = game.setup.players,
        playerCount = game.setup.players.size,
        roundsPlayed = game.progress.rounds.size,
        // Aucun score à atteindre : pas de barre de progression.
        ranking = game.progress.ranking.map { RankedPlayer(it.player, it.total, it.place, progress = null) },
        winners = game.progress.winners,
        scoreOrder = SkullKingRanking.ORDER,
        settings = GameSettingsUi.SkullKing(game.roundCount, game.setup.variants),
    )
}

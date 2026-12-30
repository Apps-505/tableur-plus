package com.leclaude.tableurplus.feature.skullking.game

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingProgressRound
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.feature.game.ScoreSeries

/** État de l'écran d'une partie. */
data class SkullKingGameUiState(val loading: Boolean = true, val game: SkullKingGameUi? = null) {
    /** Partie supprimée ou introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && game == null
}

/**
 * Une partie affichée.
 *
 * @property roundCount manches prévues, départages compris.
 * @property players noms des joueurs autour de la table ; l'index sert de couleur et d'ordre des colonnes.
 * @property series totaux de chaque joueur, dans l'ordre de [players].
 * @property next prochaine manche ; celle d'un départage si la partie est finie.
 * @property canTieBreak vrai si plusieurs joueurs ont gagné : un départage peut être joué.
 */
data class SkullKingGameUi(
    val gameId: Long,
    val createdAt: Long,
    val variants: SkullKingVariants,
    val roundCount: Int,
    val finished: Boolean,
    val players: List<String>,
    val ranking: List<SkullKingGameRankingRow>,
    val series: List<ScoreSeries>,
    val rounds: List<SkullKingRoundRow>,
    val winners: List<String>,
    val next: SkullKingNextRound,
    val canTieBreak: Boolean,
)

data class SkullKingGameRankingRow(
    val playerId: PlayerId,
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val place: Int,
    val lastRound: Int?,
)

/** Une manche jouée ; [cells] dans l'ordre des joueurs. */
data class SkullKingRoundRow(val cells: List<SkullKingRoundCell>)

data class SkullKingRoundCell(val score: Int, val bid: Int, val tricks: Int)

data class SkullKingNextRound(val number: Int, val cards: Int, val dealer: String, val starter: String)

/** Construit l'état de l'écran d'une partie à partir de la partie enregistrée. */
object SkullKingGameUiMapper {

    fun map(game: SkullKingSavedGame, players: List<Player>): SkullKingGameUi {
        val names = players.associate { it.id to it.name }
        val progress = game.progress
        val seats = game.setup.players
        return SkullKingGameUi(
            gameId = game.id,
            createdAt = game.createdAt,
            variants = game.setup.variants,
            roundCount = progress.roundCount,
            finished = game.isFinished,
            players = seats.map { names[it].orEmpty() },
            ranking = progress.ranking.map { ranked ->
                SkullKingGameRankingRow(
                    playerId = ranked.player,
                    name = names[ranked.player].orEmpty(),
                    colorIndex = seats.indexOf(ranked.player),
                    total = ranked.total,
                    place = ranked.place,
                    lastRound = progress.rounds.lastOrNull()?.results?.getValue(ranked.player)?.score,
                )
            },
            series = seats.mapIndexed { index, player ->
                ScoreSeries(
                    name = names[player].orEmpty(),
                    colorIndex = index,
                    points = listOf(0) + progress.rounds.map { it.totalsAfter.getValue(player) },
                    rounds = progress.rounds.map { it.results.getValue(player).score },
                )
            },
            rounds = progress.rounds.map { round -> SkullKingRoundRow(seats.map { cell(round, it) }) },
            winners = if (game.isFinished) {
                seats.filter { it in progress.winners }.map { names[it].orEmpty() }
            } else {
                emptyList()
            },
            next = progress.nextDeal.let {
                SkullKingNextRound(it.number, it.cards, names[it.dealer].orEmpty(), names[it.starter].orEmpty())
            },
            canTieBreak = game.isFinished && progress.canTieBreak,
        )
    }

    private fun cell(round: SkullKingProgressRound, player: PlayerId): SkullKingRoundCell {
        val line = round.record.input.players.getValue(player)
        return SkullKingRoundCell(round.results.getValue(player).score, line.bid, line.tricks)
    }
}

package com.leclaude.tableurplus.feature.skyjo.game

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.Adjustment
import com.leclaude.tableurplus.domain.skyjo.model.Closing
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.ProgressRound
import com.leclaude.tableurplus.domain.skyjo.rules.RankedPlayer
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.game.DepartedRow
import com.leclaude.tableurplus.feature.game.ScoreSeries
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList

/** État de l'écran d'une partie. [endRequest] : fin de partie à repousser avant de reprendre ou de dupliquer. */
data class SkyjoGameUiState(
    val loading: Boolean = true,
    val game: GameUi? = null,
    val endRequest: SkyjoEndRequest? = null,
)

/**
 * Une partie affichée.
 *
 * @property settings réglages en vigueur pour la prochaine manche.
 * @property players noms de tous les joueurs ayant pris part à la partie, dans l'ordre de leur arrivée ;
 *   l'index sert de couleur et d'ordre des colonnes.
 * @property series totaux de chaque joueur, dans l'ordre de [players].
 * @property changes changements de paramètres, affichés dans le tableau avant leur manche.
 * @property departed joueurs partis en cours de partie, hors classement.
 */
data class GameUi(
    val gameId: Long,
    val createdAt: Long,
    val settings: SkyjoGameSettings,
    val finished: Boolean,
    val players: List<String>,
    val ranking: List<GameRankingRow>,
    val series: List<ScoreSeries>,
    val rounds: List<RoundRow>,
    val winners: List<String>,
    val nextRound: Int,
    val changes: List<ChangeRow>,
    val departed: List<DepartedRow>,
)

/**
 * [lastRound] : score retenu à la dernière manche. [eliminatedAt] : manche de sortie (Survie).
 * [progress] : part de la limite déjà atteinte, entre 0 et 1 ; null sans limite de points.
 * [kitUsed] : kit de secours de la manche en cours, utilisé ou non ; null s'il n'en a pas.
 */
data class GameRankingRow(
    val playerId: PlayerId,
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val place: Int,
    val lastRound: Int?,
    val progress: Float?,
    val eliminatedAt: Int?,
    val kitUsed: Boolean?,
)

/** [cells] : résultat de chaque joueur, null s'il n'a pas joué cette manche. */
data class RoundRow(val number: Int, val cells: List<RoundCell?>)

/** Résultat d'un joueur ; [milestoneBonus] : bonus de palier obtenu. */
data class RoundCell(
    val score: Int,
    val closing: Closing = Closing.NONE,
    val rescued: Boolean = false,
    val milestoneBonus: Int? = null,
    val eliminated: Boolean = false,
)

/** Part de [limit] déjà atteinte, entre 0 et 1. */
fun limitProgress(total: Int, limit: Int): Float = (total.toFloat() / limit).coerceIn(0f, 1f)

/** Construit l'état de l'écran d'une partie à partir de la partie enregistrée. */
object GameUiMapper {

    fun map(game: SkyjoSavedGame, players: List<Player>): GameUi {
        val names: Map<PlayerId, String> = players.associate { it.id to it.name }
        val progress = game.progress
        val everyone = progress.allPlayers
        return GameUi(
            gameId = game.id,
            createdAt = game.createdAt,
            settings = progress.setup.settings,
            finished = game.isFinished,
            players = everyone.map { names[it].orEmpty() },
            ranking = progress.ranking.map { rankingRow(game, it, names) },
            series = everyone.mapIndexed { index, player -> series(game, player, index, names) },
            rounds = progress.rounds.map { round -> RoundRow(round.number, everyone.map { cell(round, it) }) },
            winners = if (game.isFinished) {
                everyone.filter { it in progress.winners }.map { names[it].orEmpty() }
            } else {
                emptyList()
            },
            nextRound = progress.nextRound.number,
            changes = GameChangesMapper.map(game, names),
            departed = progress.departed.map { (player, total) ->
                DepartedRow(player, names[player].orEmpty(), everyone.indexOf(player), total)
            },
        )
    }

    private fun rankingRow(game: SkyjoSavedGame, ranked: RankedPlayer, names: Map<PlayerId, String>): GameRankingRow {
        val progress = game.progress
        val player = ranked.player
        val hasKit = !game.isFinished && player in progress.kitHolders
        return GameRankingRow(
            playerId = player,
            name = names[player].orEmpty(),
            colorIndex = progress.allPlayers.indexOf(player),
            total = ranked.total,
            place = ranked.place,
            lastRound = progress.rounds.lastOrNull()?.results?.get(player)?.score,
            progress = progress.setup.settings.pointLimit?.let { limitProgress(ranked.total, it) },
            eliminatedAt = progress.eliminations[player],
            kitUsed = if (hasKit) player in game.usedKits else null,
        )
    }

    private fun cell(round: ProgressRound, player: PlayerId): RoundCell? = round.results[player]?.let { result ->
        RoundCell(
            score = result.score,
            closing = result.closing,
            rescued = result.adjustment == Adjustment.RESCUE,
            milestoneBonus = round.rules.settings.variants.milestoneBonus
                .takeIf { result.adjustment == Adjustment.MILESTONE },
            eliminated = result.eliminated,
        )
    }

    private fun series(
        game: SkyjoSavedGame,
        player: PlayerId,
        colorIndex: Int,
        names: Map<PlayerId, String>,
    ): ScoreSeries {
        val progress = game.progress
        val points = MutableList<Int?>(progress.rounds.size + 1) { null }
        if (player in game.setup.players) points[0] = 0
        progress.changes.forEach { change -> change.arrivals[player]?.let { points[change.beforeRound - 1] = it } }
        // La courbe s'arrête à l'élimination ; un joueur qui revient en jeu repart de son total.
        progress.rounds.forEach { round ->
            round.results[player]?.let { result ->
                points[round.number - 1] = result.totalBefore
                points[round.number] = result.totalAfter
            }
        }
        return ScoreSeries(
            name = names[player].orEmpty(),
            colorIndex = colorIndex,
            points = points,
            rounds = progress.rounds.map { it.results[player]?.score },
        )
    }
}
